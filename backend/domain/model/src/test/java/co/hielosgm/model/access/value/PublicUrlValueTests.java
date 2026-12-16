package co.hielosgm.model.access.value;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * FR-ACC-009: the public address of the application, on which the password links are built, is an
 * http or https URL without query or fragment.
 */
class PublicUrlValueTests {

    @ParameterizedTest(name = "FR-ACC-009: \"{0}\" is kept as https://app.hielosgm.co")
    @ValueSource(strings = {"https://app.hielosgm.co", "https://app.hielosgm.co/", "  https://app.hielosgm.co  "})
    @DisplayName("FR-ACC-009: the address is kept without surrounding spaces or a final slash")
    void isNormalized(String text) {
        PublicUrlValue url = new PublicUrlValue(text);

        assertThat(url.value()).isEqualTo("https://app.hielosgm.co");
        assertThat(url).hasToString("https://app.hielosgm.co");
    }

    @Test
    @DisplayName("FR-ACC-009: the address of dev, http://localhost:4200, is accepted")
    void acceptsHttpOfDev() {
        assertThat(new PublicUrlValue("http://localhost:4200").value()).isEqualTo("http://localhost:4200");
    }

    @Test
    @DisplayName("FR-ACC-009: a link is the address followed by the path")
    void buildsLinks() {
        assertThat(new PublicUrlValue("https://app.hielosgm.co/").buildLink("/auth/create-password?token=abc"))
                .isEqualTo("https://app.hielosgm.co/auth/create-password?token=abc");
    }

    @ParameterizedTest(name = "FR-ACC-009: \"{0}\" is not a public address")
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "app.hielosgm.co", "ftp://app.hielosgm.co", "https://", "https://app hielos",
        "https:///path", "https://app.hielosgm.co?x=1", "https://app.hielosgm.co#start"})
    @DisplayName("FR-ACC-009: a missing or invalid public address is rejected")
    void invalidAddressIsRejected(String text) {
        assertThatThrownBy(() -> new PublicUrlValue(text)).isInstanceOf(IllegalArgumentException.class);
    }
}
