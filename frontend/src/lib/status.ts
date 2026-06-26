import type { BookingStatus, PaymentStatus } from '../types'

export function bookingStatusLabel(status: BookingStatus) {
  const labels: Record<BookingStatus, string> = {
    PENDING: 'Waiting for payment',
    CONFIRMED: 'Confirmed',
    CANCELLED: 'Cancelled',
    COMPLETED: 'Completed',
    NO_SHOW: 'No-show',
  }
  return labels[status]
}

export function paymentStatusLabel(status: PaymentStatus | null | undefined) {
  if (!status) return 'No invoice'
  const labels: Record<PaymentStatus, string> = {
    UNPAID: 'Unpaid invoice',
    PAID: 'Paid',
    FAILED: 'Payment failed',
    EXPIRED: 'Expired',
    REFUNDED: 'Refunded',
  }
  return labels[status]
}

export function bookingStatusTone(status: BookingStatus) {
  if (status === 'CONFIRMED' || status === 'COMPLETED') return 'green'
  if (status === 'CANCELLED' || status === 'NO_SHOW') return 'red'
  return 'yellow'
}

export function paymentStatusTone(status: PaymentStatus | null | undefined) {
  if (status === 'PAID') return 'green'
  if (status === 'FAILED' || status === 'EXPIRED') return 'red'
  if (status === 'UNPAID') return 'yellow'
  return 'neutral'
}
