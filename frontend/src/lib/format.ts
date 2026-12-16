export function formatInr(amount: number | null | undefined): string {
  if (amount == null || Number.isNaN(amount)) {
    return '₹0';
  }
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(amount);
}

export function formatInrCompact(amount: number | null | undefined): string {
  if (amount == null || Number.isNaN(amount)) {
    return '₹0';
  }
  if (amount >= 100000) {
    const lakhs = amount / 100000;
    return `₹${lakhs % 1 === 0 ? lakhs.toFixed(0) : lakhs.toFixed(2)} Lakh`;
  }
  return formatInr(amount);
}

export function formatKm(km: number): string {
  return `${new Intl.NumberFormat('en-IN').format(km)} km`;
}

export function formatDateTime(iso: string | null | undefined): string {
  if (!iso) return '—';
  const date = new Date(iso);
  return new Intl.DateTimeFormat('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date);
}

export type CountdownTier = 'normal' | 'soon' | 'urgent' | 'ended';

export function computeCountdown(
  endsAtIso: string,
  serverOffsetMs = 0,
  nowMs = Date.now()
): { text: string; tier: CountdownTier; remainingMs: number } {
  const adjustedNow = nowMs + serverOffsetMs;
  const remainingMs = new Date(endsAtIso).getTime() - adjustedNow;

  if (remainingMs <= 0) {
    return { text: 'Ended', tier: 'ended', remainingMs: 0 };
  }

  const totalSec = Math.floor(remainingMs / 1000);
  const days = Math.floor(totalSec / 86400);
  const hours = Math.floor((totalSec % 86400) / 3600);
  const minutes = Math.floor((totalSec % 3600) / 60);
  const seconds = totalSec % 60;

  let text: string;
  if (days > 0) {
    text = `${days}d ${hours}h ${minutes}m`;
  } else if (hours > 0) {
    text = `${hours}h ${String(minutes).padStart(2, '0')}m ${String(seconds).padStart(2, '0')}s`;
  } else {
    text = `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
  }

  let tier: CountdownTier = 'normal';
  if (totalSec <= 120) {
    tier = 'urgent';
  } else if (totalSec <= 3600) {
    tier = 'soon';
  }

  return { text, tier, remainingMs };
}
