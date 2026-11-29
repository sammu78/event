import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarPlus, Users } from 'lucide-react';
import { organiserService } from '../services/organiserService';
import { extractApiError, formatDateTime } from '../utils/formatters';
import LoadingSpinner from '../components/LoadingSpinner';
import AlertBanner from '../components/AlertBanner';
import EmptyState from '../components/EmptyState';

export default function OrganiserDashboardPage() {
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let mounted = true;
    organiserService
      .getMyEvents()
      .then((list) => {
        if (mounted) setEvents(list);
      })
      .catch((err) => {
        if (mounted) setError(extractApiError(err, 'Failed to load organiser events.'));
      })
      .finally(() => {
        if (mounted) setLoading(false);
      });
    return () => {
      mounted = false;
    };
  }, []);

  if (loading) return <LoadingSpinner label="Loading organiser dashboard..." />;

  const totalCapacity = events.reduce((acc, ev) => acc + ev.capacity, 0);
  const totalConfirmed = events.reduce((acc, ev) => acc + ev.confirmedBookings, 0);

  return (
    <div className="space-y-8">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Organiser Dashboard</h1>
          <p className="text-sm text-slate-600">Create events, track capacity utilization, and inspect bookings.</p>
        </div>
        <Link
          to="/organiser/events/new"
          className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700"
        >
          <CalendarPlus className="h-4 w-4" />
          Create New Event
        </Link>
      </div>

      <AlertBanner type="error" message={error} onDismiss={() => setError('')} />

      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Your Events</p>
          <p className="mt-2 text-3xl font-bold text-slate-900">{events.length}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Total Seat Capacity</p>
          <p className="mt-2 text-3xl font-bold text-slate-900">{totalCapacity}</p>
        </div>
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <p className="text-xs font-semibold uppercase text-slate-500">Confirmed Seats Sold</p>
          <p className="mt-2 text-3xl font-bold text-emerald-700">{totalConfirmed}</p>
        </div>
      </div>

      {events.length === 0 ? (
        <EmptyState
          title="No events created yet"
          description="Publish your first workshop, tech fest, concert, or seminar."
          action={
            <Link
              to="/organiser/events/new"
              className="inline-flex items-center gap-2 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
            >
              <CalendarPlus className="h-4 w-4" />
              Create Event
            </Link>
          }
        />
      ) : (
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
              <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3.5">Event</th>
                  <th className="px-5 py-3.5">Date & Venue</th>
                  <th className="px-5 py-3.5">Capacity</th>
                  <th className="px-5 py-3.5">Available</th>
                  <th className="px-5 py-3.5">Held / Confirmed</th>
                  <th className="px-5 py-3.5 text-right">Manage</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {events.map((ev) => (
                  <tr key={ev.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-4 font-semibold text-slate-900">{ev.name}</td>
                    <td className="px-5 py-4 text-xs text-slate-600">
                      <div>{formatDateTime(ev.eventDate)}</div>
                      <div>{ev.venue}</div>
                    </td>
                    <td className="px-5 py-4 font-medium text-slate-800">{ev.capacity}</td>
                    <td className="px-5 py-4 font-semibold text-brand-700">{ev.availableSeats}</td>
                    <td className="px-5 py-4 text-xs text-slate-600">
                      {ev.activeHolds} held · {ev.confirmedBookings} confirmed
                    </td>
                    <td className="px-5 py-4 text-right">
                      <Link
                        to={`/organiser/events/${ev.id}/bookings`}
                        className="inline-flex items-center gap-1.5 rounded-lg bg-brand-50 px-3 py-1.5 text-xs font-semibold text-brand-700 hover:bg-brand-100"
                      >
                        <Users className="h-3.5 w-3.5" />
                        Bookings & Manage
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
