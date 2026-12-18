package co.hielosgm.entrypoint.api.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.shared.value.RequesterValue;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

/**
 * FR-ORG-003: the requester lives in the attributes of its own request, where any module reads it.
 */
class RequestersTests {

    private static final RequesterValue REQUESTER = new RequesterValue(
            UUID.fromString("00000000-0000-0000-0000-0000000000b1"),
            UUID.fromString("00000000-0000-0000-0000-0000000000c1"), List.of());

    @Test
    @DisplayName("FR-ORG-003: the requester that the filter keeps is read back only from the same request")
    void keepsRequesterInItsRequest() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/sites"));
        MockServerWebExchange other = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/sites"));

        Requesters.keep(exchange, REQUESTER);

        assertThat(Requesters.current(exchange)).contains(REQUESTER);
        assertThat(Requesters.require(exchange)).isEqualTo(REQUESTER);
        assertThat(Requesters.current(other)).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-003: a request that did not pass the session filter has no requester")
    void requestWithoutFilterHasNoRequester() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/sites"));

        assertThatThrownBy(() -> Requesters.require(exchange)).isInstanceOf(IllegalStateException.class);
    }
}
