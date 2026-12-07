package modulesfixture.valid.inventory.port.in;

public record ReserveStockCommand(String productCode, int quantity) {
}
