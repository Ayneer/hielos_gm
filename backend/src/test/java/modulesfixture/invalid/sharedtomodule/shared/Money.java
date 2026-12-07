package modulesfixture.invalid.sharedtomodule.shared;

import modulesfixture.invalid.sharedtomodule.sales.port.in.SaleResult;

/**
 * The shared module must not depend on any domain module.
 */
public record Money(SaleResult source) {
}
