package modulesfixture.valid.drivenadapter.r2dbc.sales;

import java.math.BigDecimal;

/**
 * Row of the sample table.
 */
public record SaleRow(String id, BigDecimal total) {
}
