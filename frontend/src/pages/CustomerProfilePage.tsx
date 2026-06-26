import { CalendarClock, CreditCard, LogOut, Map, UserRound } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Button } from '../components/ui'
import { useAuth } from '../features/auth/AuthContext'

const quickLinks = [
  { to: '/spaces', label: 'Browse spaces', icon: Map },
  { to: '/customer/bookings', label: 'My bookings', icon: CalendarClock },
  { to: '/customer/payments', label: 'My payments', icon: CreditCard },
]

export function CustomerProfilePage() {
  const { user, logout } = useAuth()

  return (
    <div className="grid gap-5">
      <div>
        <p className="mb-2 inline-flex rounded-full bg-lime-300 px-3 py-1 text-xs font-bold">Profile</p>
        <h1 className="text-3xl font-black">Customer profile</h1>
        <p className="mt-2 text-sm text-zinc-500">Your account information and quick links.</p>
      </div>

      <section className="grid gap-4 rounded-lg border border-zinc-200 bg-white p-5 shadow-sm md:grid-cols-[1fr_auto]">
        <div className="flex items-start gap-4">
          <div className="grid h-12 w-12 place-items-center rounded-md bg-zinc-950 text-lime-300">
            <UserRound size={22} />
          </div>
          <dl className="grid gap-3">
            <div>
              <dt className="text-xs font-bold uppercase text-zinc-500">Full name</dt>
              <dd className="mt-1 font-black">{user?.fullName}</dd>
            </div>
            <div>
              <dt className="text-xs font-bold uppercase text-zinc-500">Email</dt>
              <dd className="mt-1 font-semibold">{user?.email}</dd>
            </div>
            <div>
              <dt className="text-xs font-bold uppercase text-zinc-500">Role</dt>
              <dd className="mt-1 font-semibold">{user?.role}</dd>
            </div>
          </dl>
        </div>
        <Button variant="secondary" onClick={() => logout('/customer/login')}>
          <LogOut size={15} />
          Logout
        </Button>
      </section>

      <section className="grid gap-3 md:grid-cols-3">
        {quickLinks.map((item) => (
          <Link
            key={item.to}
            to={item.to}
            className="rounded-lg border border-zinc-200 bg-white p-5 shadow-sm transition hover:border-zinc-400"
          >
            <div className="grid h-10 w-10 place-items-center rounded-md bg-lime-300">
              <item.icon size={20} />
            </div>
            <h2 className="mt-4 font-black">{item.label}</h2>
            <p className="mt-1 text-sm text-zinc-500">Open {item.label.toLowerCase()}.</p>
          </Link>
        ))}
      </section>
    </div>
  )
}
