import { format, parseISO } from 'date-fns'

export function formatDateTime(value: string | null | undefined) {
  if (!value) return '-'
  return format(parseISO(value), 'dd MMM yyyy HH:mm')
}

export function formatTime(value: string | null | undefined) {
  if (!value) return '-'
  return format(parseISO(value), 'HH:mm')
}

export function formatCurrency(value: number | null | undefined) {
  return new Intl.NumberFormat('id-ID', {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0,
  }).format(value ?? 0)
}

export function todayInputValue() {
  return format(new Date(), 'yyyy-MM-dd')
}

export function toLocalDateTimeInput(value: Date) {
  return format(value, "yyyy-MM-dd'T'HH:mm")
}

export function fromDateTimeInput(value: string) {
  return value.length === 16 ? `${value}:00` : value
}
