import { useQuery } from '@tanstack/react-query'
import { ChevronLeft, ChevronRight, Filter } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Badge, Button, EmptyState, Field, Input, Select } from '../components/ui'
import { bookingsApi } from '../lib/api'
import { formatCurrency, formatDateTime } from '../lib/format'
import { bookingStatusLabel, bookingStatusTone, paymentStatusLabel, paymentStatusTone } from '../lib/status'
import type { BookingStatus, CustomerBookingView, PaymentStatus } from '../types'

const bookingStatuses: Array<BookingStatus | ''> = ['', 'PENDING', 'CONFIRMED', 'CANCELLED', 'COMPLETED', 'NO_SHOW']
const paymentStatuses: Array<PaymentStatus | ''> = ['', 'UNPAID', 'PAID', 'FAILED', 'EXPIRED', 'REFUNDED']
const views: CustomerBookingView[] = ['ALL', 'UPCOMING', 'PAST']

export function CustomerBookingsPage() {
  const [view, setView] = useState<CustomerBookingView>('ALL')
  const [status, setStatus] = useState<BookingStatus | ''>('')
  const [paymentStatus, setPaymentStatus] = useState<PaymentStatus | ''>('')
  const [dateFrom, setDateFrom] = useState('')
  const [dateTo, setDateTo] = useState('')
  const [page, setPage] = useState(0)
  const size = 10

  const bookingsQuery = useQuery({
    queryKey: ['customer-bookings', view, status, paymentStatus, dateFrom, dateTo, page, size],
    queryFn: () => bookingsApi.my({ view, status, paymentStatus, dateFrom, dateTo, page, size }),
  })

  const data = bookingsQuery.data

  return (
    <div className="grid gap-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="mb-2 inline-flex rounded-full bg-lime-300 px-3 py-1 text-xs font-bold">Bookings</p>
          <h1 className="text-3xl font-black">Your booking history</h1>
          <p className="mt-2 text-sm text-zinc-500">Track upcoming, past, paid, and unpaid reservations.</p>
        </div>
        <Link
          to="/spaces"
          className="inline-flex h-10 items-center justify-center rounded-md bg-zinc-950 px-4 text-sm font-bold text-white"
        >
          Book a space
        </Link>
      </div>

      <section className="rounded-lg border border-zinc-200 bg-white p-4 shadow-sm">
        <div className="mb-4 flex items-center gap-2 text-sm font-bold">
          <Filter size={16} />
          Filters
        </div>
        <div className="grid gap-3 md:grid-cols-5">
          <Field label="View">
            <Select value={view} onChange={(event) => { setView(event.target.value as CustomerBookingView); setPage(0) }}>
              {views.map((item) => <option key={item} value={item}>{item}</option>)}
            </Select>
          </Field>
          <Field label="Booking status">
            <Select value={status} onChange={(event) => { setStatus(event.target.value as BookingStatus | ''); setPage(0) }}>
              {bookingStatuses.map((item) => <option key={item || 'all'} value={item}>{item || 'ALL'}</option>)}
            </Select>
          </Field>
          <Field label="Payment status">
            <Select value={paymentStatus} onChange={(event) => { setPaymentStatus(event.target.value as PaymentStatus | ''); setPage(0) }}>
              {paymentStatuses.map((item) => <option key={item || 'all'} value={item}>{item || 'ALL'}</option>)}
            </Select>
          </Field>
          <Field label="From">
            <Input type="date" value={dateFrom} onChange={(event) => { setDateFrom(event.target.value); setPage(0) }} />
          </Field>
          <Field label="To">
            <Input type="date" value={dateTo} onChange={(event) => { setDateTo(event.target.value); setPage(0) }} />
          </Field>
        </div>
      </section>

      {bookingsQuery.isLoading ? <p className="text-sm text-zinc-500">Loading bookings...</p> : null}
      {bookingsQuery.isError ? <EmptyState title="Could not load bookings" description="Refresh the page and try again." /> : null}
      {data?.content.length === 0 ? <EmptyState title="No bookings found" description="Change filters or create a new booking." /> : null}

      <div className="grid gap-3">
        {data?.content.map((booking) => (
          <Link
            key={booking.id}
            to={`/customer/bookings/${booking.id}`}
            className="grid gap-4 rounded-lg border border-zinc-200 bg-white p-4 shadow-sm transition hover:border-zinc-400 md:grid-cols-[1.1fr_1fr_auto]"
          >
            <div>
              <p className="text-xs font-bold uppercase text-zinc-500">{booking.bookingCode}</p>
              <h2 className="mt-1 text-lg font-black">{booking.spaceName}</h2>
              <p className="mt-1 text-sm text-zinc-500">{formatDateTime(booking.startAt)} - {formatDateTime(booking.endAt)}</p>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              <Badge tone={bookingStatusTone(booking.status)}>
                {bookingStatusLabel(booking.status)}
              </Badge>
              <Badge tone={paymentStatusTone(booking.paymentStatus)}>
                {paymentStatusLabel(booking.paymentStatus)}
              </Badge>
            </div>
            <div className="text-left md:text-right">
              <p className="text-sm text-zinc-500">Total</p>
              <p className="font-black">{formatCurrency(booking.totalPrice)}</p>
            </div>
          </Link>
        ))}
      </div>

      {data ? (
        <div className="flex items-center justify-between rounded-lg border border-zinc-200 bg-white p-3 text-sm">
          <span className="text-zinc-500">
            Page {data.page + 1} of {Math.max(data.totalPages, 1)} - {data.totalElements} bookings
          </span>
          <div className="flex gap-2">
            <Button variant="secondary" disabled={data.first} onClick={() => setPage((value) => Math.max(value - 1, 0))}>
              <ChevronLeft size={15} />
              Prev
            </Button>
            <Button variant="secondary" disabled={data.last} onClick={() => setPage((value) => value + 1)}>
              Next
              <ChevronRight size={15} />
            </Button>
          </div>
        </div>
      ) : null}
    </div>
  )
}
