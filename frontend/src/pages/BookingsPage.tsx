import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarCheck, CreditCard, CheckCircle2, XCircle, Wrench } from 'lucide-react';
import { apiRequest } from '../lib/api';
import { useAuth } from '../lib/auth';
import { formatDateTime, formatInr } from '../lib/format';
import type { BookingItem, InspectionReport } from '../types/api';
import { InspectionReportView } from '../components/InspectionReportView';

const STEPS = [
  'PRICE_AGREED',
  'BOOKING_FEE_PAID',
  'MECHANIC_ASSIGNED',
  'INSPECTION_LIVE',
  'VERDICT',
  'FINAL',
];

function stepIndex(status: BookingItem['status']): number {
  switch (status) {
    case 'PRICE_AGREED':
      return 0;
    case 'BOOKING_FEE_PAID':
      return 1;
    case 'MECHANIC_ASSIGNED':
      return 2;
    case 'INSPECTION_LIVE':
      return 3;
    case 'VERDICT_GREEN':
    case 'VERDICT_YELLOW':
    case 'VERDICT_RED':
      return 4;
    default:
      return 5;
  }
}

export function BookingsPage() {
  const { authenticated, profile, login } = useAuth();
  const [bookings, setBookings] = useState<BookingItem[]>([]);
  const [reports, setReports] = useState<Record<number, InspectionReport>>({});
  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const loadBookings = useCallback(async () => {
    if (!authenticated) return;
    setLoading(true);
    try {
      const list = await apiRequest<BookingItem[]>('/api/v1/bookings/mine');
      setBookings(list);

      const reportEntries: Record<number, InspectionReport> = {};
      await Promise.all(
        list
          .filter((b) => stepIndex(b.status) >= 4)
          .map(async (b) => {
            try {
              reportEntries[b.id] = await apiRequest<InspectionReport>(
                `/api/v1/bookings/${b.id}/inspection`
              );
            } catch {
              // No report yet
            }
          })
      );
      setReports(reportEntries);
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    } finally {
      setLoading(false);
    }
  }, [authenticated]);

  useEffect(() => {
    void loadBookings();
  }, [loadBookings]);

  const handlePayFee = async (bookingId: number) => {
    setFeedback(null);
    try {
      await apiRequest(`/api/v1/bookings/${bookingId}/pay-fee`, { method: 'POST' });
      setFeedback({ type: 'ok', text: `Booking fee paid for #${bookingId}. Open for mechanic assignment.` });
      await loadBookings();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  const handleComplete = async (bookingId: number, accepted: boolean) => {
    setFeedback(null);
    try {
      const updated = await apiRequest<BookingItem>(`/api/v1/bookings/${bookingId}/complete`, {
        method: 'POST',
        body: JSON.stringify({ accepted }),
      });
      setFeedback({
        type: 'ok',
        text: `Booking #${bookingId} finalized as ${updated.status}.`,
      });
      await loadBookings();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  if (!authenticated) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <h1 className="text-2xl font-extrabold text-slate-900">Delivery &amp; Inspection Bookings</h1>
        <p className="mt-2 text-sm text-slate-600">
          Sign in to pay inspection booking fees, track mechanic dispatch, and review inspection verdicts.
        </p>
        <button
          type="button"
          onClick={login}
          className="mt-5 rounded-xl bg-emerald-500 px-5 py-2.5 text-sm font-bold text-slate-950"
        >
          Sign In with Keycloak
        </button>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-6 sm:px-6">
      <h1 className="text-2xl font-extrabold text-slate-900">My Delivery Bookings</h1>
      <p className="mt-1 text-sm text-slate-600">
        Track handover slots, ₹499 inspection booking fee, mechanic assignment, and final adjusted direct payment.
      </p>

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

      {loading ? (
        <div className="mt-6 space-y-4">
          <div className="h-44 animate-pulse rounded-2xl bg-slate-200" />
        </div>
      ) : bookings.length === 0 ? (
        <div className="mt-6 rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center">
          <CalendarCheck className="mx-auto h-10 w-10 text-slate-400" />
          <p className="mt-2 text-base font-bold text-slate-800">No delivery bookings yet</p>
          <p className="mt-1 text-sm text-slate-500">
            Win an auction or get a fixed-price offer accepted to schedule mechanic delivery.
          </p>
          <Link
            to="/"
            className="mt-4 inline-block rounded-xl bg-slate-900 px-4 py-2 text-xs font-semibold text-white"
          >
            Browse Bikes
          </Link>
        </div>
      ) : (
        <div className="mt-6 space-y-6">
          {bookings.map((b) => {
            const currentStep = stepIndex(b.status);
            const isBuyer = profile?.id === b.buyerId;
            const report = reports[b.id];

            return (
              <div key={b.id} className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="rounded-full bg-slate-900 px-2.5 py-0.5 text-xs font-bold text-white">
                        Booking #{b.id}
                      </span>
                      <span className="rounded-full bg-teal-50 px-2.5 py-0.5 text-xs font-bold text-teal-800">
                        {b.status}
                      </span>
                    </div>
                    <Link
                      to={`/listings/${b.listingId}`}
                      className="mt-1.5 block text-lg font-bold text-slate-900 hover:text-teal-700"
                    >
                      {b.listingTitle}
                    </Link>
                    <p className="text-xs text-slate-500">
                      Meetup: {b.meetupAddress} • {formatDateTime(b.scheduledAt)}
                    </p>
                    <p className="mt-0.5 text-xs text-slate-500">
                      Buyer: <strong>{b.buyerName}</strong> • Seller: <strong>{b.sellerName}</strong>
                      {b.mechanicName && (
                        <>
                          {' '}
                          • Mechanic: <strong className="text-emerald-700">{b.mechanicName}</strong>
                        </>
                      )}
                    </p>
                  </div>

                  <div className="text-right">
                    <p className="text-xs text-slate-500">Agreed Price</p>
                    <p className="font-mono-tabular text-xl font-extrabold text-slate-900">
                      {formatInr(b.agreedPrice)}
                    </p>
                    {b.adjustedPayableAmount !== b.agreedPrice && (
                      <p className="font-mono-tabular text-xs font-bold text-emerald-700">
                        Adjusted Direct Pay: {formatInr(b.adjustedPayableAmount)}
                      </p>
                    )}
                  </div>
                </div>

                {/* Progress Stepper */}
                <div className="grid grid-cols-3 gap-2 sm:grid-cols-6">
                  {STEPS.map((label, idx) => (
                    <div
                      key={label}
                      className={`rounded-lg px-2 py-1.5 text-center text-[10px] font-bold ${
                        idx <= currentStep
                          ? 'bg-emerald-600 text-white'
                          : 'bg-slate-100 text-slate-400'
                      }`}
                    >
                      {label.replace('_', ' ')}
                    </div>
                  ))}
                </div>

                {/* Actions */}
                <div className="flex flex-wrap items-center gap-3">
                  {isBuyer && b.status === 'PRICE_AGREED' && (
                    <button
                      type="button"
                      onClick={() => void handlePayFee(b.id)}
                      className="inline-flex items-center gap-2 rounded-xl bg-teal-700 px-4 py-2 text-xs font-bold text-white hover:bg-teal-600"
                    >
                      <CreditCard className="h-4 w-4" />
                      Pay Inspection Booking Fee ({formatInr(b.bookingFee)})
                    </button>
                  )}

                  {b.status === 'BOOKING_FEE_PAID' && (
                    <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-amber-700">
                      <Wrench className="h-4 w-4" />
                      Waiting for a certified mechanic in your city to claim this slot...
                    </span>
                  )}

                  {isBuyer && (b.status === 'VERDICT_GREEN' || b.status === 'VERDICT_YELLOW') && (
                    <>
                      <button
                        type="button"
                        onClick={() => void handleComplete(b.id, true)}
                        className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2 text-xs font-bold text-white hover:bg-emerald-500"
                      >
                        <CheckCircle2 className="h-4 w-4" />
                        Confirm Direct Payment &amp; Complete ({formatInr(b.adjustedPayableAmount)})
                      </button>
                      {b.status === 'VERDICT_YELLOW' && (
                        <button
                          type="button"
                          onClick={() => void handleComplete(b.id, false)}
                          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-300 px-4 py-2 text-xs font-bold text-slate-700 hover:bg-slate-100"
                        >
                          <XCircle className="h-4 w-4" />
                          Decline &amp; Walk Away
                        </button>
                      )}
                    </>
                  )}

                  {isBuyer && b.status === 'VERDICT_RED' && (
                    <button
                      type="button"
                      onClick={() => void handleComplete(b.id, false)}
                      className="inline-flex items-center gap-1.5 rounded-xl bg-rose-600 px-4 py-2 text-xs font-bold text-white hover:bg-rose-500"
                    >
                      <XCircle className="h-4 w-4" />
                      Walk Away Safely &amp; Refund {formatInr(b.bookingFee)} Fee
                    </button>
                  )}
                </div>

                {report && <InspectionReportView report={report} />}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
