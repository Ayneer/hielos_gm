package co.hielosgm;

import co.hielosgm.shared.BusinessTime;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * NFR-DATA-005: the clock and the business time that the application injects.
 *
 * <p>It lives outside the module shared because shared only depends on Java. Tests replace the
 * clock with a fixed one.
 */
@Configuration(proxyBeanMethods = false)
public class TimeConfiguration {

    /** System clock in UTC; business dates apply America/Bogota through {@link BusinessTime}. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** Business time over the injected clock. */
    @Bean
    public BusinessTime businessTime(Clock clock) {
        return new BusinessTime(clock);
    }
}
