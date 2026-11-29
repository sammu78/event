import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowLeft, CalendarPlus } from 'lucide-react';
import { eventService } from '../services/eventService';
import { extractApiError } from '../utils/formatters';
import AlertBanner from '../components/AlertBanner';

export default function CreateEventPage() {
  const navigate = useNavigate();

  const [form, setForm] = useState({
    name: '',
    description: '',
    venue: '',
    eventDateLocal: '',
    capacity: 50,
  });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const isoDate = new Date(form.eventDateLocal).toISOString();
      const created = await eventService.createEvent({
        name: form.name,
        description: form.description,
        venue: form.venue,
        eventDate: isoDate,
        capacity: Number(form.capacity),
      });
      navigate(`/organiser/events/${created.id}/bookings`);
    } catch (err) {
      setError(extractApiError(err, 'Failed to create event.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <Link
        to="/organiser/dashboard"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-brand-600"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Organiser Dashboard
      </Link>

      <div className="rounded-3xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-brand-50 text-brand-600">
            <CalendarPlus className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Create New Event</h1>
            <p className="text-sm text-slate-500">Define venue, schedule, and fixed seat capacity.</p>
          </div>
        </div>

        <div className="mt-5">
          <AlertBanner type="error" message={error} onDismiss={() => setError('')} />
        </div>

        <form onSubmit={handleSubmit} className="mt-6 space-y-5">
          <div>
            <label htmlFor="name" className="block text-sm font-medium text-slate-700">
              Event Name
            </label>
            <input
              id="name"
              type="text"
              required
              minLength={3}
              maxLength={200}
              value={form.name}
              onChange={(e) => setForm({ ...form, name: e.target.value })}
              placeholder="Cloud & Distributed Systems Workshop"
              className="mt-1 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            />
          </div>

          <div>
            <label htmlFor="description" className="block text-sm font-medium text-slate-700">
              Description
            </label>
            <textarea
              id="description"
              rows={4}
              required
              minLength={10}
              value={form.description}
              onChange={(e) => setForm({ ...form, description: e.target.value })}
              placeholder="Describe the agenda, speakers, and what attendees will learn..."
              className="mt-1 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="venue" className="block text-sm font-medium text-slate-700">
                Venue
              </label>
              <input
                id="venue"
                type="text"
                required
                minLength={2}
                value={form.venue}
                onChange={(e) => setForm({ ...form, venue: e.target.value })}
                placeholder="Main Auditorium, Block B"
                className="mt-1 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
              />
            </div>

            <div>
              <label htmlFor="capacity" className="block text-sm font-medium text-slate-700">
                Seat Capacity
              </label>
              <input
                id="capacity"
                type="number"
                required
                min={1}
                max={1000000}
                value={form.capacity}
                onChange={(e) => setForm({ ...form, capacity: e.target.value })}
                className="mt-1 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
              />
            </div>
          </div>

          <div>
            <label htmlFor="eventDate" className="block text-sm font-medium text-slate-700">
              Date & Time
            </label>
            <input
              id="eventDate"
              type="datetime-local"
              required
              value={form.eventDateLocal}
              onChange={(e) => setForm({ ...form, eventDateLocal: e.target.value })}
              className="mt-1 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-brand-500 focus:outline-none focus:ring-2 focus:ring-brand-500/20"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-xl bg-brand-600 px-5 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:opacity-60"
          >
            {submitting ? 'Publishing Event...' : 'Publish Event'}
          </button>
        </form>
      </div>
    </div>
  );
}
