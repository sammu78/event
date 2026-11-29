import { Link } from 'react-router-dom';
import { ArrowRight, Calendar, Lock, RefreshCw, ShieldCheck, Ticket } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

export default function LandingPage() {
  const { isAuthenticated, user } = useAuth();
  const dashboardPath = user?.role === 'ORGANISER' ? '/organiser/dashboard' : '/dashboard';

  return (
    <div className="space-y-16 py-6">
      <section className="rounded-3xl bg-gradient-to-br from-brand-700 via-brand-600 to-indigo-700 px-6 py-16 text-white shadow-xl sm:px-12 lg:py-20">
        <div className="mx-auto max-w-3xl text-center">
          <span className="inline-flex items-center gap-2 rounded-full bg-white/15 px-3.5 py-1 text-xs font-semibold uppercase tracking-wider text-brand-50">
            <ShieldCheck className="h-4 w-4" />
            Zero-Oversell Seat Management
          </span>
          <h1 className="mt-6 text-4xl font-extrabold tracking-tight sm:text-5xl">
            Smart Event Booking Built for High Concurrency
          </h1>
          <p className="mt-5 text-base leading-relaxed text-brand-100 sm:text-lg">
            EventEase lets organisers launch capacity-controlled events and empowers attendees to temporarily hold,
            confirm idempotently, and manage bookings in real time.
          </p>
          <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
            {isAuthenticated ? (
              <Link
                to={dashboardPath}
                className="inline-flex items-center gap-2 rounded-xl bg-white px-6 py-3 text-sm font-semibold text-brand-700 shadow transition hover:bg-brand-50"
              >
                Go to Dashboard
                <ArrowRight className="h-4 w-4" />
              </Link>
            ) : (
              <>
                <Link
                  to="/register"
                  className="inline-flex items-center gap-2 rounded-xl bg-white px-6 py-3 text-sm font-semibold text-brand-700 shadow transition hover:bg-brand-50"
                >
                  Create Free Account
                  <ArrowRight className="h-4 w-4" />
                </Link>
                <Link
                  to="/login"
                  className="inline-flex items-center gap-2 rounded-xl border border-white/30 bg-white/10 px-6 py-3 text-sm font-semibold text-white transition hover:bg-white/20"
                >
                  Sign In
                </Link>
              </>
            )}
          </div>
        </div>
      </section>

      <section className="grid gap-6 md:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-brand-50 text-brand-600">
            <Lock className="h-5 w-5" />
          </div>
          <h3 className="mt-4 text-lg font-semibold text-slate-900">Atomic Seat Locking</h3>
          <p className="mt-2 text-sm text-slate-600">
            PostgreSQL conditional updates guarantee that competing requests for the last seat never oversell capacity.
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-brand-50 text-brand-600">
            <RefreshCw className="h-5 w-5" />
          </div>
          <h3 className="mt-4 text-lg font-semibold text-slate-900">Idempotent Confirmation</h3>
          <p className="mt-2 text-sm text-slate-600">
            Client-generated idempotency keys and database uniqueness constraints prevent duplicate bookings on retries.
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-brand-50 text-brand-600">
            <Ticket className="h-5 w-5" />
          </div>
          <h3 className="mt-4 text-lg font-semibold text-slate-900">Automatic Hold Expiry</h3>
          <p className="mt-2 text-sm text-slate-600">
            Unconfirmed holds expire automatically via scheduled and lazy server-side checks, releasing seats exactly once.
          </p>
        </div>
      </section>

      <section className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex flex-col items-start justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h2 className="text-xl font-bold text-slate-900">Built for Workshops, Tech Fests & Concerts</h2>
            <p className="mt-1 text-sm text-slate-600">
              Register as an Attendee to reserve seats or as an Organiser to publish events and monitor live bookings.
            </p>
          </div>
          <Link
            to="/register"
            className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-brand-700"
          >
            <Calendar className="h-4 w-4" />
            Explore Events
          </Link>
        </div>
      </section>
    </div>
  );
}
