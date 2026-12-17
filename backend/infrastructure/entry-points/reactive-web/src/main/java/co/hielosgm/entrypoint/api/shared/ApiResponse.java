package co.hielosgm.entrypoint.api.shared;

/**
 * ADR-010: the envelope of every successful answer with a body. {@code data} holds the resource as an
 * object, or the collection as an array. The errors never use it: they stay Problem Details (ADR-005),
 * and an answer without a body (202, 204) has no envelope. The key {@code meta}, for paging, arrives
 * with the first paged list.
 *
 * @param data the resource or the collection that the route returns
 * @param <T> the type of the resource or of the collection
 */
public record ApiResponse<T>(T data) {

    /**
     * Wraps the resource or the collection of an answer.
     */
    public static <T> ApiResponse<T> of(T data) {
        return new ApiResponse<>(data);
    }
}
