import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, Clock, Ticket } from 'lucide-react';
import { eventService } from '../services/eventService';
import { bookingService } from '../services/bookingService';
import { useAuth } from '../hooks/useAuth';
import { extractApiError, formatDateTime } from '../utils/formatters';
import LoadingSpinner from '../components/LoadingSpinner';
import AlertBanner from '../components/AlertBanner';
import EventCard from '../components/EventCard';
import CountdownTimer from '../components/CountdownTimer';
import EmptyState from '../components/EmptyState';

export default function UserDashboardPage() {
  const { user } = useAuth();
  const [events, setEvents] = useState([]);
  const [myData, setMyData] = useState({ holds: [], bookings: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let mounted = true;
    Promise.all([eventService.listEvents(), bookingService.getMyBookings()])
      .then(([eventsRes, myRes]) => {
        if (!mounted) return;
        setEvents(eventsRes);
        setMyData(myRes);
      })
      .catch((err) => {
        if (mounted) setError(extractApiError(err, 'Failed to load dashboard data.'));
      })
      .finally(() => {
        if (mounted) setLoading(false);
      });
    return () => {
      mounted = false;
    };
  }, []);

  if (loading) return <LoadingSpinner label="Loading your dashboard..." />;

  const activeHolds = myData.holds.filter((h) => h.status === 'ACTIVE');
  const confirmedBookings = myData.bookings.filter((b) => b.status === 'CONFIRMED');

  return (
    <div className="space-y-8">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Welcome, {user?.name}</h1>
          <p className="text-sm text-slate-600">Monitor your active seat holds, confirmed tickets, and upcoming events.</p>
        </div>
        <Link
          to="/events"
          className="inline-flex items-center justify-center rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700"
        >
          Browse All Events
        </Link>
      </div>

      <AlertBanner type="error" message={error} onDismiss={() => setError('')} />

      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-semibold uppercase">Upcoming Events</span>
            <Calendar className="h-4 w-4 text-brand-600" />
          </div>
          <p className="mt-2 text-3xl font-bold text-slate-900">{events.length}</p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-semibold uppercase">Active Holds</span>
            <Clock className="h-4 w-4 text-amber-600" />
          </div>
          <p className="mt-2 text-3xl font-bold text-slate-900">{activeHolds.length}</p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-semibold uppercase">Confirmed Bookings</span>
            <Ticket className="h-4 w-4 text-emerald-600" />
          </div>
          <p className="mt-2 text-3xl font-bold text-slate-900">{confirmedBookings.length}</p>
        </div>
      </div>

      {activeHolds.length > 0 && (
        <section className="space-y-4">
          <h2 className="text-lg font-bold text-slate-900">Active Seat Holds</h2>
          <div className="grid gap-4 md:grid-cols-2">
            {activeHolds.map((hold) => (
              <div
                key={hold.id}
                className="flex flex-col justify-between gap-4 rounded-2xl border border-amber-200 bg-amber-50/40 p-5 sm:flex-row sm:items-center"
              >
                <div>
                  <h3 className="font-semibold text-slate-900">{hold.eventName}</h3>
                  <p className="mt-1 text-xs text-slate-600">
                    {hold.quantity} seat(s) · {formatDateTime(hold.eventDate)}
                  </p>
                  <div className="mt-3">
                    <CountdownTimer expiresAt={hold.expiresAt} />
                  </div>
                </div>
                <Link
                  to={`/holds/${hold.id}`}
                  className="shrink-0 rounded-xl bg-brand-600 px-4 py-2.5 text-center text-xs font-semibold text-white hover:bg-brand-700"
                >
                  Confirm or Cancel
                </Link>
              </div>
            ))}
          </div>
        </section>
      )}

      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-bold text-slate-900">Upcoming Events</h2>
          <Link to="/events" className="text-sm font-semibold text-brand-600 hover:text-brand-700">
            View all →
          </Link>
        </div>
        {events.length === 0 ? (
          <EmptyState
            title="No events published yet"
            description="Check back soon—organisers will publish upcoming workshops, fests, and seminars here."
          />
        ) : (
          <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {events.slice(0, 6).map((event) => (
              <EventCard key={event.id} event={event} />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
