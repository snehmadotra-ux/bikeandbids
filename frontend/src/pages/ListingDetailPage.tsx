import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  CalendarCheck,
  CheckCircle2,
  Gavel,
  MapPin,
  MessageSquare,
  Radio,
  ShieldCheck,
  Sparkles,
  Tag,
} from 'lucide-react';
import { apiRequest } from '../lib/api';
import { useAuth } from '../lib/auth';
import { formatDateTime, formatInr, formatKm } from '../lib/format';
import { subscribeToAuctionBids } from '../lib/ws';
import type {
  AuctionDetail,
  BidItem,
  BidPlacedEvent,
  BookingItem,
  CommentItem,
  ListingDetail,
  OfferItem,
} from '../types/api';
import { BikePlaceholder } from '../components/BikePlaceholder';
import { CountdownBadge } from '../components/CountdownBadge';
import { TrustScorecard } from '../components/TrustScorecard';

export function ListingDetailPage() {
  const { id } = useParams<{ id: string }>();
  const listingId = Number(id);
  const navigate = useNavigate();
  const { authenticated, profile, login } = useAuth();

  const [listing, setListing] = useState<ListingDetail | null>(null);
  const [auction, setAuction] = useState<AuctionDetail | null>(null);
  const [bids, setBids] = useState<BidItem[]>([]);
  const [offers, setOffers] = useState<OfferItem[]>([]);
  const [selectedImage, setSelectedImage] = useState(0);
  const [serverOffsetMs, setServerOffsetMs] = useState(0);
  const [wsConnected, setWsConnected] = useState(false);
  const [softCloseToast, setSoftCloseToast] = useState(false);

  const [bidAmount, setBidAmount] = useState('');
  const [offerAmount, setOfferAmount] = useState('');
  const [offerNote, setOfferNote] = useState('');
  const [commentBody, setCommentBody] = useState('');
  const [counterOfferId, setCounterOfferId] = useState<number | null>(null);
  const [counterAmount, setCounterAmount] = useState('');

  const [showBookingForm, setShowBookingForm] = useState(false);
  const [meetupAddress, setMeetupAddress] = useState('');
  const [scheduledAt, setScheduledAt] = useState(() => {
    const dt = new Date(Date.now() + 24 * 3600 * 1000);
    return dt.toISOString().slice(0, 16);
  });

  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const detail = await apiRequest<ListingDetail>(`/api/v1/listings/${listingId}`);
      setListing(detail);
      setServerOffsetMs(new Date(detail.serverTimeUtc).getTime() - Date.now());
      if (!meetupAddress) {
        setMeetupAddress(`Bike & Bids Inspection Hub, ${detail.city}`);
      }

      if (detail.saleType === 'AUCTION' && detail.auction) {
        const [auc, bidHistory] = await Promise.all([
          apiRequest<AuctionDetail>(`/api/v1/auctions/${detail.auction.auctionId}`),
          apiRequest<BidItem[]>(`/api/v1/auctions/${detail.auction.auctionId}/bids`),
        ]);
        setAuction(auc);
        setBids(bidHistory);
        setBidAmount(String(auc.nextMinimumBid));
      } else {
        setAuction(null);
        setBids([]);
      }
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    } finally {
      setLoading(false);
    }
  }, [listingId, meetupAddress]);

  const loadOffers = useCallback(async () => {
    if (!authenticated || !listing || listing.saleType !== 'FIXED_PRICE') {
      setOffers([]);
      return;
    }
    try {
      const list = await apiRequest<OfferItem[]>(`/api/v1/listings/${listingId}/offers`);
      setOffers(list);
    } catch {
      setOffers([]);
    }
  }, [authenticated, listing, listingId]);

  useEffect(() => {
    void loadData();
  }, [loadData]);

  useEffect(() => {
    void loadOffers();
  }, [loadOffers]);

  // Live STOMP WebSocket subscription for auction bids & soft-close extensions
  useEffect(() => {
    if (!auction?.id) return;
    const unsubscribe = subscribeToAuctionBids(
      auction.id,
      (event: BidPlacedEvent) => {
        setServerOffsetMs(new Date(event.serverTimeUtc).getTime() - Date.now());
        setAuction((prev) =>
          prev
            ? {
                ...prev,
                currentHighBid: event.amount,
                highBidderName: event.bidderName,
                nextMinimumBid: event.nextMinimumBid,
                reserveMet: event.reserveMet,
                endsAt: event.endsAt,
                extensionCount: event.extensionCount,
                bidCount: prev.bidCount + 1,
              }
            : prev
        );
        setBids((prev) => {
          const updatedOld = prev.map((b) => ({ ...b, winning: false }));
          const newEntry: BidItem = {
            id: event.bidId,
            auctionId: event.auctionId,
            bidderId: event.bidderId,
            bidderName: event.bidderName,
            amount: event.amount,
            placedAt: event.placedAt,
            winning: true,
            serverTimeUtc: event.serverTimeUtc,
          };
          return [newEntry, ...updatedOld];
        });
        setBidAmount(String(event.nextMinimumBid));
        if (event.softCloseExtended) {
          setSoftCloseToast(true);
          window.setTimeout(() => setSoftCloseToast(false), 6000);
        }
      },
      setWsConnected
    );
    return unsubscribe;
  }, [auction?.id]);

  const handlePlaceBid = async (amountOverride?: number) => {
    if (!auction) return;
    if (!authenticated) {
      login();
      return;
    }
    const numeric = amountOverride ?? Number(bidAmount);
    setSubmitting(true);
    setFeedback(null);
    try {
      await apiRequest(`/api/v1/auctions/${auction.id}/bids`, {
        method: 'POST',
        body: JSON.stringify({ amount: numeric }),
      });
      setFeedback({ type: 'ok', text: `Bid of ${formatInr(numeric)} placed!` });
      if (!wsConnected) {
        await loadData();
      }
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    } finally {
      setSubmitting(false);
    }
  };

  const handleSubmitOffer = async (e: FormEvent) => {
    e.preventDefault();
    if (!authenticated) {
      login();
      return;
    }
    setSubmitting(true);
    setFeedback(null);
    try {
      await apiRequest(`/api/v1/listings/${listingId}/offers`, {
        method: 'POST',
        body: JSON.stringify({
          offerAmount: Number(offerAmount),
          message: offerNote || undefined,
        }),
      });
      setOfferAmount('');
      setOfferNote('');
      setFeedback({ type: 'ok', text: 'Offer submitted to seller.' });
      await loadOffers();
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    } finally {
      setSubmitting(false);
    }
  };

  const handleRespondOffer = async (
    offerId: number,
    action: 'ACCEPT' | 'REJECT' | 'COUNTER',
    amount?: number
  ) => {
    setSubmitting(true);
    setFeedback(null);
    try {
      await apiRequest(`/api/v1/offers/${offerId}/respond`, {
        method: 'POST',
        body: JSON.stringify({
          action,
          counterAmount: action === 'COUNTER' ? amount : undefined,
        }),
      });
      setCounterOfferId(null);
      setCounterAmount('');
      setFeedback({ type: 'ok', text: `Offer ${action.toLowerCase()}ed.` });
      await Promise.all([loadData(), loadOffers()]);
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    } finally {
      setSubmitting(false);
    }
  };

  const handleBookDelivery = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setFeedback(null);
    try {
      await apiRequest<BookingItem>('/api/v1/bookings', {
        method: 'POST',
        body: JSON.stringify({
          listingId,
          meetupAddress,
          scheduledAt: new Date(scheduledAt).toISOString(),
        }),
      });
      navigate('/bookings');
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    } finally {
      setSubmitting(false);
    }
  };

  const handlePostComment = async (e: FormEvent) => {
    e.preventDefault();
    if (!authenticated) {
      login();
      return;
    }
    if (!commentBody.trim()) return;
    setSubmitting(true);
    try {
      const posted = await apiRequest<CommentItem>(`/api/v1/listings/${listingId}/comments`, {
        method: 'POST',
        body: JSON.stringify({ body: commentBody.trim() }),
      });
      setListing((prev) => (prev ? { ...prev, comments: [...prev.comments, posted] } : prev));
      setCommentBody('');
    } catch (err) {
      setFeedback({ type: 'err', text: (err as Error).message });
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6">
        <div className="h-96 animate-pulse rounded-3xl bg-slate-200" />
      </div>
    );
  }

  if (!listing) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12 text-center">
        <p className="text-lg font-bold text-slate-800">Listing not found</p>
        <Link to="/" className="mt-4 inline-block text-sm font-semibold text-teal-700">
          ← Back to Marketplace
        </Link>
      </div>
    );
  }

  const isSeller = profile?.id === listing.seller.id;
  const acceptedOfferForUser = offers.find(
    (o) => o.status === 'ACCEPTED' && o.buyerId === profile?.id
  );
  const canBookDelivery =
    listing.status === 'SOLD' &&
    !isSeller &&
    ((listing.saleType === 'FIXED_PRICE' && Boolean(acceptedOfferForUser)) ||
      (listing.saleType === 'AUCTION' &&
        auction?.status === 'ENDED_SOLD' &&
        auction.highBidderId != null &&
        auction.highBidderId === profile?.id));

  return (
    <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
      <Link
        to="/"
        className="mb-4 inline-flex items-center gap-1.5 text-xs font-semibold text-slate-600 hover:text-slate-900"
      >
        <ArrowLeft className="h-3.5 w-3.5" />
        Back to Marketplace
      </Link>

      {/* Header */}
      <div className="mb-6 flex flex-wrap items-start justify-between gap-4">
        <div>
          <div className="flex flex-wrap items-center gap-2">
            <span
              className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-xs font-bold uppercase tracking-wide text-white ${
                listing.saleType === 'AUCTION' ? 'bg-orange-600' : 'bg-teal-700'
              }`}
            >
              {listing.saleType === 'AUCTION' ? <Gavel className="h-3 w-3" /> : <Tag className="h-3 w-3" />}
              {listing.saleType === 'AUCTION' ? 'Timed Auction' : 'Fixed Price / Offer'}
            </span>
            <span className="rounded-full bg-slate-200 px-2.5 py-1 text-xs font-bold text-slate-700">
              {listing.status}
            </span>
          </div>
          <h1 className="mt-2 text-2xl font-extrabold tracking-tight text-slate-900 sm:text-3xl">
            {listing.modelYear} {listing.brand} {listing.model}
            {listing.variant ? <span className="font-medium text-slate-500"> • {listing.variant}</span> : null}
          </h1>
          <p className="mt-1 flex flex-wrap items-center gap-x-3 text-sm text-slate-600">
            <span className="inline-flex items-center gap-1">
              <MapPin className="h-4 w-4 text-slate-400" />
              {listing.city} ({listing.registrationState})
            </span>
            <span>•</span>
            <span>{formatKm(listing.odometerKm)}</span>
            <span>•</span>
            <span>{listing.displacementCc} cc</span>
            <span>•</span>
            <span>Seller: {listing.seller.fullName}</span>
          </p>
        </div>
      </div>

      {feedback && (
        <div
          className={`mb-5 rounded-xl border px-4 py-3 text-sm font-medium ${
            feedback.type === 'ok'
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-rose-200 bg-rose-50 text-rose-800'
          }`}
        >
          {feedback.text}
        </div>
      )}

      <div className="grid gap-8 lg:grid-cols-12">
        {/* Left 7 cols */}
        <div className="space-y-6 lg:col-span-7 xl:col-span-8">
          {/* Gallery */}
          <div className="overflow-hidden rounded-3xl border border-slate-200 bg-white shadow-sm">
            <div className="aspect-[16/10] w-full bg-slate-100">
              {listing.media.length > 0 ? (
                <img
                  src={listing.media[selectedImage]?.url}
                  alt={`${listing.brand} ${listing.model}`}
                  className="h-full w-full object-cover"
                />
              ) : (
                <BikePlaceholder brand={listing.brand} model={listing.model} />
              )}
            </div>
            {listing.media.length > 1 && (
              <div className="flex gap-2 overflow-x-auto border-t border-slate-100 p-3">
                {listing.media.map((m, idx) => (
                  <button
                    key={m.id}
                    type="button"
                    onClick={() => setSelectedImage(idx)}
                    className={`h-16 w-24 shrink-0 overflow-hidden rounded-xl border-2 transition ${
                      selectedImage === idx ? 'border-teal-600' : 'border-transparent opacity-70 hover:opacity-100'
                    }`}
                  >
                    <img src={m.url} alt="" className="h-full w-full object-cover" />
                  </button>
                ))}
              </div>
            )}
          </div>

          {/* Spinny-style Non-PII Verification Badges */}
          <TrustScorecard badges={listing.verificationBadges} />

          {/* Vehicle Specs & Disclosures */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <h2 className="text-base font-bold text-slate-900">Specifications &amp; Seller Disclosures</h2>
            <dl className="mt-4 grid grid-cols-2 gap-4 text-sm sm:grid-cols-3">
              <Spec label="Model Year" value={String(listing.modelYear)} />
              <Spec label="Displacement" value={`${listing.displacementCc} cc`} />
              <Spec label="Odometer" value={formatKm(listing.odometerKm)} />
              <Spec label="Ownership" value={`${listing.ownerCount} Owner(s)`} />
              <Spec label="Reg State" value={listing.registrationState} />
              <Spec label="Hypothecation" value={listing.hasHypothecation ? 'Active Loan' : 'Clear / Paid Off'} />
            </dl>

            <div className="mt-5 grid gap-4 border-t border-slate-100 pt-4 sm:grid-cols-2">
              <div>
                <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500">
                  Declared Flaws
                </h3>
                <p className="mt-1 text-sm text-slate-700">
                  {listing.declaredFlaws || 'No major flaws declared by seller.'}
                </p>
              </div>
              <div>
                <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500">
                  Modifications &amp; Accessories
                </h3>
                <p className="mt-1 text-sm text-slate-700">
                  {listing.modsSummary || 'Stock factory configuration.'}
                </p>
              </div>
            </div>
          </section>

          {/* Cars & Bids-style Community Q&A */}
          <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex items-center gap-2">
              <MessageSquare className="h-5 w-5 text-teal-700" />
              <h2 className="text-base font-bold text-slate-900">
                Community Q&amp;A ({listing.comments.length})
              </h2>
            </div>

            <form onSubmit={handlePostComment} className="mt-4 flex gap-2">
              <input
                type="text"
                value={commentBody}
                onChange={(e) => setCommentBody(e.target.value)}
                placeholder={
                  authenticated
                    ? 'Ask about service history, cold start, or tyres...'
                    : 'Sign in to ask the seller a question'
                }
                className="flex-1 rounded-xl border border-slate-200 px-3.5 py-2 text-sm focus:border-teal-600 focus:outline-none"
              />
              <button
                type="submit"
                disabled={submitting}
                className="rounded-xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white hover:bg-slate-800 disabled:opacity-50"
              >
                {authenticated ? 'Post' : 'Sign In'}
              </button>
            </form>

            <div className="mt-4 divide-y divide-slate-100">
              {listing.comments.length === 0 ? (
                <p className="py-4 text-sm text-slate-500">No questions asked yet.</p>
              ) : (
                listing.comments.map((c) => (
                  <div key={c.id} className="py-3">
                    <div className="flex items-center gap-2 text-xs">
                      <span className="font-bold text-slate-900">{c.authorName}</span>
                      <span className="rounded bg-slate-100 px-1.5 py-0.5 text-[10px] font-bold text-slate-600">
                        {c.authorId === listing.seller.id ? 'SELLER' : c.authorRole}
                      </span>
                      <span className="text-slate-400">{formatDateTime(c.createdAt)}</span>
                    </div>
                    <p className="mt-1 text-sm text-slate-700">{c.body}</p>
                  </div>
                ))
              )}
            </div>
          </section>
        </div>

        {/* Right Sticky Action Rail (5 cols / 4 cols) */}
        <aside className="lg:col-span-5 xl:col-span-4">
          <div className="sticky top-20 space-y-4">
            {listing.saleType === 'AUCTION' && auction ? (
              <div className="rounded-3xl border border-slate-800 bg-[#0B1120] p-5 text-white shadow-xl">
                <div className="flex items-center justify-between">
                  <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-400">
                    <Radio className={`h-3.5 w-3.5 ${wsConnected ? 'animate-pulse' : 'opacity-40'}`} />
                    {wsConnected ? 'Live STOMP Feed' : 'Connecting Live Feed'}
                  </span>
                  <span
                    className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                      auction.reserveMet
                        ? 'bg-emerald-500/20 text-emerald-300'
                        : 'bg-amber-500/20 text-amber-300'
                    }`}
                  >
                    {auction.reserveMet ? 'Reserve Met' : 'Reserve Not Met'}
                  </span>
                </div>

                <div className="mt-4 flex items-end justify-between gap-3">
                  <div>
                    <p className="text-xs font-medium uppercase tracking-wider text-slate-400">
                      {auction.currentHighBid ? 'Current High Bid' : 'Starting Bid'}
                    </p>
                    <p className="font-mono-tabular text-3xl font-extrabold text-white">
                      {formatInr(auction.currentHighBid ?? auction.startingPrice)}
                    </p>
                    {auction.highBidderName && (
                      <p className="mt-0.5 text-xs text-slate-400">
                        High bidder: <strong className="text-slate-200">{auction.highBidderName}</strong> ({auction.bidCount} bids)
                      </p>
                    )}
                  </div>
                  <CountdownBadge endsAt={auction.endsAt} serverOffsetMs={serverOffsetMs} />
                </div>

                {(softCloseToast || auction.extensionCount > 0) && (
                  <div className="mt-3 flex items-center gap-2 rounded-xl border border-amber-400/30 bg-amber-500/15 px-3 py-2 text-xs text-amber-200">
                    <Sparkles className="h-4 w-4 shrink-0 text-amber-400" />
                    <span>
                      Anti-sniping soft-close active ({auction.extensionCount} extension
                      {auction.extensionCount === 1 ? '' : 's'}).
                    </span>
                  </div>
                )}

                {auction.status === 'LIVE' && !isSeller && (
                  <div className="mt-5 space-y-3 border-t border-slate-800 pt-4">
                    <div className="grid grid-cols-2 gap-2">
                      <button
                        type="button"
                        disabled={submitting}
                        onClick={() => void handlePlaceBid(auction.nextMinimumBid)}
                        className="font-mono-tabular rounded-xl border border-slate-700 bg-slate-800 px-3 py-2 text-xs font-bold text-white hover:bg-slate-700"
                      >
                        Min {formatInr(auction.nextMinimumBid)}
                      </button>
                      <button
                        type="button"
                        disabled={submitting}
                        onClick={() =>
                          void handlePlaceBid(auction.nextMinimumBid + auction.minIncrement)
                        }
                        className="font-mono-tabular rounded-xl border border-slate-700 bg-slate-800 px-3 py-2 text-xs font-bold text-white hover:bg-slate-700"
                      >
                        Bid {formatInr(auction.nextMinimumBid + auction.minIncrement)}
                      </button>
                    </div>

                    <div className="flex gap-2">
                      <input
                        type="number"
                        value={bidAmount}
                        onChange={(e) => setBidAmount(e.target.value)}
                        className="font-mono-tabular w-full rounded-xl border border-slate-700 bg-slate-900 px-3 py-2.5 text-sm font-bold text-white focus:border-emerald-400 focus:outline-none"
                      />
                      <button
                        type="button"
                        disabled={submitting}
                        onClick={() => void handlePlaceBid()}
                        className="shrink-0 rounded-xl bg-orange-600 px-5 py-2.5 text-sm font-bold text-white hover:bg-orange-500 disabled:opacity-50"
                      >
                        {authenticated ? 'Place Bid' : 'Sign In to Bid'}
                      </button>
                    </div>
                    <p className="text-[11px] text-slate-400">
                      Only a ₹499 inspection booking fee is paid after winning; pay seller directly after mechanic approval.
                    </p>
                  </div>
                )}

                {/* Bid History */}
                <div className="mt-5 border-t border-slate-800 pt-4">
                  <p className="mb-2 text-xs font-bold uppercase tracking-wider text-slate-400">
                    Bid History
                  </p>
                  <div className="max-h-52 space-y-2 overflow-y-auto pr-1">
                    {bids.length === 0 ? (
                      <p className="text-xs text-slate-400">No bids placed yet. Be the first!</p>
                    ) : (
                      bids.map((b) => (
                        <div
                          key={b.id}
                          className="flex items-center justify-between rounded-lg bg-slate-900/80 px-3 py-2 text-xs"
                        >
                          <div>
                            <span className="font-semibold text-white">{b.bidderName}</span>
                            {b.winning && (
                              <span className="ml-2 rounded bg-emerald-500/20 px-1.5 py-0.5 text-[10px] font-bold text-emerald-300">
                                WINNING
                              </span>
                            )}
                          </div>
                          <span className="font-mono-tabular font-bold text-emerald-400">
                            {formatInr(b.amount)}
                          </span>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              </div>
            ) : (
              /* Spinny-Style Fixed Price & Offer Card */
              <div className="rounded-3xl border border-slate-200 bg-white p-5 shadow-lg">
                <div className="flex items-center justify-between">
                  <span className="rounded-full bg-teal-50 px-3 py-1 text-xs font-bold text-teal-800">
                    Fixed Price • Negotiable Offer
                  </span>
                  <span className="text-xs font-semibold text-slate-500">Zero Escrow</span>
                </div>

                <p className="font-mono-tabular mt-3 text-3xl font-extrabold text-slate-900">
                  {formatInr(listing.askingPrice)}
                </p>
                <p className="mt-1 text-xs text-slate-500">
                  Direct buyer-to-seller payment after on-delivery 24-point mechanic inspection.
                </p>

                <div className="mt-4 space-y-1.5 rounded-xl bg-slate-50 p-3 text-xs text-slate-700">
                  <p className="flex items-center gap-1.5">
                    <CheckCircle2 className="h-4 w-4 text-emerald-600" />
                    Certified mechanic accompanies handover (₹499 booking fee)
                  </p>
                  <p className="flex items-center gap-1.5">
                    <ShieldCheck className="h-4 w-4 text-emerald-600" />
                    Walk away with fee refund if RED defect / RC mismatch found
                  </p>
                </div>

                {listing.status === 'LIVE' && !isSeller && (
                  <form onSubmit={handleSubmitOffer} className="mt-4 space-y-2.5 border-t border-slate-100 pt-4">
                    <label className="block text-xs font-bold uppercase tracking-wider text-slate-500">
                      Submit Offer (₹)
                    </label>
                    <input
                      type="number"
                      required
                      min={1000}
                      placeholder={String(listing.askingPrice)}
                      value={offerAmount}
                      onChange={(e) => setOfferAmount(e.target.value)}
                      className="font-mono-tabular w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm font-bold focus:border-teal-600 focus:outline-none"
                    />
                    <input
                      type="text"
                      placeholder="Optional note (e.g. Ready for weekend inspection)"
                      value={offerNote}
                      onChange={(e) => setOfferNote(e.target.value)}
                      className="w-full rounded-xl border border-slate-200 px-3.5 py-2 text-xs focus:border-teal-600 focus:outline-none"
                    />
                    <button
                      type="submit"
                      disabled={submitting}
                      className="w-full rounded-xl bg-teal-700 py-2.5 text-sm font-bold text-white hover:bg-teal-600 disabled:opacity-50"
                    >
                      {authenticated ? 'Submit Offer' : 'Sign In to Make Offer'}
                    </button>
                  </form>
                )}

                {offers.length > 0 && (
                  <div className="mt-5 space-y-2.5 border-t border-slate-100 pt-4">
                    <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500">
                      Offers ({offers.length})
                    </h3>
                    {offers.map((o) => (
                      <div key={o.id} className="rounded-xl border border-slate-200 p-3 text-xs">
                        <div className="flex items-center justify-between">
                          <span className="font-bold text-slate-900">{o.buyerName}</span>
                          <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[10px] font-bold text-slate-700">
                            {o.status}
                          </span>
                        </div>
                        <p className="font-mono-tabular mt-1 text-base font-extrabold text-slate-900">
                          {formatInr(o.offerAmount)}
                        </p>
                        {o.message && <p className="mt-1 text-slate-600">{o.message}</p>}

                        {isSeller && o.status === 'PENDING' && (
                          <div className="mt-2.5 space-y-2">
                            <div className="flex gap-1.5">
                              <button
                                type="button"
                                onClick={() => void handleRespondOffer(o.id, 'ACCEPT')}
                                className="flex-1 rounded-lg bg-emerald-600 py-1.5 font-semibold text-white hover:bg-emerald-500"
                              >
                                Accept
                              </button>
                              <button
                                type="button"
                                onClick={() => setCounterOfferId(o.id)}
                                className="flex-1 rounded-lg bg-amber-500 py-1.5 font-semibold text-slate-950"
                              >
                                Counter
                              </button>
                              <button
                                type="button"
                                onClick={() => void handleRespondOffer(o.id, 'REJECT')}
                                className="rounded-lg border border-slate-200 px-2.5 py-1.5 font-semibold text-slate-600"
                              >
                                Reject
                              </button>
                            </div>
                            {counterOfferId === o.id && (
                              <div className="flex gap-1.5">
                                <input
                                  type="number"
                                  placeholder="Counter ₹"
                                  value={counterAmount}
                                  onChange={(e) => setCounterAmount(e.target.value)}
                                  className="w-full rounded-lg border border-slate-200 px-2 py-1"
                                />
                                <button
                                  type="button"
                                  onClick={() =>
                                    void handleRespondOffer(o.id, 'COUNTER', Number(counterAmount))
                                  }
                                  className="rounded-lg bg-slate-900 px-3 py-1 font-semibold text-white"
                                >
                                  Send
                                </button>
                              </div>
                            )}
                          </div>
                        )}

                        {!isSeller && o.status === 'COUNTERED' && o.buyerId === profile?.id && (
                          <button
                            type="button"
                            onClick={() => void handleRespondOffer(o.id, 'ACCEPT')}
                            className="mt-2 w-full rounded-lg bg-emerald-600 py-1.5 font-semibold text-white"
                          >
                            Accept Counter Offer ({formatInr(o.offerAmount)})
                          </button>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {/* Schedule Delivery Inspection CTA */}
            {canBookDelivery && (
              <div className="rounded-2xl border border-emerald-300 bg-emerald-50 p-4 shadow-sm">
                <div className="flex items-center gap-2 font-bold text-emerald-950">
                  <CalendarCheck className="h-5 w-5 text-emerald-700" />
                  <span>Deal Agreed — Book Mechanic Delivery!</span>
                </div>
                {!showBookingForm ? (
                  <button
                    type="button"
                    onClick={() => setShowBookingForm(true)}
                    className="mt-3 w-full rounded-xl bg-emerald-600 py-2.5 text-sm font-bold text-white hover:bg-emerald-500"
                  >
                    Schedule Delivery &amp; Inspection
                  </button>
                ) : (
                  <form onSubmit={handleBookDelivery} className="mt-3 space-y-2.5">
                    <input
                      type="text"
                      required
                      value={meetupAddress}
                      onChange={(e) => setMeetupAddress(e.target.value)}
                      placeholder="Meetup location / address"
                      className="w-full rounded-xl border border-emerald-200 bg-white px-3 py-2 text-xs"
                    />
                    <input
                      type="datetime-local"
                      required
                      value={scheduledAt}
                      onChange={(e) => setScheduledAt(e.target.value)}
                      className="w-full rounded-xl border border-emerald-200 bg-white px-3 py-2 text-xs"
                    />
                    <button
                      type="submit"
                      disabled={submitting}
                      className="w-full rounded-xl bg-emerald-600 py-2 text-xs font-bold text-white"
                    >
                      Confirm Booking (₹499 Fee Next)
                    </button>
                  </form>
                )}
              </div>
            )}
          </div>
        </aside>
      </div>
    </div>
  );
}

function Spec({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-slate-100 bg-slate-50 px-3 py-2">
      <dt className="text-[11px] font-medium text-slate-500">{label}</dt>
      <dd className="mt-0.5 font-semibold text-slate-900">{value}</dd>
    </div>
  );
}
