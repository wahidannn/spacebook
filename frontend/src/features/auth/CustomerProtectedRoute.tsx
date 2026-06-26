import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from './AuthContext'

export function CustomerProtectedRoute() {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) {
    return (
      <div className="grid min-h-screen place-items-center bg-[#f7f8f3] text-sm text-zinc-600">
        Loading customer area...
      </div>
    )
  }

  if (!user) {
    return <Navigate to="/customer/login" replace state={{ from: location.pathname }} />
  }

  if (user.role !== 'CUSTOMER') {
    return <Navigate to="/login" replace />
  }

  return <Outlet />
}
