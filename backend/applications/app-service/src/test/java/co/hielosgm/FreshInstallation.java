package co.hielosgm;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.core.type.classreading.MetadataReaderFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * FR-ACC-009: a new installation for a test, on its own empty database of the shared PostgreSQL
 * container. It starts the whole application, as {@code java -jar} would, and reads the tables with
 * JDBC. In the tests the emails go to the log ({@code app.mail.mode=log}).
 */
final class FreshInstallation {

    /** Public address of the frontend in the tests, on which the links are built. */
    static final String PUBLIC_URL = "https://app.hielosgm.test";

    private final String database;

    /**
     * Creates the empty database of the installation.
     *
     * @param prefix the start of the name of the database, to recognize it, for example {@code fr_acc_009}
     */
    FreshInstallation(String prefix) throws SQLException {
        database = prefix + "_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection connection = connect("postgres"); Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + database);
        }
    }

    /**
     * Starts the application on this database with the given initial administrator, on a random port.
     */
    ConfigurableApplicationContext start(String name, String email, Class<?>... extraSources) {
        PostgreSQLContainer container = PostgresTestConfiguration.startedContainer();
        List<Class<?>> sources = new ArrayList<>(List.of(MainApplication.class));
        sources.addAll(List.of(extraSources));
        return new SpringApplicationBuilder(sources.toArray(Class<?>[]::new))
                .initializers(context -> context.getBeanFactory()
                        .registerSingleton("testClassesExcludeFilter", new TestClassesExcludeFilter()))
                .run("--server.port=0",
                        "--DB_URL=//" + container.getHost() + ":" + container.getFirstMappedPort() + "/" + database,
                        "--DB_USER=" + container.getUsername(), "--DB_PASSWORD=" + container.getPassword(),
                        "--INITIAL_ADMIN_NAME=" + name, "--INITIAL_ADMIN_EMAIL=" + email,
                        "--APP_PUBLIC_URL=" + PUBLIC_URL + "/", "--MAIL_MODE=log");
    }

    /**
     * FR-CAT-004: applies the migrations only up to the given version, to prepare data as an older
     * installation had it before the application applies the rest when it starts.
     */
    void migrateTo(String version) {
        PostgreSQLContainer container = PostgresTestConfiguration.startedContainer();
        Flyway.configure()
                .dataSource(url(database), container.getUsername(), container.getPassword())
                .target(version)
                .load()
                .migrate();
    }

    /**
     * Runs a statement that changes the database, to prepare a case.
     */
    void execute(String sql) throws SQLException {
        try (Connection connection = connect(database); Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /**
     * Returns the only row of the query, failing if there is not exactly one.
     */
    Map<String, Object> single(String query) throws SQLException {
        List<Map<String, Object>> rows = rows(query);
        if (rows.size() != 1) {
            throw new AssertionError("Expected one row of " + query + " but got " + rows.size());
        }
        return rows.getFirst();
    }

    /**
     * Returns every row of the query, with the timestamps as {@link OffsetDateTime}.
     */
    List<Map<String, Object>> rows(String query) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection connection = connect(database); Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(query)) {
            while (result.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (int column = 1; column <= result.getMetaData().getColumnCount(); column++) {
                    Object value = result.getObject(column);
                    if (value instanceof Timestamp) {
                        value = result.getObject(column, OffsetDateTime.class);
                    }
                    row.put(result.getMetaData().getColumnLabel(column), value);
                }
                rows.add(row);
            }
        }
        return rows;
    }

    /**
     * Returns every value of the given tables as text, to look for a secret in them.
     */
    String dump(List<String> tables) throws SQLException {
        StringBuilder text = new StringBuilder();
        for (String table : tables) {
            rows("SELECT * FROM " + table).forEach(row -> text.append(row.values()).append('\n'));
        }
        return text.toString();
    }

    /**
     * Returns the SHA-256 of a token in lower-case hexadecimal, as the database keeps it.
     */
    static String sha256(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static Connection connect(String name) throws SQLException {
        PostgreSQLContainer container = PostgresTestConfiguration.startedContainer();
        return DriverManager.getConnection(url(name), container.getUsername(), container.getPassword());
    }

    private static String url(String name) {
        PostgreSQLContainer container = PostgresTestConfiguration.startedContainer();
        return "jdbc:postgresql://" + container.getHost() + ":" + container.getFirstMappedPort() + "/" + name;
    }

    /**
     * Keeps the test classes out of the component scan of the started application, as Spring Boot
     * does for its own tests: the started application must not connect to the shared test database.
     */
    static final class TestClassesExcludeFilter extends TypeExcludeFilter {

        @Override
        public boolean match(MetadataReader reader, MetadataReaderFactory factory) {
            return reader.getAnnotationMetadata().hasAnnotation(TestConfiguration.class.getName())
                    || reader.getClassMetadata().getClassName().contains("Tests");
        }
    }
}
