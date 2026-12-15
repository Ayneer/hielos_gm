package modulesfixture.invalid.entrypointsharedtomodule.entrypoint.api.shared;

import modulesfixture.invalid.entrypointsharedtomodule.entrypoint.api.sales.SaleResponse;

/**
 * The shared package of the entry points depends on a business module.
 */
public final class ResponseBodies {

    private ResponseBodies() {
    }

    public static SaleResponse empty() {
        return new SaleResponse("");
    }
}
