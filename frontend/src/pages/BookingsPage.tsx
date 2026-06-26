import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Eye, Search } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { useToast } from '../components/Toast'
import { Badge, Button, EmptyState, Field, Input, Modal, Select } from '../components/ui'
import { bookingsApi, getApiErrorMessage, spacesApi, type BookingFilters } from '../lib/api'
import { formatCurrency, formatDateTime } from '../lib/format'
import type { BookingResponse, BookingStatus, PaymentStatus } from '../types'

const bookingStatuses: BookingStatus[] = ['PENDING', 'CONFIRMED', 'CANCELLED', 'COMPLETED', 'NO_SHOW']
const paymentStatuses: PaymentStatus[] = ['UNPAID', 'PAID', 'FAILED', 'EXPIRED', 'REFUNDED']

export function BookingsPage() {
  const queryClient = useQueryClient()
  const { showToast } = useToast()
  const [filters, setFilters] = useState<BookingFilters>({ page: 0, size: 20 })
  const [selectedBookingId, setSelectedBookingId] = useState<string | null>(null)
  const filterForm = useForm<BookingFilters>({ defaultValues: filters })

  const spacesQuery = useQuery({
    queryKey: ['spaces'],
    queryFn: spacesApi.list,
  })

  const bookingsQuery = useQuery({
    queryKey: ['staff-bookings', filters],
    queryFn: () => bookingsApi.search(filters),
  })

  const detailQuery = useQuery({
    queryKey: ['staff-booking', selectedBookingId],
    queryFn: () => bookingsApi.detail(selectedBookingId ?? ''),
    enabled: Boolean(selectedBookingId),
  })

  const transitionMutation = useMutation({
    mutationFn: ({ id, action }: { id: string; action: 'confirm' | 'complete' | 'noShow' }) => bookingsApi[action](id),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['staff-bookings'] })
      await queryClient.invalidateQueries({ queryKey: ['staff-booking', selectedBookingId] })
      showToast('Booking updated', 'success')
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  function applyFilters(values: BookingFilters) {
    setFilters({ ...values, page: 0, size: Number(values.size || 20) })
  }

  function changePage(page: number) {
    setFilters((current) => ({ ...current, page }))
  }

  function runTransition(booking: BookingResponse, action: 'confirm' | 'complete' | 'noShow') {
    if (window.confirm(`Run ${action} for booking ${booking.bookingCode}?`)) {
      transitionMutation.mutate({ id: booking.id, action })
    }
  }

  const page = bookingsQuery.data

  return (
    <div className="grid gap-5">
      <div>
        <h1 className="text-xl font-semibold text-zinc-950">Bookings</h1>
        <p className="text-sm text-zinc-500">Search, inspect, and update customer bookings.</p>
      </div>

      <form
        className="grid gap-3 rounded-lg border border-zinc-200 bg-white p-4 shadow-sm lg:grid-cols-6"
        onSubmit={filterForm.handleSubmit(applyFilters)}
      >
        <Field label="Date">
          <Input type="date" {...filterForm.register('date')} />
        </Field>
        <Field label="Booking status">
          <Select {...filterForm.register('status')}>
            <option value="">All</option>
            {bookingStatuses.map((status) => (
              <option key={status} value={status}>
                {status}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Payment status">
          <Select {...filterForm.register('paymentStatus')}>
            <option value="">All</option>
            {paymentStatuses.map((status) => (
              <option key={status} value={status}>
                {status}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Space">
          <Select {...filterForm.register('spaceId')}>
            <option value="">All</option>
            {spacesQuery.data?.map((space) => (
              <option key={space.id} value={space.id}>
                {space.name}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Booking code">
          <Input placeholder="BK-..." {...filterForm.register('bookingCode')} />
        </Field>
        <div className="flex items-end">
          <Button type="submit" className="w-full">
            <Search size={15} />
            Search
          </Button>
        </div>
      </form>

      <section className="overflow-hidden rounded-lg border border-zinc-200 bg-white shadow-sm">
        <div className="overflow-x-auto">
          <table className="w-full min-w-[980px] border-collapse text-left text-sm">
            <thead className="bg-zinc-50 text-xs uppercase text-zinc-500">
              <tr>
                <th className="px-4 py-3">Code</th>
                <th className="px-4 py-3">Customer</th>
                <th className="px-4 py-3">Space</th>
                <th className="px-4 py-3">Schedule</th>
                <th className="px-4 py-3">Booking</th>
                <th className="px-4 py-3">Payment</th>
                <th className="px-4 py-3">Total</th>
                <th className="px-4 py-3">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-100">
              {bookingsQuery.isLoading ? (
                <tr>
                  <td className="px-4 py-6 text-zinc-500" colSpan={8}>
                    Loading bookings...
                  </td>
                </tr>
              ) : null}
              {page?.content.map((booking) => (
                <tr key={booking.id} className="align-top">
                  <td className="px-4 py-3 font-medium text-zinc-950">{booking.bookingCode}</td>
                  <td className="px-4 py-3">{booking.customerName}</td>
                  <td className="px-4 py-3">{booking.spaceName}</td>
                  <td className="px-4 py-3">
                    <div>{formatDateTime(booking.startAt)}</div>
                    <div className="text-xs text-zinc-500">{formatDateTime(booking.endAt)}</div>
                  </td>
                  <td className="px-4 py-3">
                    <StatusBadge status={booking.status} />
                  </td>
                  <td className="px-4 py-3">
                    <PaymentBadge status={booking.paymentStatus} />
                  </td>
                  <td className="px-4 py-3">{formatCurrency(booking.totalPrice)}</td>
                  <td className="px-4 py-3">
                    <div className="flex flex-wrap gap-2">
                      <Button variant="secondary" className="h-8 px-2" onClick={() => setSelectedBookingId(booking.id)}>
                        <Eye size={14} />
                        Detail
                      </Button>
                      <TransitionButtons booking={booking} onRun={runTransition} pending={transitionMutation.isPending} />
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {page?.content.length === 0 ? (
          <div className="p-4">
            <EmptyState title="No bookings found" description="Adjust filters or create sample bookings from the API." />
          </div>
        ) : null}
        <div className="flex flex-wrap items-center justify-between gap-3 border-t border-zinc-200 px-4 py-3 text-sm">
          <span className="text-zinc-500">
            Page {(page?.page ?? 0) + 1} of {page?.totalPages || 1} · {page?.totalElements ?? 0} booking(s)
          </span>
          <div className="flex gap-2">
            <Button variant="secondary" disabled={!page || page.first} onClick={() => changePage((page?.page ?? 0) - 1)}>
              Previous
            </Button>
            <Button variant="secondary" disabled={!page || page.last} onClick={() => changePage((page?.page ?? 0) + 1)}>
              Next
            </Button>
          </div>
        </div>
      </section>

      <BookingDetailModal
        booking={detailQuery.data ?? null}
        loading={detailQuery.isLoading}
        open={Boolean(selectedBookingId)}
        onClose={() => setSelectedBookingId(null)}
      />
    </div>
  )
}

function TransitionButtons({
  booking,
  onRun,
  pending,
}: {
  booking: BookingResponse
  onRun: (booking: BookingResponse, action: 'confirm' | 'complete' | 'noShow') => void
  pending: boolean
}) {
  const canConfirm = booking.status === 'PENDING' && booking.paymentStatus === 'PAID'
  const canFinish = booking.status === 'CONFIRMED'
  return (
    <>
      <Button variant="secondary" className="h-8 px-2" disabled={!canConfirm || pending} onClick={() => onRun(booking, 'confirm')}>
        Confirm
      </Button>
      <Button variant="secondary" className="h-8 px-2" disabled={!canFinish || pending} onClick={() => onRun(booking, 'complete')}>
        Complete
      </Button>
      <Button variant="secondary" className="h-8 px-2" disabled={!canFinish || pending} onClick={() => onRun(booking, 'noShow')}>
        No-show
      </Button>
    </>
  )
}

function BookingDetailModal({
  booking,
  loading,
  open,
  onClose,
}: {
  booking: BookingResponse | null
  loading: boolean
  open: boolean
  onClose: () => void
}) {
  return (
    <Modal title="Booking detail" open={open} onClose={onClose}>
      {loading ? <p className="text-sm text-zinc-500">Loading booking...</p> : null}
      {booking ? (
        <dl className="grid gap-4 text-sm sm:grid-cols-2">
          <Detail label="Booking code" value={booking.bookingCode} />
          <Detail label="Customer" value={booking.customerName} />
          <Detail label="Space" value={booking.spaceName} />
          <Detail label="Total" value={formatCurrency(booking.totalPrice)} />
          <Detail label="Start" value={formatDateTime(booking.startAt)} />
          <Detail label="End" value={formatDateTime(booking.endAt)} />
          <Detail label="Status" value={booking.status} />
          <Detail label="Payment" value={booking.paymentStatus ?? '-'} />
          <div className="sm:col-span-2">
            <Detail label="Notes" value={booking.notes ?? '-'} />
          </div>
        </dl>
      ) : null}
    </Modal>
  )
}

function Detail({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-xs uppercase text-zinc-500">{label}</dt>
      <dd className="mt-1 font-medium text-zinc-950">{value}</dd>
    </div>
  )
}

function StatusBadge({ status }: { status: BookingStatus }) {
  const tone = status === 'CONFIRMED' ? 'green' : status === 'PENDING' ? 'yellow' : status === 'CANCELLED' ? 'red' : 'neutral'
  return <Badge tone={tone}>{status}</Badge>
}

function PaymentBadge({ status }: { status: PaymentStatus | null }) {
  if (!status) return <Badge>NONE</Badge>
  const tone = status === 'PAID' ? 'green' : status === 'UNPAID' ? 'yellow' : status === 'FAILED' ? 'red' : 'neutral'
  return <Badge tone={tone}>{status}</Badge>
}
