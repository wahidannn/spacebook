import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, Ban, Clock, Edit, Plus, Trash2 } from 'lucide-react'
import { useMemo, useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { Link, useParams } from 'react-router-dom'
import { z } from 'zod'
import { useToast } from '../components/Toast'
import { Badge, Button, EmptyState, Field, Input, Select } from '../components/ui'
import { useAuth } from '../features/auth/AuthContext'
import { availabilityApi, getApiErrorMessage, spacesApi } from '../lib/api'
import { formatDateTime, formatTime, fromDateTimeInput, todayInputValue, toLocalDateTimeInput } from '../lib/format'
import type { AvailabilityRuleResponse, BlockedSlotResponse } from '../types'

const ruleSchema = z.object({
  dayOfWeek: z.number().min(1).max(7),
  startTime: z.string().min(1),
  endTime: z.string().min(1),
  active: z.enum(['true', 'false']),
})

const blockedSchema = z.object({
  startAt: z.string().min(1),
  endAt: z.string().min(1),
  reason: z.string().optional(),
})

type RuleFormValues = z.infer<typeof ruleSchema>
type BlockedFormValues = z.infer<typeof blockedSchema>

export function AvailabilityPage() {
  const { spaceId = '' } = useParams()
  const { user } = useAuth()
  const isAdmin = user?.role === 'ADMIN'
  const [editingRule, setEditingRule] = useState<AvailabilityRuleResponse | null>(null)
  const queryClient = useQueryClient()
  const { showToast } = useToast()

  const dateForm = useForm<{ date: string }>({
    defaultValues: { date: todayInputValue() },
  })
  const selectedDate = useWatch({ control: dateForm.control, name: 'date' })

  const defaultBlockedValues = useMemo(() => {
    const startAt = new Date()
    const endAt = new Date(startAt)
    endAt.setHours(startAt.getHours() + 1)
    return {
      startAt: toLocalDateTimeInput(startAt),
      endAt: toLocalDateTimeInput(endAt),
      reason: '',
    }
  }, [])

  const ruleForm = useForm<RuleFormValues>({
    resolver: zodResolver(ruleSchema),
    defaultValues: defaultRuleValues(),
  })
  const blockedForm = useForm<BlockedFormValues>({
    resolver: zodResolver(blockedSchema),
    defaultValues: defaultBlockedValues,
  })

  const spaceQuery = useQuery({
    queryKey: ['space', spaceId],
    queryFn: () => spacesApi.detail(spaceId),
    enabled: Boolean(spaceId),
  })

  const availabilityQuery = useQuery({
    queryKey: ['availability', spaceId, selectedDate],
    queryFn: () => availabilityApi.get(spaceId, selectedDate),
    enabled: Boolean(spaceId && selectedDate),
  })

  const rulesQuery = useQuery({
    queryKey: ['availability-rules', spaceId],
    queryFn: () => availabilityApi.listRules(spaceId),
    enabled: Boolean(spaceId),
  })

  const blockedSlotsQuery = useQuery({
    queryKey: ['blocked-slots', spaceId, selectedDate],
    queryFn: () => availabilityApi.listBlockedSlots(spaceId, selectedDate),
    enabled: Boolean(spaceId && selectedDate),
  })

  const availableCount = useMemo(
    () => availabilityQuery.data?.slots.filter((slot) => slot.available).length ?? 0,
    [availabilityQuery.data],
  )

  const saveRule = useMutation({
    mutationFn: (values: RuleFormValues) => {
      const payload = {
        dayOfWeek: values.dayOfWeek,
        startTime: `${values.startTime}:00`,
        endTime: `${values.endTime}:00`,
        active: values.active === 'true',
      }

      return editingRule
        ? availabilityApi.updateRule(spaceId, editingRule.id, payload)
        : availabilityApi.createRule(spaceId, payload)
    },
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['availability', spaceId] })
      await queryClient.invalidateQueries({ queryKey: ['availability-rules', spaceId] })
      showToast(editingRule ? 'Availability rule updated' : 'Availability rule created', 'success')
      setEditingRule(null)
      ruleForm.reset(defaultRuleValues())
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  const deleteRule = useMutation({
    mutationFn: (ruleId: string) => availabilityApi.deleteRule(spaceId, ruleId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['availability', spaceId] })
      await queryClient.invalidateQueries({ queryKey: ['availability-rules', spaceId] })
      showToast('Availability rule deleted', 'success')
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  const createBlocked = useMutation({
    mutationFn: (values: BlockedFormValues) =>
      availabilityApi.createBlockedSlot(spaceId, {
        startAt: fromDateTimeInput(values.startAt),
        endAt: fromDateTimeInput(values.endAt),
        reason: values.reason || null,
      }),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['availability', spaceId] })
      await queryClient.invalidateQueries({ queryKey: ['blocked-slots', spaceId] })
      showToast('Blocked slot created', 'success')
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  const deleteBlocked = useMutation({
    mutationFn: (blockedSlotId: string) => availabilityApi.deleteBlockedSlot(spaceId, blockedSlotId),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['availability', spaceId] })
      await queryClient.invalidateQueries({ queryKey: ['blocked-slots', spaceId] })
      showToast('Blocked slot deleted', 'success')
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  function startEditRule(rule: AvailabilityRuleResponse) {
    setEditingRule(rule)
    ruleForm.reset({
      dayOfWeek: rule.dayOfWeek,
      startTime: rule.startTime.substring(0, 5),
      endTime: rule.endTime.substring(0, 5),
      active: rule.active ? 'true' : 'false',
    })
  }

  function cancelEditRule() {
    setEditingRule(null)
    ruleForm.reset(defaultRuleValues())
  }

  function removeRule(rule: AvailabilityRuleResponse) {
    if (window.confirm(`Delete availability rule for ${dayName(rule.dayOfWeek)}?`)) {
      deleteRule.mutate(rule.id)
    }
  }

  function removeBlockedSlot(blockedSlot: BlockedSlotResponse) {
    if (window.confirm(`Delete blocked slot ${formatDateTime(blockedSlot.startAt)}?`)) {
      deleteBlocked.mutate(blockedSlot.id)
    }
  }

  return (
    <div className="grid gap-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <Link to="/admin/spaces" className="mb-2 inline-flex items-center gap-2 text-sm font-medium text-zinc-600 hover:text-zinc-950">
            <ArrowLeft size={15} />
            Back to spaces
          </Link>
          <h1 className="text-xl font-semibold text-zinc-950">{spaceQuery.data?.name ?? 'Availability'}</h1>
          <p className="text-sm text-zinc-500">
            {availableCount} available slot{availableCount === 1 ? '' : 's'} on selected date.
          </p>
        </div>
        <form className="w-48">
          <Field label="Date">
            <Input type="date" {...dateForm.register('date')} />
          </Field>
        </form>
      </div>

      <section className="rounded-lg border border-zinc-200 bg-white p-4 shadow-sm">
        <div className="mb-4 flex items-center gap-2">
          <Clock size={18} />
          <h2 className="text-base font-semibold">Daily slots</h2>
        </div>
        {availabilityQuery.isLoading ? <p className="text-sm text-zinc-500">Loading availability...</p> : null}
        {availabilityQuery.data?.slots.length === 0 ? (
          <EmptyState title="No slots" description="Create an active rule for this weekday to generate slots." />
        ) : null}
        <div className="grid gap-2 sm:grid-cols-2 lg:grid-cols-4">
          {availabilityQuery.data?.slots.map((slot) => (
            <div key={`${slot.startAt}-${slot.endAt}`} className="flex items-center justify-between rounded-md border border-zinc-200 p-3">
              <div>
                <p className="text-sm font-medium">
                  {formatTime(slot.startAt)} - {formatTime(slot.endAt)}
                </p>
                <p className="text-xs text-zinc-500">{formatDateTime(slot.startAt)}</p>
              </div>
              <Badge tone={slot.available ? 'green' : 'red'}>{slot.available ? 'Available' : 'Blocked'}</Badge>
            </div>
          ))}
        </div>
      </section>

      <div className="grid gap-4 lg:grid-cols-2">
        {isAdmin ? (
          <section className="rounded-lg border border-zinc-200 bg-white p-4 shadow-sm">
            <div className="mb-4 flex items-center gap-2">
              <Plus size={18} />
              <h2 className="text-base font-semibold">{editingRule ? 'Edit availability rule' : 'Create availability rule'}</h2>
            </div>
            <form className="grid gap-4" onSubmit={ruleForm.handleSubmit((values) => saveRule.mutate(values))}>
              <div className="grid gap-4 sm:grid-cols-2">
                <Field label="Day of week" error={ruleForm.formState.errors.dayOfWeek?.message}>
                  <Select {...ruleForm.register('dayOfWeek', { valueAsNumber: true })}>
                    {[1, 2, 3, 4, 5, 6, 7].map((day) => (
                      <option key={day} value={day}>
                        {dayName(day)}
                      </option>
                    ))}
                  </Select>
                </Field>
                <Field label="Active">
                  <Select {...ruleForm.register('active')}>
                    <option value="true">Active</option>
                    <option value="false">Inactive</option>
                  </Select>
                </Field>
              </div>
              <div className="grid gap-4 sm:grid-cols-2">
                <Field label="Start time" error={ruleForm.formState.errors.startTime?.message}>
                  <Input type="time" {...ruleForm.register('startTime')} />
                </Field>
                <Field label="End time" error={ruleForm.formState.errors.endTime?.message}>
                  <Input type="time" {...ruleForm.register('endTime')} />
                </Field>
              </div>
              <div className="flex flex-wrap gap-2">
                <Button type="submit" disabled={saveRule.isPending}>
                  {saveRule.isPending ? 'Saving...' : editingRule ? 'Update rule' : 'Create rule'}
                </Button>
                {editingRule ? (
                  <Button type="button" variant="secondary" onClick={cancelEditRule}>
                    Cancel edit
                  </Button>
                ) : null}
              </div>
            </form>
          </section>
        ) : null}

        <section className="rounded-lg border border-zinc-200 bg-white p-4 shadow-sm">
          <div className="mb-4 flex items-center gap-2">
            <Ban size={18} />
            <h2 className="text-base font-semibold">Create blocked slot</h2>
          </div>
          <form className="grid gap-4" onSubmit={blockedForm.handleSubmit((values) => createBlocked.mutate(values))}>
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Start at" error={blockedForm.formState.errors.startAt?.message}>
                <Input type="datetime-local" {...blockedForm.register('startAt')} />
              </Field>
              <Field label="End at" error={blockedForm.formState.errors.endAt?.message}>
                <Input type="datetime-local" {...blockedForm.register('endAt')} />
              </Field>
            </div>
            <Field label="Reason" error={blockedForm.formState.errors.reason?.message}>
              <Input {...blockedForm.register('reason')} />
            </Field>
            <Button type="submit" disabled={createBlocked.isPending}>
              {createBlocked.isPending ? 'Creating...' : 'Create blocked slot'}
            </Button>
          </form>
        </section>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <section className="overflow-hidden rounded-lg border border-zinc-200 bg-white shadow-sm">
          <div className="border-b border-zinc-200 px-4 py-3">
            <h2 className="text-base font-semibold">Availability rules</h2>
            <p className="text-sm text-zinc-500">Rules are sorted by weekday and start time.</p>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full min-w-[560px] text-left text-sm">
              <thead className="bg-zinc-50 text-xs uppercase text-zinc-500">
                <tr>
                  <th className="px-4 py-3">Day</th>
                  <th className="px-4 py-3">Time</th>
                  <th className="px-4 py-3">Status</th>
                  {isAdmin ? <th className="px-4 py-3">Actions</th> : null}
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-100">
                {rulesQuery.data?.map((rule) => (
                  <tr key={rule.id}>
                    <td className="px-4 py-3 font-medium">{dayName(rule.dayOfWeek)}</td>
                    <td className="px-4 py-3">
                      {rule.startTime} - {rule.endTime}
                    </td>
                    <td className="px-4 py-3">
                      <Badge tone={rule.active ? 'green' : 'neutral'}>{rule.active ? 'Active' : 'Inactive'}</Badge>
                    </td>
                    {isAdmin ? (
                      <td className="px-4 py-3">
                        <div className="flex gap-2">
                          <Button variant="secondary" className="h-8 px-2" onClick={() => startEditRule(rule)}>
                            <Edit size={14} />
                            Edit
                          </Button>
                          <Button variant="danger" className="h-8 px-2" onClick={() => removeRule(rule)}>
                            <Trash2 size={14} />
                            Delete
                          </Button>
                        </div>
                      </td>
                    ) : null}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {rulesQuery.data?.length === 0 ? (
            <div className="p-4">
              <EmptyState title="No rules" description="Create an availability rule to generate daily slots." />
            </div>
          ) : null}
        </section>

        <section className="overflow-hidden rounded-lg border border-zinc-200 bg-white shadow-sm">
          <div className="border-b border-zinc-200 px-4 py-3">
            <h2 className="text-base font-semibold">Blocked slots</h2>
            <p className="text-sm text-zinc-500">Showing blocks that overlap the selected date.</p>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full min-w-[620px] text-left text-sm">
              <thead className="bg-zinc-50 text-xs uppercase text-zinc-500">
                <tr>
                  <th className="px-4 py-3">Start</th>
                  <th className="px-4 py-3">End</th>
                  <th className="px-4 py-3">Reason</th>
                  <th className="px-4 py-3">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-100">
                {blockedSlotsQuery.data?.map((blockedSlot) => (
                  <tr key={blockedSlot.id}>
                    <td className="px-4 py-3">{formatDateTime(blockedSlot.startAt)}</td>
                    <td className="px-4 py-3">{formatDateTime(blockedSlot.endAt)}</td>
                    <td className="px-4 py-3">{blockedSlot.reason || '-'}</td>
                    <td className="px-4 py-3">
                      <Button variant="danger" className="h-8 px-2" onClick={() => removeBlockedSlot(blockedSlot)}>
                        <Trash2 size={14} />
                        Delete
                      </Button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {blockedSlotsQuery.data?.length === 0 ? (
            <div className="p-4">
              <EmptyState title="No blocked slots" description="Blocked slots for the selected date will appear here." />
            </div>
          ) : null}
        </section>
      </div>
    </div>
  )
}

function defaultRuleValues(): RuleFormValues {
  return { dayOfWeek: 1, startTime: '08:00', endTime: '18:00', active: 'true' }
}

function dayName(dayOfWeek: number) {
  return ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'][dayOfWeek - 1] ?? `Day ${dayOfWeek}`
}
