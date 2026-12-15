// NFR-UX-001: the names that the interface uses for the money concepts of SPEC, so that every
// screen tells them apart in the same way. What customers owe is "Cuentas por cobrar" and what the
// business owes a customer is "Saldo a favor"; "Créditos" alone is never used, because SPEC calls
// both things a credit.

export enum BusinessConceptLabel {
  Sales = 'Ventas',
  Collections = 'Cobros',
  Cash = 'Caja',
  AccountsReceivable = 'Cuentas por cobrar',
  CustomerCredit = 'Saldo a favor',
  DeliveredSalesProfit = 'Utilidad de ventas entregadas',
  CollectedProfit = 'Utilidad cobrada',
}
