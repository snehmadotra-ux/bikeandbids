import { useState } from 'react';
import { Link, NavLink } from 'react-router-dom';
import { Bike, KeyRound, LogOut, ShieldCheck, Wrench, CalendarCheck, PlusCircle } from 'lucide-react';
import { useAuth } from '../lib/auth';

const ROLE_BADGE_STYLES: Record<string, string> = {
  BUYER: 'bg-sky-500/20 text-sky-300 border-sky-400/30',
  SELLER: 'bg-amber-500/20 text-amber-300 border-amber-400/30',
  MECHANIC: 'bg-emerald-500/20 text-emerald-300 border-emerald-400/30',
  ADMIN: 'bg-purple-500/20 text-purple-300 border-purple-400/30',
};

export function Navbar() {
  const { authenticated, profile, login, register, logout } = useAuth();
  const [showDevAccounts, setShowDevAccounts] = useState(false);

  const navClass = ({ isActive }: { isActive: boolean }) =>
    `inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-medium transition ${
      isActive
        ? 'bg-white/15 text-white'
        : 'text-slate-300 hover:bg-white/10 hover:text-white'
    }`;

  return (
    <header className="sticky top-0 z-40 border-b border-slate-800 bg-[#0B1120] text-white shadow-sm">
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-4 px-4 py-3 sm:px-6">
        <div className="flex items-center gap-6">
          <Link to="/" className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-emerald-500 text-slate-950 shadow-sm">
              <Bike className="h-5 w-5" />
            </span>
            <div>
              <div className="flex items-center gap-1.5 text-lg font-extrabold tracking-tight">
                <span>Bike</span>
                <span className="text-emerald-400">&amp;</span>
                <span>Bids</span>
              </div>
              <p className="hidden text-[10px] font-medium uppercase tracking-wider text-slate-400 sm:block">
                Vault-Verified • Mechanic-Inspected
              </p>
            </div>
          </Link>

          <nav className="hidden items-center gap-1 md:flex">
            <NavLink to="/" end className={navClass}>
              Explore Bikes
            </NavLink>
            <NavLink to="/sell" className={navClass}>
              <PlusCircle className="h-4 w-4" />
              Sell a Bike
            </NavLink>
            <NavLink to="/bookings" className={navClass}>
              <CalendarCheck className="h-4 w-4" />
              My Bookings
            </NavLink>
            <NavLink to="/mechanic" className={navClass}>
              <Wrench className="h-4 w-4" />
              Mechanic Hub
            </NavLink>
          </nav>
        </div>

        <div className="relative flex items-center gap-2.5">
          {!authenticated ? (
            <>
              <button
                type="button"
                onClick={() => setShowDevAccounts((v) => !v)}
                className="hidden items-center gap-1 rounded-lg border border-slate-700 px-2.5 py-1.5 text-xs font-medium text-slate-300 hover:bg-slate-800 sm:inline-flex"
              >
                <KeyRound className="h-3.5 w-3.5 text-emerald-400" />
                Dev Logins
              </button>
              <button
                type="button"
                onClick={register}
                className="rounded-lg border border-slate-700 px-3 py-1.5 text-sm font-medium text-slate-200 hover:bg-slate-800"
              >
                Register
              </button>
              <button
                type="button"
                onClick={login}
                className="rounded-lg bg-emerald-500 px-3.5 py-1.5 text-sm font-semibold text-slate-950 hover:bg-emerald-400"
              >
                Sign In
              </button>
            </>
          ) : (
            <div className="flex items-center gap-3">
              <div className="hidden text-right sm:block">
                <div className="flex items-center justify-end gap-2">
                  <span className="text-sm font-semibold text-white">
                    {profile?.fullName ?? 'Signed In'}
                  </span>
                  {profile?.role && (
                    <span
                      className={`rounded-full border px-2 py-0.5 text-[10px] font-bold tracking-wide ${
                        ROLE_BADGE_STYLES[profile.role] ?? 'bg-slate-700 text-slate-200'
                      }`}
                    >
                      {profile.role}
                    </span>
                  )}
                </div>
                <p className="text-xs text-slate-400">{profile?.city ?? 'India'}</p>
              </div>
              <button
                type="button"
                onClick={logout}
                className="inline-flex items-center gap-1.5 rounded-lg border border-slate-700 px-3 py-1.5 text-xs font-medium text-slate-300 hover:bg-slate-800 hover:text-white"
              >
                <LogOut className="h-3.5 w-3.5" />
                Sign Out
              </button>
            </div>
          )}

          {showDevAccounts && !authenticated && (
            <div className="absolute right-0 top-12 z-50 w-72 rounded-xl border border-slate-700 bg-slate-900 p-3.5 text-xs shadow-xl">
              <div className="mb-2 flex items-center justify-between font-semibold text-white">
                <span className="flex items-center gap-1.5">
                  <ShieldCheck className="h-4 w-4 text-emerald-400" />
                  Keycloak Dev Credentials
                </span>
                <button
                  type="button"
                  onClick={() => setShowDevAccounts(false)}
                  className="text-slate-400 hover:text-white"
                >
                  ✕
                </button>
              </div>
              <p className="mb-2 text-slate-400">
                Password for all dev accounts:{' '}
                <code className="rounded bg-slate-800 px-1.5 py-0.5 text-emerald-300">
                  Password@123
                </code>
              </p>
              <ul className="space-y-1.5 text-slate-300">
                <li>• <code className="text-sky-300">buyer@bikeandbids.in</code> (BUYER)</li>
                <li>• <code className="text-amber-300">seller@bikeandbids.in</code> (SELLER)</li>
                <li>• <code className="text-emerald-300">mechanic@bikeandbids.in</code> (MECHANIC)</li>
                <li>• <code className="text-purple-300">admin@bikeandbids.in</code> (ADMIN)</li>
              </ul>
            </div>
          )}
        </div>
      </div>

      {/* Mobile Nav */}
      <div className="flex items-center gap-1 overflow-x-auto border-t border-slate-800 px-3 py-2 md:hidden">
        <NavLink to="/" end className={navClass}>Explore</NavLink>
        <NavLink to="/sell" className={navClass}>Sell</NavLink>
        <NavLink to="/bookings" className={navClass}>Bookings</NavLink>
        <NavLink to="/mechanic" className={navClass}>Mechanic</NavLink>
      </div>
    </header>
  );
}
