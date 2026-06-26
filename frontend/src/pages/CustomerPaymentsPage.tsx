import { useQuery } from '@tanstack/react-query'
import { CreditCard } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Badge, EmptyState } from '../components/ui'
import { paymentsApi } from '../lib/api'
import { formatCurrency, formatDateTime } from '../lib/format'
import { paymentStatusLabel, paymentStatusTone } from '../lib/status'

export function CustomerPaymentsPage() {
  const paymentsQuery = useQuery({
    queryKey: ['customer-payments'],
    queryFn: paymentsApi.my,
  })

  return (
    <div className="grid gap-5">
      <div>
        <p className="mb-2 inline-flex rounded-full bg-lime-300 px-3 py-1 text-xs font-bold">Payments</p>
        <h1 className="text-3xl font-black">Your invoices</h1>
        <p className="mt-2 text-sm text-zinc-500">Review payment status for your bookings.</p>
      </div>

      {paymentsQuery.isLoading ? <p className="text-sm text-zinc-500">Loading payments...</p> : null}
      {paymentsQuery.isError ? <EmptyState title="Could not load payments" description="Refresh the page and try again." /> : null}
      {paymentsQuery.data?.length === 0 ? <EmptyState title="No invoices yet" description="Create a booking to generate an invoice." /> : null}

      <div className="grid gap-3">
        {paymentsQuery.data?.map((payment) => (
          <Link
            key={payment.id}
            to={`/customer/bookings/${payment.bookingId}`}
            className="grid gap-4 rounded-lg border border-zinc-200 bg-white p-4 shadow-sm transition hover:border-zinc-400 md:grid-cols-[1fr_1fr_auto]"
          >
            <div>
              <p className="text-xs font-bold uppercase text-zinc-500">{payment.invoiceNumber}</p>
              <h2 className="mt-1 flex items-center gap-2 text-lg font-black">
                <CreditCard size={18} />
                {payment.bookingCode}
              </h2>
              <p className="mt-1 text-sm text-zinc-500">Customer: {payment.customerName}</p>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              <Badge tone={paymentStatusTone(payment.status)}>
                {paymentStatusLabel(payment.status)}
              </Badge>
              <Badge tone="blue">{payment.method || 'NO_METHOD'}</Badge>
            </div>
            <div className="text-left md:text-right">
              <p className="text-sm text-zinc-500">Amount</p>
              <p className="font-black">{formatCurrency(payment.amount)}</p>
              <p className="mt-1 text-xs text-zinc-500">{formatDateTime(payment.createdAt)}</p>
            </div>
          </Link>
        ))}
      </div>
    </div>
  )
}
