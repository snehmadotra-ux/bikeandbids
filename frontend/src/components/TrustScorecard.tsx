import { ShieldCheck, ShieldAlert, Lock, FileCheck2, Landmark, AlertTriangle } from 'lucide-react';
import type { VerificationBadges } from '../types/api';
import { formatInr } from '../lib/format';

export function TrustScorecard({ badges }: { badges: VerificationBadges }) {
  return (
    <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2">
            <ShieldCheck className="h-5 w-5 text-emerald-600" />
            <h2 className="text-base font-bold text-slate-900">
              BikeFax™ Vehicle Verification Badges
            </h2>
          </div>
          <p className="mt-0.5 text-xs text-slate-500">
            Seller-consented DigiLocker RC &amp; eChallan snapshot (non-PII public summary)
          </p>
        </div>

        <span
          className={`rounded-full px-3 py-1 text-xs font-semibold ${
            badges.rcVerified
              ? 'bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200'
              : 'bg-slate-100 text-slate-600 ring-1 ring-slate-200'
          }`}
        >
          {badges.rcVerified ? 'DigiLocker RC Verified' : 'Verification Pending'}
        </span>
      </div>

      {badges.rcVerified ? (
        <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-3">
          <BadgeTile
            ok={!badges.blacklisted}
            label="Blacklist / Theft"
            value={badges.blacklisted ? 'Flagged' : 'Clean Record'}
            icon={badges.blacklisted ? AlertTriangle : ShieldCheck}
          />
          <BadgeTile
            ok={!badges.hypothecated}
            label="Loan / Hypothecation"
            value={
              badges.hypothecated
                ? badges.financerName || 'Active Loan'
                : 'No Active Loan'
            }
            icon={Landmark}
          />
          <BadgeTile
            ok={badges.insuranceActive && badges.pucActive}
            label="Insurance & PUC"
            value={
              badges.insuranceActive && badges.pucActive
                ? 'Both Active'
                : 'Check Validity'
            }
            icon={FileCheck2}
          />
          <BadgeTile
            ok={badges.pendingChallanCount === 0}
            label="Pending eChallans"
            value={
              badges.pendingChallanCount === 0
                ? 'Zero Pending'
                : `${badges.pendingChallanCount} (${formatInr(badges.pendingChallanTotal)})`
            }
            icon={badges.pendingChallanCount > 0 ? ShieldAlert : ShieldCheck}
          />
        </div>
      ) : (
        <p className="mt-3 rounded-xl bg-slate-50 px-3.5 py-2.5 text-xs text-slate-600">
          Seller has not linked DigiLocker RC yet. A mechanic will verify physical documents at handover.
        </p>
      )}

      <div className="mt-4 flex items-start gap-2.5 rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-xs text-slate-600">
        <Lock className="mt-0.5 h-4 w-4 shrink-0 text-teal-700" />
        <span>
          <strong className="text-slate-800">DPDPA Privacy Isolation:</strong> Raw RC number,
          chassis stamp, engine number, and owner identity remain encrypted via{' '}
          <strong>HashiCorp Vault Transit</strong> and unlock exclusively for the assigned delivery
          mechanic during active handover inspection.
        </span>
      </div>
    </section>
  );
}

function BadgeTile({
  ok,
  label,
  value,
  icon: Icon,
}: {
  ok: boolean;
  label: string;
  value: string;
  icon: typeof ShieldCheck;
}) {
  return (
    <div
      className={`rounded-xl border px-3 py-2.5 ${
        ok ? 'border-emerald-200 bg-emerald-50/50' : 'border-amber-200 bg-amber-50/60'
      }`}
    >
      <div className="flex items-center gap-1.5 text-[11px] font-medium text-slate-500">
        <Icon className={`h-3.5 w-3.5 ${ok ? 'text-emerald-600' : 'text-amber-600'}`} />
        <span>{label}</span>
      </div>
      <p className="mt-1 text-xs font-bold text-slate-900">{value}</p>
    </div>
  );
}
