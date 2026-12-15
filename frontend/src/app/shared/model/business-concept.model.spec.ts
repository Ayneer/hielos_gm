import { BusinessConceptLabel } from './business-concept.model';

// NFR-UX-001: the interface tells apart sales, collections, cash, what customers owe, what the
// business owes them and each profit, always with the same Spanish names from SPEC.

describe('NFR-UX-001 labels of the business concepts', () => {
  it('NFR-UX-001 names each concept as SPEC does', () => {
    expect({ ...BusinessConceptLabel }).toEqual({
      Sales: 'Ventas',
      Collections: 'Cobros',
      Cash: 'Caja',
      AccountsReceivable: 'Cuentas por cobrar',
      CustomerCredit: 'Saldo a favor',
      DeliveredSalesProfit: 'Utilidad de ventas entregadas',
      CollectedProfit: 'Utilidad cobrada',
    });
  });

  it('NFR-UX-001 gives every concept a different label', () => {
    const labels = Object.values(BusinessConceptLabel);

    expect(new Set(labels.map((label) => label.toLowerCase())).size).toBe(labels.length);
  });

  it('NFR-UX-001 never uses the ambiguous word "crédito" alone', () => {
    for (const label of Object.values(BusinessConceptLabel)) {
      expect(label.toLowerCase()).not.toMatch(new RegExp('^cr[ée]ditos?$'));
    }
  });

  it('NFR-UX-001 keeps the two profits apart from sales and cash', () => {
    const { Sales: sales, Cash: cash } = BusinessConceptLabel;
    const { DeliveredSalesProfit: deliveredSalesProfit, CollectedProfit: collectedProfit } =
      BusinessConceptLabel;

    expect(deliveredSalesProfit).not.toBe(collectedProfit);
    expect([deliveredSalesProfit, collectedProfit]).not.toContain(sales);
    expect([deliveredSalesProfit, collectedProfit]).not.toContain(cash);
  });

  it('NFR-UX-001 writes the labels in Spanish without technical identifiers', () => {
    for (const label of Object.values(BusinessConceptLabel)) {
      expect(label).toMatch(new RegExp('^[A-ZÁÉÍÓÚÑ][a-záéíóúñ ]+$'));
    }
  });
});
