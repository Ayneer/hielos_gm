package conventionsfixture.invalid.sharedusecasewithtwomethods.usecase.shared;

/**
 * A class in the shared package of the use cases that is named UseCase must still be one action.
 */
public class FormatUseCase {

    public String execute(String text) {
        return text;
    }

    public String trimmed(String text) {
        return text.strip();
    }
}
