import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import AppLayout from './layouts/AppLayout';
import ProtectedRoute from './components/ProtectedRoute';
import LandingPage from './pages/LandingPage';
import RegisterPage from './pages/RegisterPage';
import LoginPage from './pages/LoginPage';
import UserDashboardPage from './pages/UserDashboardPage';
import BrowseEventsPage from './pages/BrowseEventsPage';
import EventDetailsPage from './pages/EventDetailsPage';
import HoldConfirmationPage from './pages/HoldConfirmationPage';
import MyBookingsPage from './pages/MyBookingsPage';
import OrganiserDashboardPage from './pages/OrganiserDashboardPage';
import CreateEventPage from './pages/CreateEventPage';
import EventBookingsManagementPage from './pages/EventBookingsManagementPage';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppLayout>
          <Routes>
            <Route path="/" element={<LandingPage />} />
            <Route path="/register" element={<RegisterPage />} />
            <Route path="/login" element={<LoginPage />} />

            <Route
              path="/dashboard"
              element={
                <ProtectedRoute allowedRoles={['USER']}>
                  <UserDashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/events"
              element={
                <ProtectedRoute allowedRoles={['USER', 'ORGANISER']}>
                  <BrowseEventsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/events/:id"
              element={
                <ProtectedRoute allowedRoles={['USER', 'ORGANISER']}>
                  <EventDetailsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/holds/:id"
              element={
                <ProtectedRoute allowedRoles={['USER']}>
                  <HoldConfirmationPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/my-bookings"
              element={
                <ProtectedRoute allowedRoles={['USER']}>
                  <MyBookingsPage />
                </ProtectedRoute>
              }
            />

            <Route
              path="/organiser/dashboard"
              element={
                <ProtectedRoute allowedRoles={['ORGANISER']}>
                  <OrganiserDashboardPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/organiser/events/new"
              element={
                <ProtectedRoute allowedRoles={['ORGANISER']}>
                  <CreateEventPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/organiser/events/:id/bookings"
              element={
                <ProtectedRoute allowedRoles={['ORGANISER']}>
                  <EventBookingsManagementPage />
                </ProtectedRoute>
              }
            />

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </AppLayout>
      </BrowserRouter>
    </AuthProvider>
  );
}
