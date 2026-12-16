package co.hielosgm.config;

import co.hielosgm.model.access.value.PublicUrlValue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * FR-ACC-002: the public address of the application ({@code app.public-url}, variable
 * {@code APP_PUBLIC_URL}), on which the links sent by email are built (ADR-006).
 *
 * <p>A user may ask for a recovery link at any time, so every start needs a valid address; without it
 * the application does not start, with a message that names the variable.
 */
@Configuration(proxyBeanMethods = false)
public class PublicUrlConfiguration {

    /**
     * Returns the public address of the environment.
     *
     * @throws IllegalStateException if the address is missing or is not an http or https URL
     */
    @Bean
    PublicUrlValue publicUrl(@Value("${app.public-url:}") String publicUrl) {
        try {
            return new PublicUrlValue(publicUrl);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Invalid public address of the application: " + exception.getMessage()
                    + ". Set APP_PUBLIC_URL, for example https://app.hielosgm.co.", exception);
        }
    }
}
