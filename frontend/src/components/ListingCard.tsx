import { Link } from 'react-router-dom';
import { ShieldCheck, Gavel, Tag, MapPin } from 'lucide-react';
import type { ListingSummary } from '../types/api';
import { formatInr, formatKm } from '../lib/format';
import { CountdownBadge } from './CountdownBadge';
import { BikePlaceholder } from './BikePlaceholder';

export function ListingCard({ listing }: { listing: ListingSummary }) {
  const isAuction = listing.saleType === 'AUCTION';
  const currentAuctionPrice =
    listing.auction?.currentHighBid ?? listing.auction?.startingPrice ?? listing.askingPrice;

  return (
    <Link
      to={`/listings/${listing.id}`}
      className="group flex flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm transition duration-200 hover:-translate-y-0.5 hover:border-slate-300 hover:shadow-md"
    >
      <div className="relative aspect-[16/10] w-full overflow-hidden bg-slate-100">
        {listing.coverImageUrl ? (
          <img
            src={listing.coverImageUrl}
            alt={`${listing.modelYear} ${listing.brand} ${listing.model}`}
            className="h-full w-full object-cover transition duration-300 group-hover:scale-105"
          />
        ) : (
          <BikePlaceholder brand={listing.brand} model={listing.model} />
        )}

        <div className="absolute left-3 top-3 flex flex-wrap items-center gap-1.5">
          {isAuction ? (
            <span className="inline-flex items-center gap-1 rounded-full bg-orange-600/95 px-2.5 py-1 text-[11px] font-bold uppercase tracking-wide text-white shadow">
              <Gavel className="h-3 w-3" />
              {listing.auction?.status === 'ENDED_SOLD' ? 'Auction Sold' : 'Live Auction'}
            </span>
          ) : (
            <span className="inline-flex items-center gap-1 rounded-full bg-teal-700/95 px-2.5 py-1 text-[11px] font-bold uppercase tracking-wide text-white shadow">
              <Tag className="h-3 w-3" />
              Fixed Price
            </span>
          )}
        </div>

        {listing.verificationBadges?.rcVerified && (
          <span className="absolute right-3 top-3 inline-flex items-center gap-1 rounded-full bg-emerald-600/95 px-2.5 py-1 text-[11px] font-semibold text-white shadow">
            <ShieldCheck className="h-3.5 w-3.5" />
            RC Verified
          </span>
        )}
      </div>

      <div className="flex flex-1 flex-col justify-between p-4">
        <div>
          <h3 className="line-clamp-2 text-base font-bold text-slate-900 group-hover:text-teal-700">
            {listing.modelYear} {listing.brand} {listing.model}
            {listing.variant ? (
              <span className="font-medium text-slate-500"> • {listing.variant}</span>
            ) : null}
          </h3>

          <div className="mt-1.5 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-slate-500">
            <span>{formatKm(listing.odometerKm)}</span>
            <span>•</span>
            <span>{listing.displacementCc} cc</span>
            <span>•</span>
            <span>
              {listing.ownerCount === 1 ? '1st Owner' : `${listing.ownerCount} Owners`}
            </span>
            <span>•</span>
            <span className="inline-flex items-center gap-0.5">
              <MapPin className="h-3 w-3" />
              {listing.city}
            </span>
          </div>
        </div>

        {isAuction && listing.auction ? (
          <div className="mt-4 flex items-center justify-between gap-2 rounded-xl bg-slate-900 px-3 py-2.5 text-white">
            <div>
              <p className="text-[10px] font-medium uppercase tracking-wider text-slate-400">
                {listing.auction.currentHighBid ? 'Current Bid' : 'Starting Bid'}
              </p>
              <p className="font-mono-tabular text-base font-bold text-white">
                {formatInr(currentAuctionPrice)}
              </p>
            </div>
            <CountdownBadge endsAt={listing.auction.endsAt} compact />
          </div>
        ) : (
          <div className="mt-4 flex items-center justify-between gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5">
            <div>
              <p className="text-[10px] font-medium uppercase tracking-wider text-slate-500">
                Fixed / Offer Price
              </p>
              <p className="font-mono-tabular text-base font-bold text-slate-900">
                {formatInr(listing.askingPrice)}
              </p>
            </div>
            <span className="rounded-lg bg-teal-700 px-2.5 py-1.5 text-xs font-semibold text-white">
              Inspect &amp; Offer
            </span>
          </div>
        )}
      </div>
    </Link>
  );
}
