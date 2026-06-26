import { Building2, CalendarClock, CreditCard, LayoutDashboard, LogOut, Menu, X } from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../features/auth/AuthContext'
import { Button } from './ui'

const navItems = [
  { to: '/admin/spaces', label: 'Spaces', icon: Building2 },
  { to: '/admin/bookings', label: 'Bookings', icon: CalendarClock },
  { to: '/admin/payments', label: 'Payments', icon: CreditCard },
]

export function AppLayout() {
  const { user, logout } = useAuth()
  const [open, setOpen] = useState(false)

  return (
    <div className="min-h-screen bg-[#f6f7f4] text-zinc-950">
      <aside
        className={`fixed inset-y-0 left-0 z-30 w-64 border-r border-zinc-200 bg-white transition-transform lg:translate-x-0 ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex h-16 items-center justify-between border-b border-zinc-200 px-5">
          <div className="flex items-center gap-2">
            <div className="grid h-9 w-9 place-items-center rounded-md bg-emerald-800 text-white">
              <LayoutDashboard size={18} />
            </div>
            <div>
              <p className="text-sm font-semibold">CoWorkly</p>
              <p className="text-xs text-zinc-500">Operations</p>
            </div>
          </div>
          <Button variant="ghost" className="h-8 px-2 lg:hidden" onClick={() => setOpen(false)}>
            <X size={16} />
          </Button>
        </div>
        <nav className="grid gap-1 p-3">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              onClick={() => setOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium ${
                  isActive ? 'bg-emerald-50 text-emerald-900' : 'text-zinc-600 hover:bg-zinc-50 hover:text-zinc-950'
                }`
              }
            >
              <item.icon size={17} />
              {item.label}
            </NavLink>
          ))}
        </nav>
      </aside>

      {open ? <div className="fixed inset-0 z-20 bg-black/20 lg:hidden" onClick={() => setOpen(false)} /> : null}

      <div className="lg:pl-64">
        <header className="sticky top-0 z-10 flex h-16 items-center justify-between border-b border-zinc-200 bg-white/95 px-4 backdrop-blur">
          <div className="flex items-center gap-3">
            <Button variant="ghost" className="h-9 px-2 lg:hidden" onClick={() => setOpen(true)}>
              <Menu size={18} />
            </Button>
            <div>
              <p className="text-sm font-semibold text-zinc-950">{user?.fullName}</p>
              <p className="text-xs text-zinc-500">{user?.role}</p>
            </div>
          </div>
          <Button variant="secondary" onClick={() => logout('/login')}>
            <LogOut size={15} />
            Logout
          </Button>
        </header>
        <main className="mx-auto max-w-7xl p-4 sm:p-6">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
