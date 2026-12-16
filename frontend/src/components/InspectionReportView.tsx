import { CheckCircle2, AlertTriangle, XCircle, ShieldCheck } from 'lucide-react';
import type { InspectionReport } from '../types/api';
import { formatDateTime, formatInr } from '../lib/format';

export function InspectionReportView({ report }: { report: InspectionReport }) {
  const verdictStyles = {
    GREEN: {
      box: 'border-emerald-300 bg-emerald-50 text-emerald-950',
      badge: 'bg-emerald-600 text-white',
      label: 'VERDICT GREEN — Bike Matches Listing & Clean Docs',
    },
    YELLOW: {
      box: 'border-amber-300 bg-amber-50 text-amber-950',
      badge: 'bg-amber-500 text-slate-950',
      label: 'VERDICT YELLOW — Minor Wear Found (Repair Deduction Applied)',
    },
    RED: {
      box: 'border-rose-300 bg-rose-50 text-rose-950',
      badge: 'bg-rose-600 text-white',
      label: 'VERDICT RED — Critical Issue / Walk Away Safely',
    },
  }[report.verdict];

  return (
    <div className="space-y-5 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className={`rounded-xl border p-4 ${verdictStyles.box}`}>
        <div className="flex flex-wrap items-center justify-between gap-2">
          <span className={`rounded-full px-3 py-1 text-xs font-extrabold ${verdictStyles.badge}`}>
            {report.verdict}
          </span>
          <span className="text-xs opacity-75">Completed {formatDateTime(report.completedAt)}</span>
        </div>
        <h3 className="mt-2 text-base font-bold">{verdictStyles.label}</h3>
        {report.mechanicNotes && <p className="mt-1 text-sm opacity-90">{report.mechanicNotes}</p>}
      </div>

      {/* Sub-score gauges */}
      <div className="grid gap-3 sm:grid-cols-3">
        <ScoreCard label="Engine & Gearbox" score={report.engineScore} />
        <ScoreCard label="Chassis & Frame" score={report.frameScore} />
        <ScoreCard label="Electricals & Cluster" score={report.electricalScore} />
      </div>

      {/* Financial adjustment & authenticity */}
      <div className="grid gap-4 rounded-xl border border-slate-200 bg-slate-50 p-4 sm:grid-cols-2">
        <div className="space-y-1.5 text-sm">
          <div className="flex items-center gap-2">
            <ShieldCheck
              className={`h-4 w-4 ${report.rcChassisMatched ? 'text-emerald-600' : 'text-rose-600'}`}
            />
            <span className="font-medium text-slate-800">
              RC / Chassis / Engine Stamp:{' '}
              <strong>{report.rcChassisMatched ? 'Matched Vaulted RC' : 'MISMATCHED'}</strong>
            </span>
          </div>
          <div className="flex items-center gap-2">
            {report.odoTamperFlag ? (
              <XCircle className="h-4 w-4 text-rose-600" />
            ) : (
              <CheckCircle2 className="h-4 w-4 text-emerald-600" />
            )}
            <span className="font-medium text-slate-800">
              Odometer Wear Check:{' '}
              <strong>{report.odoTamperFlag ? 'Tamper Suspected' : 'Consistent'}</strong>
            </span>
          </div>
        </div>

        <div className="space-y-1 text-sm sm:text-right">
          <p className="text-slate-600">
            Agreed Price: <strong className="font-mono-tabular">{formatInr(report.originalAgreedPrice)}</strong>
          </p>
          <p className="text-amber-700">
            Repair Deduction: <strong className="font-mono-tabular">− {formatInr(report.repairDeduction)}</strong>
          </p>
          <p className="text-base font-extrabold text-slate-900">
            Final Direct Pay:{' '}
            <span className="font-mono-tabular text-emerald-700">
              {formatInr(report.adjustedPayableAmount)}
            </span>
          </p>
        </div>
      </div>

      {/* Itemized checks */}
      <div>
        <h4 className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-500">
          Checklist Findings ({report.items.length})
        </h4>
        <div className="divide-y divide-slate-100 rounded-xl border border-slate-200">
          {report.items.map((item) => (
            <div key={item.id} className="flex flex-wrap items-center justify-between gap-2 px-3.5 py-2.5 text-sm">
              <div className="flex items-start gap-2.5">
                {item.checkStatus === 'PASS' && <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />}
                {item.checkStatus === 'WARN' && <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-500" />}
                {item.checkStatus === 'FAIL' && <XCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />}
                <div>
                  <p className="font-medium text-slate-900">{item.itemName}</p>
                  <p className="text-xs text-slate-500">
                    {item.category}
                    {item.notes ? ` • ${item.notes}` : ''}
                  </p>
                </div>
              </div>
              {item.repairEstimate > 0 && (
                <span className="font-mono-tabular rounded-md bg-amber-50 px-2 py-0.5 text-xs font-semibold text-amber-800">
                  Est. {formatInr(item.repairEstimate)}
                </span>
              )}
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

function ScoreCard({ label, score }: { label: string; score: number }) {
  const barColor =
    score >= 80 ? 'bg-emerald-500' : score >= 50 ? 'bg-amber-500' : 'bg-rose-500';
  return (
    <div className="rounded-xl border border-slate-200 p-3">
      <div className="flex items-center justify-between text-xs font-semibold text-slate-700">
        <span>{label}</span>
        <span className="font-mono-tabular text-sm font-bold text-slate-900">{score}/100</span>
      </div>
      <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-100">
        <div className={`h-full rounded-full ${barColor}`} style={{ width: `${score}%` }} />
      </div>
    </div>
  );
}
