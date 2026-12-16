import { useEffect, useState } from 'react';
import { Clock } from 'lucide-react';
import { computeCountdown } from '../lib/format';

interface CountdownBadgeProps {
  endsAt: string;
  serverOffsetMs?: number;
  compact?: boolean;
}

export function CountdownBadge({ endsAt, serverOffsetMs = 0, compact = false }: CountdownBadgeProps) {
  const [nowMs, setNowMs] = useState(() => Date.now());

  useEffect(() => {
    const id = window.setInterval(() => setNowMs(Date.now()), 1000);
    return () => window.clearInterval(id);
  }, []);

  const { text, tier } = computeCountdown(endsAt, serverOffsetMs, nowMs);

  const tierClasses: Record<string, string> = {
    normal: 'bg-slate-800 text-slate-100 border-slate-700',
    soon: 'bg-amber-500/15 text-amber-300 border-amber-400/40',
    urgent: 'bg-rose-600 text-white border-rose-400 animate-pulse',
    ended: 'bg-slate-200 text-slate-600 border-slate-300',
  };

  return (
    <span
      className={`font-mono-tabular inline-flex items-center gap-1.5 rounded-lg border px-2.5 py-1 font-semibold ${
        compact ? 'text-xs' : 'text-sm'
      } ${tierClasses[tier]}`}
    >
      <Clock className={compact ? 'h-3 w-3' : 'h-3.5 w-3.5'} />
      <span>{text}</span>
    </span>
  );
}
