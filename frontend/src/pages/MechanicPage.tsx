import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Lock, Play, ShieldAlert, ShieldCheck, Wrench } from 'lucide-react';
import { apiRequest } from '../lib/api';
import { useAuth } from '../lib/auth';
import { formatDateTime, formatInr } from '../lib/format';
import type {
  BookingItem,
  CheckStatus,
  ChecklistTemplate,
  InspectionReport,
  MechanicDossier,
  MechanicProfile,
} from '../types/api';

interface ChecklistFormItem {
  category: string;
  itemName: string;
  critical: boolean;
  checkStatus: CheckStatus;
  repairEstimate: string;
  notes: string;
}

export function MechanicPage() {
  const { authenticated, profile, login } = useAuth();
  const [mechProfile, setMechProfile] = useState<MechanicProfile | null>(null);
  const [serviceCity, setServiceCity] = useState('Pune');
  const [specialization, setSpecialization] = useState('Royal Enfield, KTM & Commuters');
  const [available, setAvailable] = useState(true);

  const [openSlots, setOpenSlots] = useState<BookingItem[]>([]);
  const [myJobs, setMyJobs] = useState<BookingItem[]>([]);
  const [templates, setTemplates] = useState<ChecklistTemplate[]>([]);

  const [activeBookingId, setActiveBookingId] = useState<number | null>(null);
  const [dossier, setDossier] = useState<MechanicDossier | null>(null);
  const [dossierError, setDossierError] = useState<string | null>(null);

  const [engineScore, setEngineScore] = useState(90);
  const [frameScore, setFrameScore] = useState(92);
  const [electricalScore, setElectricalScore] = useState(90);
  const [rcChassisMatched, setRcChassisMatched] = useState(true);
  const [odoTamperFlag, setOdoTamperFlag] = useState(false);
  const [mechanicNotes, setMechanicNotes] = useState('');
  const [items, setItems] = useState<ChecklistFormItem[]>([]);

  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const loadWorkspace = useCallback(async () => {
    if (!authenticated || (profile?.role !== 'MECHANIC' && profile?.role !== 'ADMIN')) return;
    try {
      const [meProf, slots, jobs, tmpl] = await Promise.all([
        apiRequest<MechanicProfile>('/api/v1/mechanics/me'),
        apiRequest<BookingItem[]>('/api/v1/bookings/open-slots'),
        apiRequest<BookingItem[]>('/api/v1/bookings/mine'),
        apiRequest<ChecklistTemplate[]>('/api/v1/inspections/checklist-templates'),
      ]);
      setMechProfile(meProf);
      setServiceCity(meProf.serviceCity);
      setSpecialization(meProf.specialization);
      setAvailable(meProf.available);
      setOpenSlots(slots);
      setMyJobs(jobs);
      setTemplates(tmpl);
      setItems(
        tmpl.map((t) => ({
          category: t.category,
          itemName: t.itemName,
          critical: t.critical,
          checkStatus: 'PASS',
          repairEstimate: '0',
          notes: '',
        }))
      );
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  }, [authenticated, profile?.role]);

  useEffect(() => {
    void loadWorkspace();
  }, [loadWorkspace]);

  const handleSaveProfile = async (e: FormEvent) => {
    e.preventDefault();
    try {
      const updated = await apiRequest<MechanicProfile>('/api/v1/mechanics/me', {
        method: 'PUT',
        body: JSON.stringify({ serviceCity, specialization, available }),
      });
      setMechProfile(updated);
      setFeedback({ type: 'ok', text: 'Mechanic profile updated.' });
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  const handleClaimSlot = async (bookingId: number) => {
    setFeedback(null);
    try {
      await apiRequest(`/api/v1/bookings/${bookingId}/assign-mechanic`, { method: 'POST' });
      setFeedback({ type: 'ok', text: `Claimed booking #${bookingId}. You can now unlock the RC dossier.` });
      setActiveBookingId(bookingId);
      await loadWorkspace();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  const handleStartInspection = async (bookingId: number) => {
    setFeedback(null);
    try {
      await apiRequest(`/api/v1/bookings/${bookingId}/start-inspection`, { method: 'POST' });
      setActiveBookingId(bookingId);
      await loadWorkspace();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  const handleUnlockDossier = async (bookingId: number) => {
    setActiveBookingId(bookingId);
    setDossier(null);
    setDossierError(null);
    try {
      const data = await apiRequest<MechanicDossier>(
        `/api/v1/bookings/${bookingId}/verification-dossier`
      );
      setDossier(data);
    } catch (err) {
      setDossierError((err as Error).message);
    }
  };

  const handleSubmitInspection = async (e: FormEvent) => {
    e.preventDefault();
    if (!activeBookingId) return;
    setFeedback(null);
    try {
      const report = await apiRequest<InspectionReport>(
        `/api/v1/bookings/${activeBookingId}/inspection`,
        {
          method: 'POST',
          body: JSON.stringify({
            engineScore: Number(engineScore),
            frameScore: Number(frameScore),
            electricalScore: Number(electricalScore),
            rcChassisMatched,
            odoTamperFlag,
            mechanicNotes: mechanicNotes || null,
            items: items.map((it) => ({
              category: it.category,
              itemName: it.itemName,
              checkStatus: it.checkStatus,
              repairEstimate: Number(it.repairEstimate || '0'),
              critical: it.critical,
              notes: it.notes || null,
            })),
          }),
        }
      );
      setFeedback({
        type: 'ok',
        text: `Inspection submitted for #${activeBookingId}: Verdict ${report.verdict} (Deduction ${formatInr(report.repairDeduction)}).`,
      });
      setDossier(null);
      await loadWorkspace();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  if (!authenticated) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <h1 className="text-2xl font-extrabold text-slate-900">Mechanic Inspection Workbench</h1>
        <p className="mt-2 text-sm text-slate-600">
          Sign in with a <strong>MECHANIC</strong> account (<code>mechanic@bikeandbids.in</code>) to claim delivery slots, unlock Vault-encrypted RC dossiers, and submit 24-point checklists.
        </p>
        <button
          type="button"
          onClick={login}
          className="mt-5 rounded-xl bg-emerald-500 px-5 py-2.5 text-sm font-bold text-slate-950"
        >
          Sign In as Mechanic
        </button>
      </div>
    );
  }

  if (profile && profile.role !== 'MECHANIC' && profile.role !== 'ADMIN') {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <p className="text-base font-bold text-slate-900">
          Signed in as <span className="text-teal-700">{profile.role}</span>.
        </p>
        <p className="mt-1 text-sm text-slate-600">
          Restricted to <code>MECHANIC</code> accounts (<code>mechanic@bikeandbids.in</code>).
        </p>
      </div>
    );
  }

  const totalDeduction = items.reduce((sum, it) => sum + Number(it.repairEstimate || 0), 0);

  return (
    <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900">Mechanic Inspection Workbench</h1>
          <p className="mt-1 text-sm text-slate-600">
            Claim paid delivery slots, decrypt Vaulted RC dossiers on-site, and run the {templates.length}-point inspection.
          </p>
        </div>
        {mechProfile && (
          <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-2 text-xs font-semibold text-emerald-900">
            Completed Inspections: <strong>{mechProfile.completedInspections}</strong> • Rating:{' '}
            <strong>{mechProfile.rating}★</strong>
          </div>
        )}
      </div>

      {feedback && (
        <div
          className={`mt-4 rounded-xl border px-4 py-3 text-sm font-medium ${
            feedback.type === 'ok'
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-rose-200 bg-rose-50 text-rose-800'
          }`}
        >
          {feedback.text}
        </div>
      )}

      {/* Profile Bar */}
      <form
        onSubmit={handleSaveProfile}
        className="mt-5 flex flex-wrap items-end gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm"
      >
        <label className="text-xs font-semibold text-slate-700">
          Service City
          <input
            value={serviceCity}
            onChange={(e) => setServiceCity(e.target.value)}
            className="mt-1 block rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
          />
        </label>
        <label className="min-w-64 flex-1 text-xs font-semibold text-slate-700">
          Specialization
          <input
            value={specialization}
            onChange={(e) => setSpecialization(e.target.value)}
            className="mt-1 block w-full rounded-xl border border-slate-200 px-3 py-1.5 text-xs"
          />
        </label>
        <label className="flex items-center gap-2 pb-1.5 text-xs font-semibold text-slate-700">
          <input
            type="checkbox"
            checked={available}
            onChange={(e) => setAvailable(e.target.checked)}
          />
          Available for Dispatch
        </label>
        <button
          type="submit"
          className="rounded-xl bg-slate-900 px-4 py-2 text-xs font-bold text-white"
        >
          Save Profile
        </button>
      </form>

      <div className="mt-6 grid gap-6 lg:grid-cols-12">
        {/* Left: Open Slots & Assigned Jobs */}
        <div className="space-y-6 lg:col-span-5">
          <section className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
            <h2 className="flex items-center gap-2 text-sm font-bold text-slate-900">
              <Wrench className="h-4 w-4 text-teal-700" />
              Open Paid Slots ({openSlots.length})
            </h2>
            <div className="mt-3 space-y-2.5">
              {openSlots.length === 0 ? (
                <p className="text-xs text-slate-500">No unclaimed paid delivery bookings right now.</p>
              ) : (
                openSlots.map((slot) => (
                  <div key={slot.id} className="rounded-xl border border-slate-200 p-3 text-xs">
                    <p className="font-bold text-slate-900">
                      #{slot.id} • {slot.listingTitle}
                    </p>
                    <p className="mt-0.5 text-slate-500">
                      {slot.meetupAddress} • {formatDateTime(slot.scheduledAt)}
                    </p>
                    <button
                      type="button"
                      onClick={() => void handleClaimSlot(slot.id)}
                      className="mt-2 rounded-lg bg-emerald-600 px-3 py-1.5 font-bold text-white hover:bg-emerald-500"
                    >
                      Claim Inspection Slot
                    </button>
                  </div>
                ))
              )}
            </div>
          </section>

          <section className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
            <h2 className="text-sm font-bold text-slate-900">My Assigned Deliveries ({myJobs.length})</h2>
            <div className="mt-3 space-y-2.5">
              {myJobs.length === 0 ? (
                <p className="text-xs text-slate-500">Claim an open slot above to begin.</p>
              ) : (
                myJobs.map((job) => {
                  const activeWindow =
                    job.status === 'MECHANIC_ASSIGNED' || job.status === 'INSPECTION_LIVE';
                  return (
                    <div
                      key={job.id}
                      className={`rounded-xl border p-3 text-xs ${
                        activeBookingId === job.id
                          ? 'border-teal-600 bg-teal-50/40'
                          : 'border-slate-200'
                      }`}
                    >
                      <div className="flex items-center justify-between">
                        <span className="font-bold text-slate-900">
                          #{job.id} • {job.listingTitle}
                        </span>
                        <span className="rounded bg-slate-100 px-2 py-0.5 text-[10px] font-bold text-slate-700">
                          {job.status}
                        </span>
                      </div>
                      <p className="mt-1 text-slate-500">{job.meetupAddress}</p>

                      <div className="mt-2.5 flex flex-wrap gap-2">
                        {job.status === 'MECHANIC_ASSIGNED' && (
                          <button
                            type="button"
                            onClick={() => void handleStartInspection(job.id)}
                            className="inline-flex items-center gap-1 rounded-lg bg-slate-900 px-2.5 py-1.5 font-semibold text-white"
                          >
                            <Play className="h-3 w-3" />
                            Start Inspection
                          </button>
                        )}
                        {activeWindow && (
                          <button
                            type="button"
                            onClick={() => void handleUnlockDossier(job.id)}
                            className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-2.5 py-1.5 font-semibold text-white"
                          >
                            <Lock className="h-3 w-3" />
                            Unlock Vault RC &amp; Open Checklist
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })
              )}
            </div>
          </section>
        </div>

        {/* Right: Mechanic-Only Vault Dossier + 24-Point Checklist */}
        <div className="space-y-6 lg:col-span-7">
          {activeBookingId ? (
            <>
              {/* Vaulted RC Dossier */}
              <section className="rounded-2xl border border-slate-800 bg-[#0B1120] p-5 text-white shadow-lg">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <ShieldCheck className="h-5 w-5 text-emerald-400" />
                    <h2 className="text-base font-bold">
                      Mechanic-Only Vaulted RC Dossier (Booking #{activeBookingId})
                    </h2>
                  </div>
                  <button
                    type="button"
                    onClick={() => void handleUnlockDossier(activeBookingId)}
                    className="rounded-lg bg-emerald-500 px-3 py-1.5 text-xs font-bold text-slate-950"
                  >
                    Decrypt via Vault Transit
                  </button>
                </div>

                {dossierError && (
                  <p className="mt-3 rounded-xl border border-amber-400/30 bg-amber-500/10 p-3 text-xs text-amber-200">
                    {dossierError}
                  </p>
                )}

                {dossier ? (
                  <div className="mt-4 space-y-3">
                    <div className="grid grid-cols-2 gap-3 text-xs sm:grid-cols-4">
                      <VaultField label="Reg Number" value={dossier.regNumber} />
                      <VaultField label="Chassis Stamp" value={dossier.chassisNumber} />
                      <VaultField label="Engine Number" value={dossier.engineNumber} />
                      <VaultField label="RC Owner" value={dossier.rcOwnerName} />
                    </div>
                    <p className="text-[11px] text-slate-400">
                      Source: {dossier.sourceType} • Access audit-logged in <code>verification_access_logs</code> • Challans: {dossier.challans.length}
                    </p>
                  </div>
                ) : (
                  <p className="mt-2 text-xs text-slate-400">
                    Click &ldquo;Decrypt via Vault Transit&rdquo; at the handover meetup to cross-check physical chassis and engine stamps.
                  </p>
                )}
              </section>

              {/* 24-Point Inspection Form */}
              <form
                onSubmit={handleSubmitInspection}
                className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 pb-3">
                  <h2 className="text-base font-bold text-slate-900">
                    Submit {items.length}-Point Inspection Report
                  </h2>
                  <span className="font-mono-tabular rounded-lg bg-amber-50 px-3 py-1 text-xs font-bold text-amber-800">
                    Total Deduction: {formatInr(totalDeduction)}
                  </span>
                </div>

                <div className="grid grid-cols-3 gap-3">
                  <label className="text-xs font-semibold text-slate-700">
                    Engine (0–100)
                    <input
                      type="number"
                      min={0}
                      max={100}
                      value={engineScore}
                      onChange={(e) => setEngineScore(Number(e.target.value))}
                      className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-1.5 text-sm font-bold"
                    />
                  </label>
                  <label className="text-xs font-semibold text-slate-700">
                    Frame (0–100)
                    <input
                      type="number"
                      min={0}
                      max={100}
                      value={frameScore}
                      onChange={(e) => setFrameScore(Number(e.target.value))}
                      className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-1.5 text-sm font-bold"
                    />
                  </label>
                  <label className="text-xs font-semibold text-slate-700">
                    Electricals (0–100)
                    <input
                      type="number"
                      min={0}
                      max={100}
                      value={electricalScore}
                      onChange={(e) => setElectricalScore(Number(e.target.value))}
                      className="mt-1 w-full rounded-xl border border-slate-200 px-3 py-1.5 text-sm font-bold"
                    />
                  </label>
                </div>

                <div className="flex flex-wrap gap-5 rounded-xl bg-slate-50 p-3 text-xs font-semibold text-slate-800">
                  <label className="flex items-center gap-2">
                    <input
                      type="checkbox"
                      checked={rcChassisMatched}
                      onChange={(e) => setRcChassisMatched(e.target.checked)}
                    />
                    Physical Chassis &amp; Engine Match Vaulted RC
                  </label>
                  <label className="flex items-center gap-2 text-rose-700">
                    <input
                      type="checkbox"
                      checked={odoTamperFlag}
                      onChange={(e) => setOdoTamperFlag(e.target.checked)}
                    />
                    <ShieldAlert className="h-3.5 w-3.5" />
                    Odometer Tamper Suspected (Forces RED)
                  </label>
                </div>

                <div className="max-h-96 space-y-2 overflow-y-auto pr-1">
                  {items.map((item, idx) => (
                    <div
                      key={item.itemName}
                      className="grid grid-cols-1 items-center gap-2 rounded-xl border border-slate-200 p-2.5 text-xs sm:grid-cols-12"
                    >
                      <div className="sm:col-span-5">
                        <p className="font-semibold text-slate-900">
                          {item.itemName}
                          {item.critical && (
                            <span className="ml-1.5 rounded bg-rose-50 px-1.5 py-0.5 text-[10px] font-bold text-rose-700">
                              CRITICAL
                            </span>
                          )}
                        </p>
                        <p className="text-[10px] text-slate-400">{item.category}</p>
                      </div>

                      <select
                        value={item.checkStatus}
                        onChange={(e) =>
                          setItems((prev) =>
                            prev.map((row, i) =>
                              i === idx
                                ? { ...row, checkStatus: e.target.value as CheckStatus }
                                : row
                            )
                          )
                        }
                        className="rounded-lg border border-slate-200 px-2 py-1 font-semibold sm:col-span-2"
                      >
                        <option value="PASS">PASS</option>
                        <option value="WARN">WARN</option>
                        <option value="FAIL">FAIL</option>
                      </select>

                      <input
                        type="number"
                        min={0}
                        placeholder="Repair ₹"
                        value={item.repairEstimate}
                        onChange={(e) =>
                          setItems((prev) =>
                            prev.map((row, i) =>
                              i === idx ? { ...row, repairEstimate: e.target.value } : row
                            )
                          )
                        }
                        className="font-mono-tabular rounded-lg border border-slate-200 px-2 py-1 sm:col-span-2"
                      />

                      <input
                        type="text"
                        placeholder="Notes"
                        value={item.notes}
                        onChange={(e) =>
                          setItems((prev) =>
                            prev.map((row, i) =>
                              i === idx ? { ...row, notes: e.target.value } : row
                            )
                          )
                        }
                        className="rounded-lg border border-slate-200 px-2 py-1 sm:col-span-3"
                      />
                    </div>
                  ))}
                </div>

                <textarea
                  rows={2}
                  value={mechanicNotes}
                  onChange={(e) => setMechanicNotes(e.target.value)}
                  placeholder="Overall summary for buyer & seller..."
                  className="w-full rounded-xl border border-slate-200 p-3 text-xs focus:border-teal-600 focus:outline-none"
                />

                <button
                  type="submit"
                  className="w-full rounded-xl bg-emerald-600 py-3 text-sm font-bold text-white hover:bg-emerald-500"
                >
                  Submit Inspection &amp; Compute Verdict
                </button>
              </form>
            </>
          ) : (
            <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-12 text-center">
              <Wrench className="mx-auto h-10 w-10 text-slate-400" />
              <p className="mt-2 text-base font-bold text-slate-800">
                Select or Claim a Delivery Booking
              </p>
              <p className="mt-1 text-sm text-slate-500">
                Click &ldquo;Unlock Vault RC &amp; Open Checklist&rdquo; on any active delivery on the left.
              </p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

function VaultField({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-slate-700 bg-slate-900 p-2.5">
      <p className="text-[10px] font-medium uppercase text-slate-400">{label}</p>
      <p className="font-mono-tabular mt-0.5 font-bold text-emerald-300">{value}</p>
    </div>
  );
}
