import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AppLayout } from './components/AppLayout'
import { ToastProvider } from './components/Toast'
import { CustomerLayout } from './components/CustomerLayout'
import { AuthProvider } from './features/auth/AuthContext'
import { LoginPage } from './pages/LoginPage'
import { SpacesPage } from './pages/SpacesPage'
import { AvailabilityPage } from './pages/AvailabilityPage'
import { BookingsPage } from './pages/BookingsPage'
import { PaymentsPage } from './pages/PaymentsPage'
import { ProtectedRoute } from './features/auth/ProtectedRoute'
import { CustomerLandingPage } from './pages/CustomerLandingPage'
import { CustomerProtectedRoute } from './features/auth/CustomerProtectedRoute'
import { CustomerLoginPage } from './pages/CustomerLoginPage'
import { RegisterPage } from './pages/RegisterPage'
import { CustomerSpacesPage } from './pages/CustomerSpacesPage'
import { CustomerSpaceDetailPage } from './pages/CustomerSpaceDetailPage'
import { CustomerBookingsPage } from './pages/CustomerBookingsPage'
import { CustomerBookingDetailPage } from './pages/CustomerBookingDetailPage'
import { CustomerPaymentsPage } from './pages/CustomerPaymentsPage'
import { CustomerProfilePage } from './pages/CustomerProfilePage'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
})

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <ToastProvider>
        <BrowserRouter>
          <AuthProvider>
            <Routes>
              <Route path="/" element={<CustomerLandingPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/customer/login" element={<CustomerLoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route element={<CustomerLayout />}>
                <Route path="/spaces" element={<CustomerSpacesPage />} />
                <Route path="/spaces/:spaceId" element={<CustomerSpaceDetailPage />} />
                <Route element={<CustomerProtectedRoute />}>
                  <Route path="/customer/bookings" element={<CustomerBookingsPage />} />
                  <Route path="/customer/bookings/:bookingId" element={<CustomerBookingDetailPage />} />
                  <Route path="/customer/payments" element={<CustomerPaymentsPage />} />
                  <Route path="/customer/profile" element={<CustomerProfilePage />} />
                </Route>
              </Route>
              <Route element={<ProtectedRoute />}>
                <Route element={<AppLayout />}>
                  <Route path="/admin" element={<Navigate to="/admin/spaces" replace />} />
                  <Route path="/dashboard" element={<Navigate to="/admin/spaces" replace />} />
                  <Route path="/admin/spaces" element={<SpacesPage />} />
                  <Route path="/admin/spaces/:spaceId/availability" element={<AvailabilityPage />} />
                  <Route path="/admin/bookings" element={<BookingsPage />} />
                  <Route path="/admin/payments" element={<PaymentsPage />} />
                </Route>
              </Route>
              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </AuthProvider>
        </BrowserRouter>
      </ToastProvider>
    </QueryClientProvider>
  )
}
