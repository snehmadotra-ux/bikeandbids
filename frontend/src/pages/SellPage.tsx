import { useCallback, useEffect, useState, type ChangeEvent, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { Gavel, PlusCircle, ShieldCheck, Trash2, Upload } from 'lucide-react';
import { apiRequest } from '../lib/api';
import { useAuth } from '../lib/auth';
import { formatInr } from '../lib/format';
import type {
  ListingDetail,
  ListingSummary,
  MediaUploadResult,
  SaleType,
  StartVerificationResponse,
} from '../types/api';

export function SellPage() {
  const { authenticated, profile, login } = useAuth();
  const [myListings, setMyListings] = useState<ListingSummary[]>([]);
  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  // Create form state
  const [saleType, setSaleType] = useState<SaleType>('AUCTION');
  const [brand, setBrand] = useState('Royal Enfield');
  const [model, setModel] = useState('');
  const [variant, setVariant] = useState('');
  const [modelYear, setModelYear] = useState(2023);
  const [displacementCc, setDisplacementCc] = useState(349);
  const [odometerKm, setOdometerKm] = useState(5000);
  const [ownerCount, setOwnerCount] = useState(1);
  const [city, setCity] = useState('Pune');
  const [registrationState, setRegistrationState] = useState('MH');
  const [hasHypothecation, setHasHypothecation] = useState(false);
  const [askingPrice, setAskingPrice] = useState(185000);
  const [declaredFlaws, setDeclaredFlaws] = useState('');
  const [modsSummary, setModsSummary] = useState('');
  const [publishImmediately, setPublishImmediately] = useState(true);

  // Auction schedule modal/inline
  const [auctionListingId, setAuctionListingId] = useState<number | null>(null);
  const [startingPrice, setStartingPrice] = useState('160000');
  const [reservePrice, setReservePrice] = useState('180000');
  const [minIncrement, setMinIncrement] = useState('2500');
  const [durationHours, setDurationHours] = useState('48');

  const loadMine = useCallback(async () => {
    if (!authenticated || (profile?.role !== 'SELLER' && profile?.role !== 'ADMIN')) return;
    setLoading(true);
    try {
      const list = await apiRequest<ListingSummary[]>('/api/v1/listings/mine');
      setMyListings(list);
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    } finally {
      setLoading(false);
    }
  }, [authenticated, profile?.role]);

  useEffect(() => {
    void loadMine();
  }, [loadMine]);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    setFeedback(null);
    try {
      const created = await apiRequest<ListingDetail>('/api/v1/listings', {
        method: 'POST',
        body: JSON.stringify({
          saleType,
          brand,
          model,
          variant: variant || null,
          modelYear: Number(modelYear),
          displacementCc: Number(displacementCc),
          odometerKm: Number(odometerKm),
          ownerCount: Number(ownerCount),
          city,
          registrationState,
          hasHypothecation,
          declaredFlaws: declaredFlaws || null,
          modsSummary: modsSummary || null,
          askingPrice: Number(askingPrice),
          publishImmediately: saleType === 'FIXED_PRICE' && publishImmediately,
        }),
      });
      setModel('');
      setVariant('');
      setFeedback({ type: 'ok', text: `Listing #${created.id} created (${created.status}).` });
      if (saleType === 'AUCTION') {
        setAuctionListingId(created.id);
        setStartingPrice(String(Math.round(Number(askingPrice) * 0.85)));
        setReservePrice(String(askingPrice));
      }
      await loadMine();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  const handlePhotoUpload = async (listingId: number, e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const form = new FormData();
    form.append('file', file);
    form.append('folder', 'listings');
    try {
      const uploaded = await apiRequest<MediaUploadResult>('/api/v1/media/upload', {
        method: 'POST',
        body: form,
      });
      await apiRequest(`/api/v1/listings/${listingId}/media`, {
        method: 'POST',
        body: JSON.stringify({ mediaType: 'PHOTO', url: uploaded.url, sortOrder: 0 }),
      });
      setFeedback({ type: 'ok', text: `Photo attached to listing #${listingId}.` });
      await loadMine();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  const handleCreateAuction = async (e: FormEvent) => {
    e.preventDefault();
    if (!auctionListingId) return;
    const endsAt = new Date(Date.now() + Number(durationHours) * 3600 * 1000).toISOString();
    try {
      await apiRequest(`/api/v1/listings/${auctionListingId}/auction`, {
        method: 'POST',
        body: JSON.stringify({
          startingPrice: Number(startingPrice),
          reservePrice: reservePrice ? Number(reservePrice) : null,
          minIncrement: Number(minIncrement),
          endsAt,
        }),
      });
      setAuctionListingId(null);
      setFeedback({ type: 'ok', text: 'Auction launched LIVE!' });
      await loadMine();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  const handleDigiLockerVerify = async (listingId: number) => {
    try {
      const started = await apiRequest<StartVerificationResponse>(
        `/api/v1/listings/${listingId}/verification/digilocker/start`,
        {
          method: 'POST',
          body: JSON.stringify({
            consentGranted: true,
            consentPurpose: 'Seller consent for DigiLocker RC & eChallan check for delivery mechanic',
          }),
        }
      );
      await apiRequest(`/api/v1/auth/digilocker/callback?code=mock-digilocker-code&state=${started.oauthState}`);
      setFeedback({
        type: 'ok',
        text: `Listing #${listingId} RC & eChallans encrypted via Vault Transit! Public badges updated.`,
      });
      await loadMine();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  const handleRevokeVerification = async (listingId: number) => {
    try {
      await apiRequest(`/api/v1/listings/${listingId}/verification`, { method: 'DELETE' });
      setFeedback({ type: 'ok', text: `Verification consent revoked & PII purged for listing #${listingId}.` });
      await loadMine();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    }
  };

  if (!authenticated) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <h1 className="text-2xl font-extrabold text-slate-900">Seller Garage</h1>
        <p className="mt-2 text-sm text-slate-600">
          Sign in with a <strong>SELLER</strong> account (<code>seller@bikeandbids.in</code>) via Keycloak to list bikes and verify DigiLocker RC.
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

  if (profile && profile.role !== 'SELLER' && profile.role !== 'ADMIN') {
    return (
      <div className="mx-auto max-w-2xl px-4 py-16 text-center">
        <p className="text-base font-bold text-slate-900">
          Signed in as <span className="text-teal-700">{profile.role}</span>.
        </p>
        <p className="mt-1 text-sm text-slate-600">
          Switch to <code>seller@bikeandbids.in</code> to create listings and manage DigiLocker RC consent.
        </p>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
      <h1 className="text-2xl font-extrabold text-slate-900">Seller Console</h1>
      <p className="mt-1 text-sm text-slate-600">
        List a two-wheeler for soft-close auction or fixed-price offers, upload media, and grant DigiLocker RC verification.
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

      <div className="mt-6 grid gap-8 lg:grid-cols-12">
        {/* Create Listing Form */}
        <form
          onSubmit={handleCreate}
          className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm lg:col-span-5"
        >
          <div className="flex items-center gap-2 border-b border-slate-100 pb-3">
            <PlusCircle className="h-5 w-5 text-teal-700" />
            <h2 className="text-base font-bold text-slate-900">New Two-Wheeler Listing</h2>
          </div>

          <div className="grid grid-cols-2 gap-2">
            {(['AUCTION', 'FIXED_PRICE'] as const).map((mode) => (
              <button
                key={mode}
                type="button"
                onClick={() => setSaleType(mode)}
                className={`rounded-xl border px-3 py-2 text-xs font-bold ${
                  saleType === mode
                    ? 'border-slate-900 bg-slate-900 text-white'
                    : 'border-slate-200 bg-slate-50 text-slate-700'
                }`}
              >
                {mode === 'AUCTION' ? 'Timed Auction' : 'Fixed Price / Offer'}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-2 gap-3">
            <Field label="Brand">
              <input value={brand} onChange={(e) => setBrand(e.target.value)} required className={inputCls} />
            </Field>
            <Field label="Model">
              <input value={model} onChange={(e) => setModel(e.target.value)} required placeholder="Interceptor 650" className={inputCls} />
            </Field>
            <Field label="Variant">
              <input value={variant} onChange={(e) => setVariant(e.target.value)} placeholder="Baker Express" className={inputCls} />
            </Field>
            <Field label="Model Year">
              <input type="number" value={modelYear} onChange={(e) => setModelYear(Number(e.target.value))} required className={inputCls} />
            </Field>
            <Field label="Engine (cc)">
              <input type="number" value={displacementCc} onChange={(e) => setDisplacementCc(Number(e.target.value))} required className={inputCls} />
            </Field>
            <Field label="Odometer (km)">
              <input type="number" value={odometerKm} onChange={(e) => setOdometerKm(Number(e.target.value))} required className={inputCls} />
            </Field>
            <Field label="City">
              <input value={city} onChange={(e) => setCity(e.target.value)} required className={inputCls} />
            </Field>
            <Field label="Reg State">
              <input value={registrationState} onChange={(e) => setRegistrationState(e.target.value)} required maxLength={4} className={inputCls} />
            </Field>
            <Field label="Owners">
              <input type="number" min={1} max={10} value={ownerCount} onChange={(e) => setOwnerCount(Number(e.target.value))} required className={inputCls} />
            </Field>
            <Field label="Asking / Ref Price (₹)">
              <input type="number" min={1000} value={askingPrice} onChange={(e) => setAskingPrice(Number(e.target.value))} required className={inputCls} />
            </Field>
          </div>

          <Field label="Declared Flaws">
            <input value={declaredFlaws} onChange={(e) => setDeclaredFlaws(e.target.value)} placeholder="Light scratch on tank, rear tyre 50%" className={inputCls} />
          </Field>
          <Field label="Modifications">
            <input value={modsSummary} onChange={(e) => setModsSummary(e.target.value)} placeholder="Sump guard, bar-end mirrors" className={inputCls} />
          </Field>

          <div className="flex flex-wrap gap-4 text-xs text-slate-700">
            <label className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={hasHypothecation}
                onChange={(e) => setHasHypothecation(e.target.checked)}
              />
              Active Loan / Hypothecation
            </label>
            {saleType === 'FIXED_PRICE' && (
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={publishImmediately}
                  onChange={(e) => setPublishImmediately(e.target.checked)}
                />
                Publish Live Immediately
              </label>
            )}
          </div>

          <button
            type="submit"
            className="w-full rounded-xl bg-teal-700 py-2.5 text-sm font-bold text-white hover:bg-teal-600"
          >
            Create Listing
          </button>
        </form>

        {/* My Listings Inventory */}
        <div className="space-y-4 lg:col-span-7">
          {auctionListingId && (
            <form
              onSubmit={handleCreateAuction}
              className="rounded-2xl border border-orange-300 bg-orange-50 p-4 shadow-sm"
            >
              <div className="flex items-center justify-between">
                <span className="flex items-center gap-2 text-sm font-bold text-orange-950">
                  <Gavel className="h-4 w-4 text-orange-600" />
                  Launch Live Auction for Listing #{auctionListingId}
                </span>
                <button
                  type="button"
                  onClick={() => setAuctionListingId(null)}
                  className="text-xs font-semibold text-orange-800"
                >
                  Cancel
                </button>
              </div>
              <div className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-4">
                <Field label="Starting ₹">
                  <input type="number" value={startingPrice} onChange={(e) => setStartingPrice(e.target.value)} required className={inputCls} />
                </Field>
                <Field label="Reserve ₹">
                  <input type="number" value={reservePrice} onChange={(e) => setReservePrice(e.target.value)} className={inputCls} />
                </Field>
                <Field label="Increment ₹">
                  <input type="number" value={minIncrement} onChange={(e) => setMinIncrement(e.target.value)} required className={inputCls} />
                </Field>
                <Field label="Duration (hrs)">
                  <input type="number" min={1} max={336} value={durationHours} onChange={(e) => setDurationHours(e.target.value)} required className={inputCls} />
                </Field>
              </div>
              <button
                type="submit"
                className="mt-3 rounded-xl bg-orange-600 px-4 py-2 text-xs font-bold text-white hover:bg-orange-500"
              >
                Go Live Now
              </button>
            </form>
          )}

          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="text-base font-bold text-slate-900">Your Listings ({myListings.length})</h2>
            {loading ? (
              <p className="mt-3 text-sm text-slate-500">Loading...</p>
            ) : myListings.length === 0 ? (
              <p className="mt-3 text-sm text-slate-500">You have not created any listings yet.</p>
            ) : (
              <div className="mt-4 space-y-3">
                {myListings.map((item) => (
                  <div key={item.id} className="rounded-xl border border-slate-200 p-4">
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div>
                        <Link
                          to={`/listings/${item.id}`}
                          className="text-sm font-bold text-slate-900 hover:text-teal-700"
                        >
                          #{item.id} • {item.modelYear} {item.brand} {item.model}
                        </Link>
                        <p className="text-xs text-slate-500">
                          {item.saleType} • {item.status} • {formatInr(item.askingPrice)} • {item.city}
                        </p>
                      </div>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          item.verificationBadges.rcVerified
                            ? 'bg-emerald-50 text-emerald-700'
                            : 'bg-slate-100 text-slate-600'
                        }`}
                      >
                        {item.verificationBadges.rcVerified ? 'Vault RC Verified' : 'RC Unverified'}
                      </span>
                    </div>

                    <div className="mt-3 flex flex-wrap items-center gap-2">
                      <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100">
                        <Upload className="h-3.5 w-3.5" />
                        Upload Photo
                        <input
                          type="file"
                          accept="image/*"
                          className="hidden"
                          onChange={(e) => void handlePhotoUpload(item.id, e)}
                        />
                      </label>

                      {item.saleType === 'AUCTION' && !item.auction && (
                        <button
                          type="button"
                          onClick={() => setAuctionListingId(item.id)}
                          className="inline-flex items-center gap-1.5 rounded-lg bg-orange-600 px-3 py-1.5 text-xs font-semibold text-white"
                        >
                          <Gavel className="h-3.5 w-3.5" />
                          Launch Auction
                        </button>
                      )}

                      {!item.verificationBadges.rcVerified ? (
                        <button
                          type="button"
                          onClick={() => void handleDigiLockerVerify(item.id)}
                          className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-500"
                        >
                          <ShieldCheck className="h-3.5 w-3.5" />
                          Verify RC via DigiLocker
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={() => void handleRevokeVerification(item.id)}
                          className="inline-flex items-center gap-1.5 rounded-lg border border-rose-200 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          Revoke &amp; Purge PII
                        </button>
                      )}

                      <Link
                        to={`/listings/${item.id}`}
                        className="ml-auto text-xs font-semibold text-teal-700 hover:underline"
                      >
                        Open Listing →
                      </Link>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

const inputCls =
  'mt-1 w-full rounded-xl border border-slate-200 px-3 py-2 text-xs focus:border-teal-600 focus:outline-none';

function Field({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <label className="block text-xs font-semibold text-slate-700">
      {label}
      {children}
    </label>
  );
}
