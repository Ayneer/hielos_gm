package co.hielosgm.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-002: the public address of the application, on which the recovery links are built, is
 * required at every start, because a user may ask for a link at any time.
 */
class PublicUrlConfigurationTests {

    private final PublicUrlConfiguration configuration = new PublicUrlConfiguration();

    @Test
    @DisplayName("FR-ACC-002: the public address of the environment is the base of the links")
    void publicUrlOfTheEnvironment() {
        assertThat(configuration.publicUrl("https://app.hielosgm.co/").value()).isEqualTo("https://app.hielosgm.co");
    }

    @ParameterizedTest(name = "FR-ACC-002: public address \"{0}\" stops the start")
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "app.hielosgm.co", "https://app.hielosgm.co?x=1"})
    @DisplayName("FR-ACC-002: a missing or invalid public address stops the start and names APP_PUBLIC_URL")
    void invalidPublicUrlStopsTheStart(String publicUrl) {
        assertThatThrownBy(() -> configuration.publicUrl(publicUrl))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_PUBLIC_URL")
                .hasCauseInstanceOf(IllegalArgumentException.class);
    }
}
