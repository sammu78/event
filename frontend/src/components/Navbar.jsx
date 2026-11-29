import { Link, NavLink, useNavigate } from 'react-router-dom';
import { CalendarCheck2, LogOut, Menu, X } from 'lucide-react';
import { useState } from 'react';
import { useAuth } from '../hooks/useAuth';
import StatusBadge from './StatusBadge';

export default function Navbar() {
  const { isAuthenticated, user, logout } = useAuth();
  const navigate = useNavigate();
  const [open, setOpen] = useState(false);

  const handleLogout = () => {
    logout();
    setOpen(false);
    navigate('/login');
  };

  const navLinkClass = ({ isActive }) =>
    `rounded-lg px-3 py-2 text-sm font-medium transition ${
      isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex max-w-7xl items-center justify-between px-4 py-3 sm:px-6 lg:px-8">
        <Link to="/" className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-600 text-white shadow-sm">
            <CalendarCheck2 className="h-5 w-5" />
          </div>
          <span className="text-lg font-bold tracking-tight text-slate-900">
            Event<span className="text-brand-600">Ease</span>
          </span>
        </Link>

        <nav className="hidden items-center gap-1 md:flex">
          {isAuthenticated && user?.role === 'USER' && (
            <>
              <NavLink to="/dashboard" className={navLinkClass}>
                Dashboard
              </NavLink>
              <NavLink to="/events" className={navLinkClass}>
                Browse Events
              </NavLink>
              <NavLink to="/my-bookings" className={navLinkClass}>
                My Bookings
              </NavLink>
            </>
          )}
          {isAuthenticated && user?.role === 'ORGANISER' && (
            <>
              <NavLink to="/organiser/dashboard" className={navLinkClass}>
                Organiser Dashboard
              </NavLink>
              <NavLink to="/organiser/events/new" className={navLinkClass}>
                Create Event
              </NavLink>
              <NavLink to="/events" className={navLinkClass}>
                Browse Events
              </NavLink>
            </>
          )}
        </nav>

        <div className="hidden items-center gap-3 md:flex">
          {isAuthenticated ? (
            <>
              <div className="flex items-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-3 py-1.5">
                <span className="text-sm font-medium text-slate-700">{user?.name}</span>
                <StatusBadge status={user?.role} />
              </div>
              <button
                type="button"
                onClick={handleLogout}
                className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-100"
              >
                <LogOut className="h-4 w-4" />
                Logout
              </button>
            </>
          ) : (
            <>
              <Link
                to="/login"
                className="rounded-xl px-4 py-2 text-sm font-semibold text-slate-700 transition hover:bg-slate-100"
              >
                Log in
              </Link>
              <Link
                to="/register"
                className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700"
              >
                Get Started
              </Link>
            </>
          )}
        </div>

        <button
          type="button"
          aria-label="Toggle menu"
          onClick={() => setOpen((v) => !v)}
          className="rounded-lg p-2 text-slate-600 hover:bg-slate-100 md:hidden"
        >
          {open ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {open && (
        <div className="border-t border-slate-200 bg-white px-4 py-3 md:hidden">
          <div className="flex flex-col gap-1">
            {isAuthenticated && user?.role === 'USER' && (
              <>
                <NavLink to="/dashboard" onClick={() => setOpen(false)} className={navLinkClass}>
                  Dashboard
                </NavLink>
                <NavLink to="/events" onClick={() => setOpen(false)} className={navLinkClass}>
                  Browse Events
                </NavLink>
                <NavLink to="/my-bookings" onClick={() => setOpen(false)} className={navLinkClass}>
                  My Bookings
                </NavLink>
              </>
            )}
            {isAuthenticated && user?.role === 'ORGANISER' && (
              <>
                <NavLink to="/organiser/dashboard" onClick={() => setOpen(false)} className={navLinkClass}>
                  Organiser Dashboard
                </NavLink>
                <NavLink to="/organiser/events/new" onClick={() => setOpen(false)} className={navLinkClass}>
                  Create Event
                </NavLink>
                <NavLink to="/events" onClick={() => setOpen(false)} className={navLinkClass}>
                  Browse Events
                </NavLink>
              </>
            )}
            {isAuthenticated ? (
              <button
                type="button"
                onClick={handleLogout}
                className="mt-2 flex items-center gap-2 rounded-xl border border-slate-200 px-3 py-2 text-sm font-medium text-slate-700"
              >
                <LogOut className="h-4 w-4" />
                Logout ({user?.name})
              </button>
            ) : (
              <div className="mt-2 flex flex-col gap-2">
                <Link
                  to="/login"
                  onClick={() => setOpen(false)}
                  className="rounded-xl border border-slate-200 px-4 py-2 text-center text-sm font-semibold text-slate-700"
                >
                  Log in
                </Link>
                <Link
                  to="/register"
                  onClick={() => setOpen(false)}
                  className="rounded-xl bg-brand-600 px-4 py-2 text-center text-sm font-semibold text-white"
                >
                  Register
                </Link>
              </div>
            )}
          </div>
        </div>
      )}
    </header>
  );
}
