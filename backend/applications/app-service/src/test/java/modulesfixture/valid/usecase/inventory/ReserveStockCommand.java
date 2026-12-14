package modulesfixture.valid.usecase.inventory;

/**
 * Command of the public use case of the module inventory.
 */
public record ReserveStockCommand(String productId, int quantity) {
}
