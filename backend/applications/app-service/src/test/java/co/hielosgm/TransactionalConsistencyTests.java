package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.r2dbc.connection.R2dbcTransactionManager;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;
import transactionfixture.FaultPlan;
import transactionfixture.TransactionFixtureConfiguration;
import transactionfixture.model.finance.exception.InsufficientBalanceException;
import transactionfixture.model.finance.gateways.service.FinanceCheckpointService;
import transactionfixture.model.sales.gateways.service.SaleCheckpointService;
import transactionfixture.usecase.finance.correctbalance.AccountResult;
import transactionfixture.usecase.finance.correctbalance.CorrectBalanceCommand;
import transactionfixture.usecase.finance.correctbalance.CorrectBalanceUseCase;
import transactionfixture.usecase.finance.withdraw.WithdrawCommand;
import transactionfixture.usecase.finance.withdraw.WithdrawUseCase;
import transactionfixture.usecase.sales.registersale.RegisterSaleCommand;
import transactionfixture.usecase.sales.registersale.RegisterSaleUseCase;

/**
 * NFR-DATA-002: cash, inventory, balance, state and audit are confirmed together or nothing is saved.
 *
 * <p>The sample modules {@code sales} and {@code finance} of {@code transactionfixture} run against
 * a real PostgreSQL. Their tables exist only in the test migrations of {@code db/transactionfixture},
 * in their own schemas, so they never mix with the migrations of the application.
 */
@SpringBootTest(properties = {
    "spring.flyway.locations=classpath:db/transactionfixture",
    "spring.flyway.schemas=sales_fixture,finance_fixture"
})
@Import({PostgresTestConfiguration.class, TransactionFixtureConfiguration.class})
class TransactionalConsistencyTests {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final long PRODUCT = 1;
    private static final int INITIAL_STOCK = 10;
    private static final long ACCOUNT = 1;
    private static final BigDecimal INITIAL_BALANCE = new BigDecimal("100.00");

    @Autowired
    private RegisterSaleUseCase registerSaleUseCase;

    @Autowired
    private WithdrawUseCase withdrawUseCase;

    @Autowired
    private CorrectBalanceUseCase correctBalanceUseCase;

    @Autowired
    private FaultPlan faultPlan;

    @Autowired
    private DatabaseClient database;

    @Autowired
    private ApplicationContext context;

    @BeforeEach
    void resetData() {
        faultPlan.reset();
        run("TRUNCATE sales_fixture.sale, sales_fixture.stock, sales_fixture.audit_entry,"
                + " finance_fixture.cash_movement, finance_fixture.account RESTART IDENTITY");
        run("INSERT INTO sales_fixture.stock (product_id, quantity) VALUES (" + PRODUCT + ", " + INITIAL_STOCK + ")");
        run("INSERT INTO finance_fixture.account (id, balance, version) VALUES (" + ACCOUNT + ", "
                + INITIAL_BALANCE + ", 0)");
    }

    @Test
    @DisplayName("NFR-DATA-002: the application has the R2DBC transaction manager and a transactional operator")
    void providesReactiveTransactions() {
        assertThat(context.getBean(ReactiveTransactionManager.class)).isInstanceOf(R2dbcTransactionManager.class);
        assertThat(context.getBean(TransactionalOperator.class)).isNotNull();
    }

    @Test
    @DisplayName("NFR-DATA-002: a sale saves cash, inventory, balance, state and audit together")
    void successSavesEverything() {
        StepVerifier.create(registerSaleUseCase.execute(sale("sale 1")))
                .assertNext(result -> {
                    assertThat(result.status()).isEqualTo("COMPLETED");
                    assertThat(result.accountBalance()).isEqualByComparingTo("130.00");
                })
                .expectComplete()
                .verify(TIMEOUT);

        assertThat(count("sales_fixture.sale WHERE status = 'COMPLETED' AND version = 1")).isEqualTo(1);
        assertThat(stock()).isEqualTo(INITIAL_STOCK - 2);
        assertThat(count("finance_fixture.cash_movement WHERE amount = 30.00")).isEqualTo(1);
        assertThat(balance()).isEqualByComparingTo("130.00");
        assertThat(count("sales_fixture.audit_entry WHERE note = 'sale 1'")).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-002: a failure after writing cash and inventory leaves nothing saved")
    void failureAfterCashAndInventoryLeavesNothing() {
        faultPlan.failAt(SaleCheckpointService.AFTER_CASH_AND_INVENTORY);

        StepVerifier.create(registerSaleUseCase.execute(sale("sale 1")))
                .expectErrorSatisfies(error -> assertThat(error).isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining(SaleCheckpointService.AFTER_CASH_AND_INVENTORY))
                .verify(TIMEOUT);

        assertNothingSaved();
    }

    @Test
    @DisplayName("NFR-DATA-002: a failure in the audit, the last step, leaves nothing saved")
    void failureInAuditLeavesNothing() {
        StepVerifier.create(registerSaleUseCase.execute(sale(null)))
                .expectError(DataIntegrityViolationException.class)
                .verify(TIMEOUT);

        assertNothingSaved();
    }

    @Test
    @DisplayName("NFR-DATA-002: a failure inside the use case of another module undoes the first module")
    void failureInsideOtherModuleUndoesBoth() {
        faultPlan.failAt(FinanceCheckpointService.AFTER_CASH);

        StepVerifier.create(registerSaleUseCase.execute(sale("sale 1")))
                .expectErrorSatisfies(error -> assertThat(error)
                        .hasMessageContaining(FinanceCheckpointService.AFTER_CASH))
                .verify(TIMEOUT);

        assertNothingSaved();
    }

    @Test
    @DisplayName("NFR-DATA-002: a flow cancelled halfway leaves nothing saved and its transaction is rolled back")
    void cancellationLeavesNothing() {
        faultPlan.hangAt(SaleCheckpointService.AFTER_CASH_AND_INVENTORY);

        Disposable flow = registerSaleUseCase.execute(sale("sale 1")).subscribe();
        faultPlan.whenReached(SaleCheckpointService.AFTER_CASH_AND_INVENTORY).block(TIMEOUT);
        // The flow is waiting with its writes inside an open transaction.
        assertThat(openTransactions()).isEqualTo(1);
        flow.dispose();

        assertNothingSaved();
    }

    @Test
    @DisplayName("NFR-DATA-002: an update with an old version is rejected and the whole transaction is undone")
    void staleVersionIsRejected() {
        StepVerifier.create(correctBalanceUseCase.execute(
                        new CorrectBalanceCommand(ACCOUNT, new BigDecimal("80.00"), 0)))
                .assertNext(result -> assertThat(result.version()).isEqualTo(1))
                .expectComplete()
                .verify(TIMEOUT);

        StepVerifier.create(correctBalanceUseCase.execute(
                        new CorrectBalanceCommand(ACCOUNT, new BigDecimal("50.00"), 0)))
                .expectError(OptimisticLockingFailureException.class)
                .verify(TIMEOUT);

        awaitNoOpenTransaction();
        assertThat(balance()).isEqualByComparingTo("80.00");
        assertThat(count("finance_fixture.cash_movement")).isEqualTo(1);
        assertThat(count("finance_fixture.cash_movement WHERE amount = -20.00")).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-002: of two simultaneous withdrawals on one balance, one is rejected and none goes negative")
    void concurrentWithdrawalsNeverLeaveNegativeBalance() {
        // The first withdrawal keeps the row locked for a while, so the second one really waits for it.
        faultPlan.pauseAt(FinanceCheckpointService.AFTER_LOCK, Duration.ofMillis(300));
        WithdrawCommand command = new WithdrawCommand(ACCOUNT, new BigDecimal("70.00"));

        List<String> outcomes = Flux.merge(attempt(command), attempt(command))
                .collectList()
                .block(TIMEOUT);

        assertThat(outcomes).containsExactlyInAnyOrder("30.00", "rejected");
        awaitNoOpenTransaction();
        assertThat(balance()).isEqualByComparingTo("30.00");
        assertThat(count("finance_fixture.cash_movement")).isEqualTo(1);
    }

    @Test
    @DisplayName("NFR-DATA-002: the CHECK constraint rejects a negative balance even without the application check")
    void checkConstraintRejectsNegativeBalance() {
        StepVerifier.create(database.sql("UPDATE finance_fixture.account SET balance = balance - 100.01 WHERE id = 1")
                        .then())
                .expectError(DataIntegrityViolationException.class)
                .verify(TIMEOUT);

        assertThat(balance()).isEqualByComparingTo(INITIAL_BALANCE);
    }

    private Mono<String> attempt(WithdrawCommand command) {
        return withdrawUseCase.execute(command)
                .subscribeOn(Schedulers.parallel())
                .map(AccountResult::balance)
                .map(BigDecimal::toPlainString)
                .onErrorResume(InsufficientBalanceException.class, error -> Mono.just("rejected"));
    }

    private static RegisterSaleCommand sale(String auditNote) {
        return new RegisterSaleCommand(PRODUCT, 2, ACCOUNT, new BigDecimal("30.00"), auditNote);
    }

    private void assertNothingSaved() {
        awaitNoOpenTransaction();
        assertThat(count("sales_fixture.sale")).isZero();
        assertThat(stock()).isEqualTo(INITIAL_STOCK);
        assertThat(count("finance_fixture.cash_movement")).isZero();
        assertThat(balance()).isEqualByComparingTo(INITIAL_BALANCE);
        assertThat(count("sales_fixture.audit_entry")).isZero();
    }

    /**
     * Waits until no connection of the application is left inside a transaction, so that the
     * checks read the state after the commit or the rollback.
     */
    private void awaitNoOpenTransaction() {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (openTransactions() > 0) {
            assertThat(System.nanoTime()).as("a transaction is still open").isLessThan(deadline);
            Mono.delay(Duration.ofMillis(20)).block();
        }
    }

    private long openTransactions() {
        return database.sql("SELECT count(*) AS total FROM pg_stat_activity WHERE datname = current_database()"
                        + " AND pid <> pg_backend_pid() AND state LIKE 'idle in transaction%'")
                .map(row -> row.get("total", Long.class))
                .one()
                .block(TIMEOUT);
    }

    private long count(String tableAndCondition) {
        return database.sql("SELECT count(*) AS total FROM " + tableAndCondition)
                .map(row -> row.get("total", Long.class))
                .one()
                .block(TIMEOUT);
    }

    private int stock() {
        return database.sql("SELECT quantity FROM sales_fixture.stock WHERE product_id = " + PRODUCT)
                .map(row -> row.get("quantity", Integer.class))
                .one()
                .block(TIMEOUT);
    }

    private BigDecimal balance() {
        return database.sql("SELECT balance FROM finance_fixture.account WHERE id = " + ACCOUNT)
                .map(row -> row.get("balance", BigDecimal.class))
                .one()
                .block(TIMEOUT);
    }

    private void run(String sql) {
        database.sql(sql).then().block(TIMEOUT);
    }
}
