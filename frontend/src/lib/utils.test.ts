import { describe, it, expect } from 'vitest';
import { formatCurrency, getDepartmentTheme, getStatusBadgeClass } from './utils';

describe('utils', () => {
  it('formats INR currency accurately', () => {
    expect(formatCurrency(6000)).toContain('6,000');
    expect(formatCurrency(null)).toBe('—');
  });

  it('assigns distinct department visual identities', () => {
    expect(getDepartmentTheme('TECHNICAL').badge).toContain('blue');
    expect(getDepartmentTheme('FREELANCE_HR').badge).toContain('purple');
    expect(getDepartmentTheme('TELECALLER').badge).toContain('emerald');
  });

  it('maps offer and candidate statuses to badge classes', () => {
    expect(getStatusBadgeClass('ACCEPTED')).toContain('emerald');
    expect(getStatusBadgeClass('REJECTED')).toContain('rose');
    expect(getStatusBadgeClass('PENDING_APPROVAL')).toContain('amber');
  });
});
