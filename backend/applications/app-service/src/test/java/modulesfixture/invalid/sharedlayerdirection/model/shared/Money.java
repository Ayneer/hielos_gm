package modulesfixture.invalid.sharedlayerdirection.model.shared;

import modulesfixture.invalid.sharedlayerdirection.usecase.shared.Quantities;

/**
 * The shared model depends on the shared use cases, against the direction of the layers.
 */
public record Money(long cents) {

    public long atLeastOne() {
        return Quantities.atLeastOne(cents);
    }
}
