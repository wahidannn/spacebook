import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { addHours, differenceInHours, format, parseISO } from 'date-fns'
import { ArrowLeft, CalendarClock, Check, Users } from 'lucide-react'
import { useMemo, useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { z } from 'zod'
import { useToast } from '../components/Toast'
import { Badge, Button, EmptyState, Field, Input, Select, Textarea } from '../components/ui'
import { useAuth } from '../features/auth/AuthContext'
import { availabilityApi, bookingsApi, getApiErrorMessage, spacesApi } from '../lib/api'
import { formatCurrency, formatDateTime, todayInputValue } from '../lib/format'
import type { AvailabilitySlotResponse, SpaceType } from '../types'

const fallbackImage =
  'https://images.unsplash.com/photo-1497366754035-f200968a6e72?auto=format&fit=crop&w=1200&q=80'

const typeLabels: Record<SpaceType, string> = {
  MEETING_ROOM: 'Meeting room',
  HOT_DESK: 'Hot desk',
  PRIVATE_OFFICE: 'Private office',
  EVENT_SPACE: 'Event space',
  STUDIO_ROOM: 'Studio room',
  PODCAST_ROOM: 'Podcast room',
}

const bookingSchema = z.object({
  endAt: z.string().min(1, 'End time is required'),
  notes: z.string().optional(),
})

type BookingValues = z.infer<typeof bookingSchema>

export function CustomerSpaceDetailPage() {
  const { spaceId = '' } = useParams()
  const { user } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { showToast } = useToast()
  const [date, setDate] = useState(todayInputValue())
  const [selectedSlot, setSelectedSlot] = useState<AvailabilitySlotResponse | null>(null)

  const spaceQuery = useQuery({
    queryKey: ['space', spaceId],
    queryFn: () => spacesApi.detail(spaceId),
    enabled: Boolean(spaceId),
  })

  const availabilityQuery = useQuery({
    queryKey: ['availability', spaceId, date],
    queryFn: () => availabilityApi.get(spaceId, date),
    enabled: Boolean(spaceId && date),
  })

  const availableSlots = useMemo(
    () => availabilityQuery.data?.slots.filter((slot) => slot.available) ?? [],
    [availabilityQuery.data?.slots],
  )
  const endOptions = useMemo(() => buildEndOptions(selectedSlot, availableSlots), [selectedSlot, availableSlots])

  const {
    register,
    handleSubmit,
    control,
    reset,
    formState: { errors },
  } = useForm<BookingValues>({
    resolver: zodResolver(bookingSchema),
    defaultValues: { endAt: '', notes: '' },
  })

  const selectedEndAt = useWatch({ control, name: 'endAt' })
  const selectedDurationHours = selectedSlot && selectedEndAt
    ? Math.max(differenceInHours(parseISO(selectedEndAt), parseISO(selectedSlot.startAt)), 0)
    : 0
  const estimatedTotal = selectedDurationHours * (spaceQuery.data?.pricePerHour ?? 0)

  const createMutation = useMutation({
    mutationFn: (values: BookingValues) => {
      if (!selectedSlot) throw new Error('Select a start slot first')
      return bookingsApi.create({
        spaceId,
        startAt: selectedSlot.startAt,
        endAt: values.endAt,
        notes: values.notes || null,
      })
    },
    onSuccess: async (booking) => {
      await Promise.all([
        queryClient.invalidateQueries({ queryKey: ['availability', spaceId, date] }),
        queryClient.invalidateQueries({ queryKey: ['customer-bookings'] }),
        queryClient.invalidateQueries({ queryKey: ['customer-payments'] }),
      ])
      showToast('Booking created. Invoice is ready.', 'success')
      navigate(`/customer/bookings/${booking.id}`)
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  function selectSlot(slot: AvailabilitySlotResponse) {
    if (!user || user.role !== 'CUSTOMER') {
      navigate('/customer/login', { state: { from: `/spaces/${spaceId}` } })
      return
    }
    setSelectedSlot(slot)
    reset({ endAt: slot.endAt, notes: '' })
  }

  return (
    <div className="grid gap-6">
      <Link to="/spaces" className="inline-flex items-center gap-2 text-sm font-semibold text-zinc-600 hover:text-zinc-950">
        <ArrowLeft size={15} />
        Back to spaces
      </Link>

      {spaceQuery.isLoading ? <p className="text-sm text-zinc-500">Loading space...</p> : null}
      {spaceQuery.isError ? <EmptyState title="Space not found" description="The space may be inactive or unavailable." /> : null}

      {spaceQuery.data ? (
        <>
          <section className="grid overflow-hidden rounded-lg border border-zinc-200 bg-white shadow-sm lg:grid-cols-[1.05fr_.95fr]">
            <div className="min-h-80 bg-zinc-200">
              <img src={spaceQuery.data.imageUrl || fallbackImage} alt="" className="h-full w-full object-cover" />
            </div>
            <div className="grid content-between gap-6 p-6">
              <div>
                <Badge tone="blue">{typeLabels[spaceQuery.data.type]}</Badge>
                <h1 className="mt-4 text-4xl font-black leading-none">{spaceQuery.data.name}</h1>
                <p className="mt-4 leading-7 text-zinc-600">{spaceQuery.data.description || 'No description'}</p>
              </div>
              <div className="grid gap-3 sm:grid-cols-2">
                <div className="rounded-lg bg-[#f7f8f3] p-4">
                  <p className="text-sm text-zinc-500">Capacity</p>
                  <p className="mt-1 flex items-center gap-2 text-xl font-black">
                    <Users size={18} />
                    {spaceQuery.data.capacity} seats
                  </p>
                </div>
                <div className="rounded-lg bg-lime-300 p-4">
                  <p className="text-sm text-lime-950">Price</p>
                  <p className="mt-1 text-xl font-black">{formatCurrency(spaceQuery.data.pricePerHour)}/hour</p>
                </div>
              </div>
            </div>
          </section>

          <section className="grid gap-4 lg:grid-cols-[1fr_360px]">
            <div className="rounded-lg border border-zinc-200 bg-white p-5 shadow-sm">
              <div className="mb-5 flex flex-wrap items-end justify-between gap-3">
                <div>
                  <h2 className="text-xl font-black">Availability</h2>
                  <p className="text-sm text-zinc-500">Select a start hour. Bookings use whole-hour slots.</p>
                </div>
                <Field label="Date">
                  <Input
                    type="date"
                    min={todayInputValue()}
                    value={date}
                    onChange={(event) => {
                      setDate(event.target.value)
                      setSelectedSlot(null)
                    }}
                    className="w-44"
                  />
                </Field>
              </div>
              {availabilityQuery.isLoading ? <p className="text-sm text-zinc-500">Loading slots...</p> : null}
              {availabilityQuery.isError ? <EmptyState title="Could not load availability" description="Try another date." /> : null}
              {availabilityQuery.data?.slots.length === 0 ? (
                <EmptyState title="No schedule for this date" description="Pick another date or contact staff." />
              ) : null}
              <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
                {availabilityQuery.data?.slots.map((slot) => {
                  const selected = selectedSlot?.startAt === slot.startAt
                  return (
                    <button
                      key={slot.startAt}
                      type="button"
                      disabled={!slot.available}
                      onClick={() => selectSlot(slot)}
                      className={`rounded-md border px-3 py-3 text-left text-sm transition ${
                        selected
                          ? 'border-zinc-950 bg-zinc-950 text-white'
                          : slot.available
                            ? 'border-zinc-200 bg-white hover:border-zinc-950'
                            : 'border-zinc-100 bg-zinc-100 text-zinc-400'
                      }`}
                    >
                      <span className="font-bold">
                        {format(parseISO(slot.startAt), 'HH:mm')} - {format(parseISO(slot.endAt), 'HH:mm')}
                      </span>
                      <span className="mt-1 block text-xs">
                        {slot.available ? 'Available' : 'Unavailable - already booked or blocked'}
                      </span>
                    </button>
                  )
                })}
              </div>
            </div>

            <aside className="rounded-lg border border-zinc-200 bg-white p-5 shadow-sm">
              <h2 className="flex items-center gap-2 text-xl font-black">
                <CalendarClock size={19} />
                Booking
              </h2>
              {!user || user.role !== 'CUSTOMER' ? (
                <div className="mt-5 rounded-md bg-[#f7f8f3] p-4 text-sm text-zinc-600">
                  Login as customer to reserve a slot.
                  <Link to="/customer/login" state={{ from: `/spaces/${spaceId}` }} className="mt-3 inline-flex font-bold text-zinc-950 underline">
                    Sign in
                  </Link>
                </div>
              ) : selectedSlot ? (
                <form className="mt-5 grid gap-4" onSubmit={handleSubmit((values) => createMutation.mutate(values))}>
                  <div className="rounded-md bg-[#f7f8f3] p-3 text-sm">
                    <p className="text-zinc-500">Start</p>
                    <p className="font-bold">{formatDateTime(selectedSlot.startAt)}</p>
                  </div>
                  {endOptions.length === 0 ? (
                    <div className="rounded-md bg-amber-50 p-3 text-sm font-semibold text-amber-800">
                      No continuous end time is available from this slot. Choose another start time.
                    </div>
                  ) : null}
                  <Field label="End time" error={errors.endAt?.message}>
                    <Select {...register('endAt')} disabled={endOptions.length === 0}>
                      {endOptions.map((slot) => (
                        <option key={slot.value} value={slot.value}>
                          {slot.label}
                        </option>
                      ))}
                    </Select>
                  </Field>
                  <div className="grid gap-2 rounded-md border border-zinc-200 bg-white p-3 text-sm">
                    <SummaryRow label="Selected start" value={formatDateTime(selectedSlot.startAt)} />
                    <SummaryRow label="Selected end" value={selectedEndAt ? formatDateTime(selectedEndAt) : '-'} />
                    <SummaryRow label="Duration" value={selectedDurationHours ? `${selectedDurationHours} hour${selectedDurationHours > 1 ? 's' : ''}` : '-'} />
                    <SummaryRow label="Price per hour" value={formatCurrency(spaceQuery.data.pricePerHour)} />
                    <div className="mt-2 flex items-center justify-between border-t border-zinc-200 pt-3 font-black">
                      <span>Estimated total</span>
                      <span>{formatCurrency(estimatedTotal)}</span>
                    </div>
                  </div>
                  <Field label="Notes" error={errors.notes?.message}>
                    <Textarea placeholder="Optional notes for staff" {...register('notes')} />
                  </Field>
                  <Button type="submit" disabled={createMutation.isPending || endOptions.length === 0} className="bg-zinc-950 hover:bg-zinc-800">
                    <Check size={16} />
                    {createMutation.isPending ? 'Creating...' : 'Create booking'}
                  </Button>
                </form>
              ) : (
                <p className="mt-5 text-sm text-zinc-500">Choose an available start slot to continue.</p>
              )}
            </aside>
          </section>
        </>
      ) : null}
    </div>
  )
}

function SummaryRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-center justify-between gap-3">
      <span className="text-zinc-500">{label}</span>
      <span className="text-right font-semibold text-zinc-950">{value}</span>
    </div>
  )
}

function buildEndOptions(selectedSlot: AvailabilitySlotResponse | null, availableSlots: AvailabilitySlotResponse[]) {
  if (!selectedSlot) return []
  const selectedStart = parseISO(selectedSlot.startAt).getTime()
  const availableStarts = new Set(availableSlots.map((slot) => slot.startAt))
  const options: Array<{ value: string; label: string }> = []

  for (let duration = 1; duration <= 8; duration += 1) {
    const slotStart = format(addHours(parseISO(selectedSlot.startAt), duration - 1), "yyyy-MM-dd'T'HH:mm:ss")
    if (duration > 1 && !availableStarts.has(slotStart)) break
    const endDate = addHours(parseISO(selectedSlot.startAt), duration)
    const endValue = format(endDate, "yyyy-MM-dd'T'HH:mm:ss")
    const isAfterStart = endDate.getTime() > selectedStart
    if (!isAfterStart) break
    options.push({ value: endValue, label: `${format(endDate, 'HH:mm')} (${duration} hour${duration > 1 ? 's' : ''})` })
  }

  return options
}
