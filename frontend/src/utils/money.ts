/** Cents-to-display formatting only - all arithmetic happens server-side in integer cents. */
export function formatCents(cents: number, currency = "EGP"): string {
  return `${(cents / 100).toFixed(2)} ${currency}`;
}
