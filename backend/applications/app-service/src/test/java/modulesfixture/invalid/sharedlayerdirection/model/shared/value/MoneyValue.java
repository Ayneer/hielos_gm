package modulesfixture.invalid.sharedlayerdirection.model.shared.value;

import modulesfixture.invalid.sharedlayerdirection.usecase.shared.Quantities;

/**
 * The shared model depends on the shared use cases, against the direction of the layers.
 */
public record MoneyValue(long cents) {

    public long atLeastOne() {
        return Quantities.atLeastOne(cents);
    }
}
