import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, Ban, CheckCircle2, CreditCard, XCircle } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { useToast } from '../components/Toast'
import { Badge, Button, EmptyState } from '../components/ui'
import { bookingsApi, getApiErrorMessage, paymentsApi } from '../lib/api'
import { formatCurrency, formatDateTime } from '../lib/format'
import { bookingStatusLabel, bookingStatusTone, paymentStatusLabel, paymentStatusTone } from '../lib/status'

export function CustomerBookingDetailPage() {
  const { bookingId = '' } = useParams()
  const queryClient = useQueryClient()
  const { showToast } = useToast()

  const bookingQuery = useQuery({
    queryKey: ['customer-booking', bookingId],
    queryFn: () => bookingsApi.myDetail(bookingId),
    enabled: Boolean(bookingId),
  })

  const paymentQuery = useQuery({
    queryKey: ['booking-payment', bookingId],
    queryFn: () => paymentsApi.forBooking(bookingId),
    enabled: Boolean(bookingId),
  })

  const invalidate = async () => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['customer-booking', bookingId] }),
      queryClient.invalidateQueries({ queryKey: ['booking-payment', bookingId] }),
      queryClient.invalidateQueries({ queryKey: ['customer-bookings'] }),
      queryClient.invalidateQueries({ queryKey: ['customer-payments'] }),
    ])
  }

  const cancelMutation = useMutation({
    mutationFn: () => bookingsApi.cancelMine(bookingId),
    onSuccess: async () => {
      await invalidate()
      showToast('Booking cancelled', 'success')
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  const paySuccessMutation = useMutation({
    mutationFn: (paymentId: string) => paymentsApi.simulateSuccess(paymentId),
    onSuccess: async () => {
      await invalidate()
      if (bookingQuery.data) {
        await queryClient.invalidateQueries({ queryKey: ['availability', bookingQuery.data.spaceId] })
      }
      showToast('Payment completed. Booking confirmed.', 'success')
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  const payFailedMutation = useMutation({
    mutationFn: (paymentId: string) => paymentsApi.simulateFailed(paymentId),
    onSuccess: async () => {
      await invalidate()
      showToast('Payment marked as failed', 'success')
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  const booking = bookingQuery.data
  const payment = paymentQuery.data
  const canCancel = booking?.status === 'PENDING' || booking?.status === 'CONFIRMED'
  const canSimulatePayment = payment?.status === 'UNPAID' || payment?.status === 'FAILED'

  return (
    <div className="grid gap-5">
      <Link to="/customer/bookings" className="inline-flex items-center gap-2 text-sm font-semibold text-zinc-600 hover:text-zinc-950">
        <ArrowLeft size={15} />
        Back to bookings
      </Link>

      {bookingQuery.isLoading ? <p className="text-sm text-zinc-500">Loading booking...</p> : null}
      {bookingQuery.isError ? <EmptyState title="Booking not found" description="This booking may not belong to your account." /> : null}

      {booking ? (
        <section className="grid gap-4 lg:grid-cols-[1fr_380px]">
          <article className="rounded-lg border border-zinc-200 bg-white p-5 shadow-sm">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <p className="text-xs font-bold uppercase text-zinc-500">{booking.bookingCode}</p>
                <h1 className="mt-1 text-3xl font-black">{booking.spaceName}</h1>
                <p className="mt-2 text-sm text-zinc-500">Booked for {booking.customerName}</p>
              </div>
              <div className="flex flex-wrap gap-2">
                <Badge tone={bookingStatusTone(booking.status)}>
                  {bookingStatusLabel(booking.status)}
                </Badge>
                <Badge tone={paymentStatusTone(booking.paymentStatus)}>
                  {paymentStatusLabel(booking.paymentStatus)}
                </Badge>
              </div>
            </div>
            <BookingCallout bookingStatus={booking.status} paymentStatus={booking.paymentStatus} />
            <dl className="mt-6 grid gap-4 sm:grid-cols-2">
              <Info label="Start" value={formatDateTime(booking.startAt)} />
              <Info label="End" value={formatDateTime(booking.endAt)} />
              <Info label="Total price" value={formatCurrency(booking.totalPrice)} />
              <Info label="Created" value={formatDateTime(booking.createdAt)} />
              <Info label="Cancelled" value={formatDateTime(booking.cancelledAt)} />
              <Info label="Notes" value={booking.notes || '-'} />
            </dl>
            {canCancel ? (
              <Button
                variant="danger"
                className="mt-6"
                disabled={cancelMutation.isPending}
                onClick={() => {
                  if (window.confirm('Cancel this booking?')) cancelMutation.mutate()
                }}
              >
                <Ban size={16} />
                {cancelMutation.isPending ? 'Cancelling...' : 'Cancel booking'}
              </Button>
            ) : null}
          </article>

          <aside className="rounded-lg border border-zinc-200 bg-white p-5 shadow-sm">
            <h2 className="flex items-center gap-2 text-xl font-black">
              <CreditCard size={19} />
              Invoice
            </h2>
            {paymentQuery.isLoading ? <p className="mt-4 text-sm text-zinc-500">Loading payment...</p> : null}
            {paymentQuery.isError ? <EmptyState title="Payment not found" description="Invoice data is not available." /> : null}
            {payment ? (
              <div className="mt-5 grid gap-4">
                <Info label="Invoice number" value={payment.invoiceNumber} />
                <Info label="Amount" value={formatCurrency(payment.amount)} />
                <Info label="Status" value={paymentStatusLabel(payment.status)} />
                <Info label="Method" value={payment.method || '-'} />
                <Info label="Paid at" value={formatDateTime(payment.paidAt)} />
                <Info label="Failed at" value={formatDateTime(payment.failedAt)} />
                {canSimulatePayment ? (
                  <div className="grid gap-2 pt-2">
                    <Button
                      className="bg-zinc-950 hover:bg-zinc-800"
                      disabled={paySuccessMutation.isPending}
                      onClick={() => {
                        if (window.confirm('Simulate successful payment?')) paySuccessMutation.mutate(payment.id)
                      }}
                    >
                      <CheckCircle2 size={16} />
                      Simulate success
                    </Button>
                    <Button
                      variant="secondary"
                      disabled={payFailedMutation.isPending}
                      onClick={() => {
                        if (window.confirm('Simulate failed payment?')) payFailedMutation.mutate(payment.id)
                      }}
                    >
                      <XCircle size={16} />
                      Simulate failed
                    </Button>
                  </div>
                ) : null}
              </div>
            ) : null}
          </aside>
        </section>
      ) : null}
    </div>
  )
}

function Info({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-md bg-[#f7f8f3] p-3">
      <dt className="text-xs font-bold uppercase text-zinc-500">{label}</dt>
      <dd className="mt-1 break-words text-sm font-semibold text-zinc-950">{value}</dd>
    </div>
  )
}

function BookingCallout({
  bookingStatus,
  paymentStatus,
}: {
  bookingStatus: 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED' | 'NO_SHOW'
  paymentStatus: 'UNPAID' | 'PAID' | 'FAILED' | 'EXPIRED' | 'REFUNDED' | null
}) {
  if (bookingStatus === 'CANCELLED') {
    return <div className="mt-5 rounded-md bg-red-50 p-4 text-sm font-semibold text-red-800">This booking was cancelled.</div>
  }
  if (paymentStatus === 'PAID' || bookingStatus === 'CONFIRMED') {
    return <div className="mt-5 rounded-md bg-emerald-50 p-4 text-sm font-semibold text-emerald-800">Your booking is confirmed.</div>
  }
  if (paymentStatus === 'UNPAID' || bookingStatus === 'PENDING') {
    return <div className="mt-5 rounded-md bg-amber-50 p-4 text-sm font-semibold text-amber-800">Pay this invoice to confirm your booking.</div>
  }
  return null
}
