package co.hielosgm.config;

import co.hielosgm.model.shared.value.BusinessTimeValue;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * NFR-DATA-005: the clock and the business time that the application injects.
 *
 * <p>It lives in app-service because {@code model.shared} only depends on Java. Tests replace the
 * clock with a fixed one.
 */
@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {

    /** System clock in UTC; business dates apply America/Bogota through {@link BusinessTimeValue}. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** Business time over the injected clock. */
    @Bean
    public BusinessTimeValue businessTime(Clock clock) {
        return new BusinessTimeValue(clock);
    }
}
