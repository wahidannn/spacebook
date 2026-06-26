import { CalendarClock, CreditCard, Home, LogOut, Menu, UserRound, X, Zap } from 'lucide-react'
import { useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../features/auth/AuthContext'
import { Button } from './ui'

const navItems = [
  { to: '/spaces', label: 'Spaces', icon: Home },
  { to: '/customer/bookings', label: 'Bookings', icon: CalendarClock },
  { to: '/customer/payments', label: 'Payments', icon: CreditCard },
  { to: '/customer/profile', label: 'Profile', icon: UserRound },
]

export function CustomerLayout() {
  const { user, logout } = useAuth()
  const [open, setOpen] = useState(false)

  return (
    <div className="min-h-screen bg-[#f7f8f3] text-zinc-950">
      <header className="sticky top-0 z-30 border-b border-zinc-200 bg-[#f7f8f3]/90 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
          <Link to="/" className="flex items-center gap-2 text-sm font-black">
            <span className="grid h-8 w-8 place-items-center rounded-md bg-zinc-950 text-lime-300">
              <Zap size={17} />
            </span>
            CoWorkly
          </Link>
          <nav className="hidden items-center gap-1 md:flex">
            {navItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) =>
                  `inline-flex h-9 items-center gap-2 rounded-md px-3 text-sm font-semibold transition ${
                    isActive ? 'bg-zinc-950 text-white' : 'text-zinc-600 hover:bg-white hover:text-zinc-950'
                  }`
                }
              >
                <item.icon size={16} />
                {item.label}
              </NavLink>
            ))}
          </nav>
          <div className="hidden items-center gap-3 md:flex">
            {user ? (
              <>
                <div className="flex items-center gap-2 text-sm text-zinc-600">
                  <UserRound size={16} />
                  <span className="max-w-36 truncate">{user.fullName}</span>
                </div>
                <Button variant="secondary" onClick={() => logout('/customer/login')}>
                  <LogOut size={15} />
                  Logout
                </Button>
              </>
            ) : (
              <Link
                to="/customer/login"
                className="inline-flex h-9 items-center justify-center rounded-md bg-zinc-950 px-4 text-sm font-bold text-white"
              >
                Login
              </Link>
            )}
          </div>
          <Button variant="ghost" className="h-9 px-2 md:hidden" onClick={() => setOpen((value) => !value)}>
            {open ? <X size={18} /> : <Menu size={18} />}
          </Button>
        </div>
        {open ? (
          <div className="border-t border-zinc-200 bg-white p-3 md:hidden">
            <nav className="grid gap-1">
              {navItems.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  onClick={() => setOpen(false)}
                  className={({ isActive }) =>
                    `flex items-center gap-2 rounded-md px-3 py-2 text-sm font-semibold ${
                      isActive ? 'bg-zinc-950 text-white' : 'text-zinc-600'
                    }`
                  }
                >
                  <item.icon size={16} />
                  {item.label}
                </NavLink>
              ))}
              {user ? (
                <Button variant="secondary" onClick={() => logout('/customer/login')} className="mt-2">
                  <LogOut size={15} />
                  Logout
                </Button>
              ) : (
                <Link
                  to="/customer/login"
                  className="mt-2 inline-flex h-9 items-center justify-center rounded-md bg-zinc-950 px-4 text-sm font-bold text-white"
                >
                  Login
                </Link>
              )}
            </nav>
          </div>
        ) : null}
      </header>
      <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6">
        <Outlet />
      </main>
    </div>
  )
}
