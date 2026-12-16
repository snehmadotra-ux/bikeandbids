import { useEffect, useState } from 'react';
import { Search, SlidersHorizontal, ShieldCheck, Gavel, Wrench, X } from 'lucide-react';
import { apiRequest } from '../lib/api';
import type { ListingStatus, ListingSummary, PagedResponse, SaleType } from '../types/api';
import { ListingCard } from '../components/ListingCard';

const POPULAR_BRANDS = ['Royal Enfield', 'KTM', 'Yamaha', 'Triumph', 'Honda', 'Kawasaki'];
const POPULAR_CITIES = ['Pune', 'Bengaluru', 'Mumbai', 'Delhi', 'Hyderabad'];

export function ExplorePage() {
  const [query, setQuery] = useState('');
  const [saleType, setSaleType] = useState<'' | SaleType>('');
  const [status, setStatus] = useState<ListingStatus>('LIVE');
  const [city, setCity] = useState('');
  const [brand, setBrand] = useState('');
  const [minPrice, setMinPrice] = useState('');
  const [maxPrice, setMaxPrice] = useState('');
  const [minCc, setMinCc] = useState('');
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('desc');
  const [page, setPage] = useState(0);

  const [data, setData] = useState<PagedResponse<ListingSummary> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);

    const params = new URLSearchParams();
    params.set('status', status);
    params.set('page', String(page));
    params.set('size', '12');
    params.set('sortBy', sortBy);
    params.set('sortDir', sortDir);
    if (saleType) params.set('saleType', saleType);
    if (city.trim()) params.set('city', city.trim());
    if (brand.trim()) params.set('brand', brand.trim());
    if (minPrice.trim()) params.set('minPrice', minPrice.trim());
    if (maxPrice.trim()) params.set('maxPrice', maxPrice.trim());
    if (minCc.trim()) params.set('minCc', minCc.trim());
    if (query.trim()) params.set('q', query.trim());

    void apiRequest<PagedResponse<ListingSummary>>(`/api/v1/listings?${params.toString()}`)
      .then((res) => {
        if (!cancelled) setData(res);
      })
      .catch((err: Error) => {
        if (!cancelled) setError(err.message);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [status, saleType, city, brand, minPrice, maxPrice, minCc, query, sortBy, sortDir, page]);

  const clearAll = () => {
    setQuery('');
    setSaleType('');
    setStatus('LIVE');
    setCity('');
    setBrand('');
    setMinPrice('');
    setMaxPrice('');
    setMinCc('');
    setPage(0);
  };

  const activeFilters: Array<{ label: string; clear: () => void }> = [];
  if (saleType) activeFilters.push({ label: saleType === 'AUCTION' ? 'Auctions Only' : 'Fixed Price', clear: () => setSaleType('') });
  if (city) activeFilters.push({ label: `City: ${city}`, clear: () => setCity('') });
  if (brand) activeFilters.push({ label: `Brand: ${brand}`, clear: () => setBrand('') });
  if (minPrice || maxPrice) {
    activeFilters.push({
      label: `Budget: ₹${minPrice || '0'} – ₹${maxPrice || 'Any'}`,
      clear: () => {
        setMinPrice('');
        setMaxPrice('');
      },
    });
  }
  if (minCc) activeFilters.push({ label: `${minCc}+ cc`, clear: () => setMinCc('') });

  return (
    <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
      {/* Hero Banner */}
      <section className="mb-6 overflow-hidden rounded-3xl bg-gradient-to-r from-[#0B1120] via-slate-900 to-teal-950 p-6 text-white shadow-lg sm:p-8">
        <div className="flex flex-col justify-between gap-6 lg:flex-row lg:items-center">
          <div className="max-w-2xl">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-500/20 px-3 py-1 text-xs font-semibold text-emerald-300 ring-1 ring-emerald-400/30">
              <ShieldCheck className="h-3.5 w-3.5" />
              Asset-Light High-Trust Two-Wheeler Marketplace
            </span>
            <h1 className="mt-3 text-2xl font-extrabold tracking-tight sm:text-4xl">
              Bid Live or Buy Direct — Always{' '}
              <span className="text-emerald-400">Mechanic-Inspected</span> at Delivery.
            </h1>
            <p className="mt-2.5 text-sm text-slate-300 sm:text-base">
              Enthusiast bikes on 2-minute soft-close auctions, commuters on transparent offers.
              DigiLocker RC &amp; eChallan records encrypted in HashiCorp Vault and verified on handover.
            </p>
          </div>

          <div className="grid shrink-0 grid-cols-3 gap-3 text-center">
            <div className="rounded-2xl border border-white/10 bg-white/5 px-4 py-3">
              <Gavel className="mx-auto h-5 w-5 text-orange-400" />
              <p className="mt-1.5 text-xs font-bold">2-Min Soft-Close</p>
              <p className="text-[11px] text-slate-400">Anti-sniping UTC</p>
            </div>
            <div className="rounded-2xl border border-white/10 bg-white/5 px-4 py-3">
              <ShieldCheck className="mx-auto h-5 w-5 text-emerald-400" />
              <p className="mt-1.5 text-xs font-bold">Vault BikeFax™</p>
              <p className="text-[11px] text-slate-400">Mechanic-only PII</p>
            </div>
            <div className="rounded-2xl border border-white/10 bg-white/5 px-4 py-3">
              <Wrench className="mx-auto h-5 w-5 text-sky-400" />
              <p className="mt-1.5 text-xs font-bold">24-Point Check</p>
              <p className="text-[11px] text-slate-400">₹499 booking fee</p>
            </div>
          </div>
        </div>
      </section>

      {/* Main Split: Filter Sidebar + Results */}
      <div className="flex flex-col gap-6 lg:flex-row">
        <aside className="w-full shrink-0 lg:w-72">
          <div className="sticky top-20 space-y-5 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <span className="flex items-center gap-2 text-sm font-bold text-slate-900">
                <SlidersHorizontal className="h-4 w-4 text-teal-700" />
                Filters
              </span>
              <button
                type="button"
                onClick={clearAll}
                className="text-xs font-semibold text-teal-700 hover:text-teal-900"
              >
                Clear All
              </button>
            </div>

            {/* Sale Mode */}
            <div>
              <label className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Selling Mode
              </label>
              <div className="mt-2 grid grid-cols-3 gap-1.5">
                {[
                  { label: 'All', val: '' as const },
                  { label: 'Auction', val: 'AUCTION' as const },
                  { label: 'Fixed', val: 'FIXED_PRICE' as const },
                ].map((opt) => (
                  <button
                    key={opt.label}
                    type="button"
                    onClick={() => {
                      setSaleType(opt.val);
                      setPage(0);
                    }}
                    className={`rounded-lg px-2.5 py-1.5 text-xs font-semibold transition ${
                      saleType === opt.val
                        ? 'bg-slate-900 text-white'
                        : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                    }`}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>
            </div>

            {/* Status */}
            <div>
              <label className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Status
              </label>
              <div className="mt-2 grid grid-cols-2 gap-1.5">
                {(['LIVE', 'SOLD'] as const).map((s) => (
                  <button
                    key={s}
                    type="button"
                    onClick={() => {
                      setStatus(s);
                      setPage(0);
                    }}
                    className={`rounded-lg px-2.5 py-1.5 text-xs font-semibold transition ${
                      status === s
                        ? 'bg-teal-700 text-white'
                        : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                    }`}
                  >
                    {s === 'LIVE' ? 'Live Now' : 'Sold / Closed'}
                  </button>
                ))}
              </div>
            </div>

            {/* Budget */}
            <div>
              <label className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Budget (₹)
              </label>
              <div className="mt-2 grid grid-cols-2 gap-2">
                <input
                  type="number"
                  placeholder="Min ₹"
                  value={minPrice}
                  onChange={(e) => {
                    setMinPrice(e.target.value);
                    setPage(0);
                  }}
                  className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs focus:border-teal-600 focus:outline-none"
                />
                <input
                  type="number"
                  placeholder="Max ₹"
                  value={maxPrice}
                  onChange={(e) => {
                    setMaxPrice(e.target.value);
                    setPage(0);
                  }}
                  className="w-full rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs focus:border-teal-600 focus:outline-none"
                />
              </div>
            </div>

            {/* Brand */}
            <div>
              <label className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Popular Brands
              </label>
              <div className="mt-2 flex flex-wrap gap-1.5">
                {POPULAR_BRANDS.map((b) => (
                  <button
                    key={b}
                    type="button"
                    onClick={() => {
                      setBrand((prev) => (prev === b ? '' : b));
                      setPage(0);
                    }}
                    className={`rounded-full border px-2.5 py-1 text-xs font-medium transition ${
                      brand === b
                        ? 'border-teal-700 bg-teal-50 text-teal-800'
                        : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                    }`}
                  >
                    {b}
                  </button>
                ))}
              </div>
            </div>

            {/* City */}
            <div>
              <label className="text-xs font-bold uppercase tracking-wider text-slate-500">
                City
              </label>
              <select
                value={city}
                onChange={(e) => {
                  setCity(e.target.value);
                  setPage(0);
                }}
                className="mt-2 w-full rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs focus:border-teal-600 focus:outline-none"
              >
                <option value="">All Cities</option>
                {POPULAR_CITIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>

            {/* Engine CC */}
            <div>
              <label className="text-xs font-bold uppercase tracking-wider text-slate-500">
                Min Displacement (cc)
              </label>
              <div className="mt-2 flex gap-1.5">
                {[
                  { label: 'Any', val: '' },
                  { label: '200+ cc', val: '200' },
                  { label: '350+ cc', val: '350' },
                ].map((opt) => (
                  <button
                    key={opt.label}
                    type="button"
                    onClick={() => {
                      setMinCc(opt.val);
                      setPage(0);
                    }}
                    className={`flex-1 rounded-lg px-2 py-1.5 text-xs font-medium ${
                      minCc === opt.val
                        ? 'bg-slate-900 text-white'
                        : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                    }`}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </aside>

        {/* Main Content */}
        <div className="flex-1">
          {/* Search + Sort Bar */}
          <div className="mb-4 flex flex-col gap-3 rounded-2xl border border-slate-200 bg-white p-3.5 shadow-sm sm:flex-row sm:items-center sm:justify-between">
            <div className="relative flex-1">
              <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
              <input
                type="text"
                placeholder="Search brand, model, or variant (e.g. Duke 390, Classic 350)..."
                value={query}
                onChange={(e) => {
                  setQuery(e.target.value);
                  setPage(0);
                }}
                className="w-full rounded-xl border border-slate-200 bg-slate-50 py-2 pl-9 pr-3 text-sm focus:border-teal-600 focus:bg-white focus:outline-none"
              />
            </div>

            <div className="flex items-center gap-2">
              <span className="text-xs font-medium text-slate-500">Sort by:</span>
              <select
                value={`${sortBy}:${sortDir}`}
                onChange={(e) => {
                  const [f, d] = e.target.value.split(':') as [string, 'asc' | 'desc'];
                  setSortBy(f);
                  setSortDir(d);
                  setPage(0);
                }}
                className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-800 focus:border-teal-600 focus:outline-none"
              >
                <option value="createdAt:desc">Newest Listed</option>
                <option value="askingPrice:asc">Price: Low to High</option>
                <option value="askingPrice:desc">Price: High to Low</option>
                <option value="odometerKm:asc">Lowest Odometer</option>
                <option value="displacementCc:desc">Highest CC</option>
              </select>
            </div>
          </div>

          {/* Active filter chips */}
          {activeFilters.length > 0 && (
            <div className="mb-4 flex flex-wrap items-center gap-2">
              {activeFilters.map((f) => (
                <button
                  key={f.label}
                  type="button"
                  onClick={f.clear}
                  className="inline-flex items-center gap-1 rounded-full bg-slate-200/80 px-3 py-1 text-xs font-semibold text-slate-800 hover:bg-slate-300"
                >
                  {f.label}
                  <X className="h-3 w-3" />
                </button>
              ))}
            </div>
          )}

          {error && (
            <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
              {error}
            </div>
          )}

          {loading ? (
            <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
              {[1, 2, 3].map((n) => (
                <div key={n} className="h-72 animate-pulse rounded-2xl bg-slate-200" />
              ))}
            </div>
          ) : data && data.items.length > 0 ? (
            <>
              <p className="mb-3 text-xs font-medium text-slate-500">
                Showing {data.items.length} of {data.totalElements} two-wheelers
              </p>
              <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
                {data.items.map((listing) => (
                  <ListingCard key={listing.id} listing={listing} />
                ))}
              </div>
              {data.totalPages > 1 && (
                <div className="mt-6 flex items-center justify-center gap-2">
                  <button
                    type="button"
                    disabled={page === 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                    className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold disabled:opacity-40"
                  >
                    Previous
                  </button>
                  <span className="text-xs font-medium text-slate-600">
                    Page {data.page + 1} of {data.totalPages}
                  </span>
                  <button
                    type="button"
                    disabled={data.last}
                    onClick={() => setPage((p) => p + 1)}
                    className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold disabled:opacity-40"
                  >
                    Next
                  </button>
                </div>
              )}
            </>
          ) : (
            <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center">
              <p className="text-base font-bold text-slate-800">No motorcycles match these filters</p>
              <p className="mt-1 text-sm text-slate-500">
                Try clearing filters or switching between Live and Sold listings.
              </p>
              <button
                type="button"
                onClick={clearAll}
                className="mt-4 rounded-xl bg-slate-900 px-4 py-2 text-xs font-semibold text-white"
              >
                Reset Filters
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
