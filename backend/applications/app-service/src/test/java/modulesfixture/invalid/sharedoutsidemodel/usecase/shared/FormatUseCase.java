package modulesfixture.invalid.sharedoutsidemodel.usecase.shared;

/**
 * The module shared only exists in the model layer.
 */
public class FormatUseCase {

    public String execute(String text) {
        return text;
    }
}
