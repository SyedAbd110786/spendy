/** PKR + date formatting per the design system voice rules. */

/** paisa → "1,250" (whole rupees, comma thousands, no decimals) */
export function rupees(paisa) {
  const r = Math.round(Math.abs(Number(paisa || 0)) / 100);
  return r.toLocaleString('en-PK');
}

/** paisa → "PKR 1,250" */
export function pkr(paisa) {
  return 'PKR ' + rupees(paisa);
}

/** share line under a group expense total: no prefix per the design */
export function share(paisa) {
  return rupees(paisa);
}

/** "2026-12-24" → "Dec 24" */
export function shortDate(iso) {
  if (!iso) return '';
  const d = new Date(iso + 'T00:00:00');
  return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
}

/** month key "2026-12" → "December 2026" */
export function longMonth(monthKey) {
  if (!monthKey) return '';
  const d = new Date(monthKey + '-01T00:00:00');
  return d.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
}

/** rupee text input → paisa integer (strips commas); null when invalid */
export function toPaisa(text) {
  if (text == null) return null;
  const cleaned = String(text).replace(/[,\s]/g, '');
  if (!cleaned || !/^\d+(\.\d{1,2})?$/.test(cleaned)) return null;
  return Math.round(parseFloat(cleaned) * 100);
}

/** "Hamza Tariq" → "HT" */
export function initials(name) {
  const parts = String(name || '').trim().split(/\s+/).filter(Boolean);
  return parts.slice(0, 2).map((p) => p[0].toUpperCase()).join('') || '?';
}
