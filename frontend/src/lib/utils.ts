import { clsx, type ClassValue } from 'clsx';
import { twMerge } from 'tailwind-merge';

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatCurrency(amount?: number | null, currency = 'INR') {
  if (amount === undefined || amount === null) return '—';
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency,
    maximumFractionDigits: 2,
  }).format(amount);
}

export function formatDate(value?: string | null) {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
}

export function getDepartmentTheme(code?: string) {
  switch (code) {
    case 'TECHNICAL':
      return {
        label: 'Technical',
        badge: 'bg-blue-100 text-blue-800 border-blue-200',
        border: 'border-l-blue-600',
        headerBg: 'bg-gradient-to-r from-blue-900 to-blue-700',
        accentText: 'text-blue-700',
        softBg: 'bg-blue-50',
        button: 'bg-blue-700 hover:bg-blue-800 text-white',
      };
    case 'FREELANCE_HR':
      return {
        label: 'Freelance HR',
        badge: 'bg-purple-100 text-purple-800 border-purple-200',
        border: 'border-l-purple-600',
        headerBg: 'bg-gradient-to-r from-purple-900 to-purple-700',
        accentText: 'text-purple-700',
        softBg: 'bg-purple-50',
        button: 'bg-purple-700 hover:bg-purple-800 text-white',
      };
    case 'TELECALLER':
      return {
        label: 'Telecaller',
        badge: 'bg-emerald-100 text-emerald-800 border-emerald-200',
        border: 'border-l-emerald-600',
        headerBg: 'bg-gradient-to-r from-emerald-900 to-emerald-700',
        accentText: 'text-emerald-700',
        softBg: 'bg-emerald-50',
        button: 'bg-emerald-700 hover:bg-emerald-800 text-white',
      };
    default:
      return {
        label: code || 'Department',
        badge: 'bg-slate-100 text-slate-800 border-slate-200',
        border: 'border-l-slate-600',
        headerBg: 'bg-gradient-to-r from-slate-900 to-slate-700',
        accentText: 'text-slate-700',
        softBg: 'bg-slate-50',
        button: 'bg-slate-800 hover:bg-slate-900 text-white',
      };
  }
}

export function getStatusBadgeClass(status?: string) {
  switch (status) {
    case 'ACCEPTED':
    case 'APPROVED':
    case 'ACTIVE':
    case 'SELECTED':
    case 'ONBOARDED':
    case 'OFFER_ACCEPTED':
      return 'bg-emerald-100 text-emerald-800 border-emerald-200';
    case 'ISSUED':
    case 'SENT':
    case 'OFFER_ISSUED':
      return 'bg-blue-100 text-blue-800 border-blue-200';
    case 'PENDING_APPROVAL':
    case 'INTERVIEW_SCHEDULED':
    case 'SCREENING':
    case 'ON_NOTICE':
    case 'PENDING':
      return 'bg-amber-100 text-amber-800 border-amber-200';
    case 'REJECTED':
    case 'DECLINED':
    case 'OFFER_DECLINED':
    case 'TERMINATED':
    case 'REVOKED':
      return 'bg-rose-100 text-rose-800 border-rose-200';
    default:
      return 'bg-slate-100 text-slate-700 border-slate-200';
  }
}
