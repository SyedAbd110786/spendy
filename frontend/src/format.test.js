import { describe, it, expect } from 'vitest';
import { rupees, pkr, shortDate, toPaisa, initials } from './lib/format.js';

describe('currency + date formatting (design voice rules)', () => {
  it('formats whole rupees with comma separators and no decimals', () => {
    expect(pkr(45000)).toBe('PKR 450');
    expect(pkr(485000)).toBe('PKR 4,850');
    expect(pkr(18400000)).toBe('PKR 184,000');
    expect(rupees(0)).toBe('0');
  });

  it('rounds fractional rupees when displaying', () => {
    expect(rupees(21350)).toBe('214');
  });

  it('converts rupee input to paisa', () => {
    expect(toPaisa('850')).toBe(85000);
    expect(toPaisa('1,250')).toBe(125000);
    expect(toPaisa('212.5')).toBe(21250);
    expect(toPaisa('abc')).toBe(null);
    expect(toPaisa('')).toBe(null);
  });

  it('formats short dates like the design (Dec 24)', () => {
    expect(shortDate('2026-12-24')).toBe('Dec 24');
  });

  it('derives initials for avatar wells', () => {
    expect(initials('Hamza Tariq')).toBe('HT');
    expect(initials('Ali')).toBe('A');
  });
});
