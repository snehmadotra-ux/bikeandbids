import { Bike } from 'lucide-react';

export function BikePlaceholder({ brand, model }: { brand: string; model: string }) {
  return (
    <div className="flex h-full w-full flex-col items-center justify-center bg-gradient-to-br from-slate-200 via-slate-100 to-slate-200 text-slate-400">
      <Bike className="h-14 w-14 stroke-[1.4]" />
      <span className="mt-2 text-xs font-medium tracking-wide text-slate-500">
        {brand} {model}
      </span>
    </div>
  );
}
