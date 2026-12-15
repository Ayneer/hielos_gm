package co.hielosgm.config;

import static org.assertj.core.api.Assertions.assertThat;

import co.hielosgm.PostgresTestConfiguration;
import co.hielosgm.model.shared.value.BusinessTimeValue;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * NFR-DATA-005: Spring provides the system clock and the business time to inject.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class TimeConfigurationTests {

    @Autowired
    private Clock clock;

    @Autowired
    private BusinessTimeValue businessTime;

    @Test
    @DisplayName("NFR-DATA-005: the injectable clock is the system clock in UTC")
    void providesSystemClock() {
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.UTC);
        assertThat(Duration.between(clock.instant(), Instant.now()).abs()).isLessThan(Duration.ofSeconds(5));
    }

    @Test
    @DisplayName("NFR-DATA-005: the business time uses the injectable clock")
    void businessTimeUsesClock() {
        assertThat(Duration.between(businessTime.now(), clock.instant()).abs()).isLessThan(Duration.ofSeconds(5));
        assertThat(businessTime.today()).isEqualTo(BusinessTimeValue.businessDateOf(businessTime.now()));
    }

    @Test
    @DisplayName("NFR-DATA-005: the configuration builds the beans without Spring")
    void buildsBeansDirectly() {
        TimeConfiguration configuration = new TimeConfiguration();
        Clock fixed = Clock.fixed(Instant.parse("2026-12-08T04:59:59Z"), ZoneOffset.UTC);

        assertThat(configuration.clock().getZone()).isEqualTo(ZoneOffset.UTC);
        assertThat(configuration.businessTime(fixed).now()).isEqualTo(fixed.instant());
    }
}
