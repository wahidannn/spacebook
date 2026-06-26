import { useQuery } from '@tanstack/react-query'
import { CreditCard } from 'lucide-react'
import { Badge, EmptyState } from '../components/ui'
import { paymentsApi } from '../lib/api'
import { formatCurrency, formatDateTime } from '../lib/format'
import type { PaymentStatus } from '../types'

export function PaymentsPage() {
  const paymentsQuery = useQuery({
    queryKey: ['payments-today'],
    queryFn: paymentsApi.today,
  })

  return (
    <div className="grid gap-5">
      <div>
        <h1 className="text-xl font-semibold text-zinc-950">Payments today</h1>
        <p className="text-sm text-zinc-500">Monitor invoices and simulated payment outcomes for today's operations.</p>
      </div>

      <section className="overflow-hidden rounded-lg border border-zinc-200 bg-white shadow-sm">
        <div className="flex items-center gap-2 border-b border-zinc-200 px-4 py-3">
          <CreditCard size={18} />
          <h2 className="text-base font-semibold">Invoices</h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full min-w-[860px] border-collapse text-left text-sm">
            <thead className="bg-zinc-50 text-xs uppercase text-zinc-500">
              <tr>
                <th className="px-4 py-3">Invoice</th>
                <th className="px-4 py-3">Booking</th>
                <th className="px-4 py-3">Customer</th>
                <th className="px-4 py-3">Amount</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Method</th>
                <th className="px-4 py-3">Paid / Failed</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-100">
              {paymentsQuery.isLoading ? (
                <tr>
                  <td className="px-4 py-6 text-zinc-500" colSpan={7}>
                    Loading payments...
                  </td>
                </tr>
              ) : null}
              {paymentsQuery.data?.map((payment) => (
                <tr key={payment.id}>
                  <td className="px-4 py-3 font-medium text-zinc-950">{payment.invoiceNumber}</td>
                  <td className="px-4 py-3">{payment.bookingCode}</td>
                  <td className="px-4 py-3">{payment.customerName}</td>
                  <td className="px-4 py-3">{formatCurrency(payment.amount)}</td>
                  <td className="px-4 py-3">
                    <PaymentBadge status={payment.status} />
                  </td>
                  <td className="px-4 py-3">{payment.method ?? '-'}</td>
                  <td className="px-4 py-3">
                    <div>{formatDateTime(payment.paidAt)}</div>
                    <div className="text-xs text-zinc-500">{formatDateTime(payment.failedAt)}</div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {paymentsQuery.data?.length === 0 ? (
          <div className="p-4">
            <EmptyState title="No payments today" description="Payments will appear here after bookings are created." />
          </div>
        ) : null}
      </section>
    </div>
  )
}

function PaymentBadge({ status }: { status: PaymentStatus }) {
  const tone = status === 'PAID' ? 'green' : status === 'UNPAID' ? 'yellow' : status === 'FAILED' ? 'red' : 'neutral'
  return <Badge tone={tone}>{status}</Badge>
}
