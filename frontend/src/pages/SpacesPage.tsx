import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarDays, Edit, Plus, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router-dom'
import { z } from 'zod'
import { useToast } from '../components/Toast'
import { Badge, Button, EmptyState, Field, Input, Modal, Select, Textarea } from '../components/ui'
import { useAuth } from '../features/auth/AuthContext'
import { getApiErrorMessage, spacesApi } from '../lib/api'
import { formatCurrency } from '../lib/format'
import type { SpaceRequest, SpaceResponse, SpaceStatus, SpaceType } from '../types'

const spaceTypes: SpaceType[] = [
  'MEETING_ROOM',
  'HOT_DESK',
  'PRIVATE_OFFICE',
  'EVENT_SPACE',
  'STUDIO_ROOM',
  'PODCAST_ROOM',
]

const spaceSchema = z.object({
  name: z.string().min(1, 'Name is required'),
  type: z.enum(spaceTypes),
  description: z.string().optional(),
  capacity: z.number().min(1, 'Capacity must be at least 1'),
  pricePerHour: z.number().min(0, 'Price must be at least 0'),
  imageUrl: z.string().optional(),
  status: z.enum(['ACTIVE', 'INACTIVE']),
})

type SpaceFormValues = z.infer<typeof spaceSchema>

export function SpacesPage() {
  const { user } = useAuth()
  const isAdmin = user?.role === 'ADMIN'
  const queryClient = useQueryClient()
  const { showToast } = useToast()
  const [editingSpace, setEditingSpace] = useState<SpaceResponse | null>(null)
  const [modalOpen, setModalOpen] = useState(false)

  const spacesQuery = useQuery({
    queryKey: ['spaces'],
    queryFn: spacesApi.list,
  })

  const saveMutation = useMutation({
    mutationFn: (payload: SpaceRequest) =>
      editingSpace ? spacesApi.update(editingSpace.id, payload) : spacesApi.create(payload),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['spaces'] })
      showToast(editingSpace ? 'Space updated' : 'Space created', 'success')
      setModalOpen(false)
      setEditingSpace(null)
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  const deleteMutation = useMutation({
    mutationFn: spacesApi.remove,
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['spaces'] })
      showToast('Space set to inactive', 'success')
    },
    onError: (error) => showToast(getApiErrorMessage(error), 'error'),
  })

  function openCreate() {
    setEditingSpace(null)
    setModalOpen(true)
  }

  function openEdit(space: SpaceResponse) {
    setEditingSpace(space)
    setModalOpen(true)
  }

  function removeSpace(space: SpaceResponse) {
    if (window.confirm(`Set ${space.name} as inactive?`)) {
      deleteMutation.mutate(space.id)
    }
  }

  return (
    <div className="grid gap-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold text-zinc-950">Spaces</h1>
          <p className="text-sm text-zinc-500">Manage coworking inventory and availability entry points.</p>
        </div>
        {isAdmin ? (
          <Button onClick={openCreate}>
            <Plus size={16} />
            New space
          </Button>
        ) : null}
      </div>

      {spacesQuery.isLoading ? <p className="text-sm text-zinc-500">Loading spaces...</p> : null}
      {spacesQuery.isError ? <EmptyState title="Could not load spaces" description="Check backend availability and try again." /> : null}

      {spacesQuery.data?.length === 0 ? (
        <EmptyState title="No active spaces" description="Create a space to start configuring availability." />
      ) : null}

      <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
        {spacesQuery.data?.map((space) => (
          <article key={space.id} className="rounded-lg border border-zinc-200 bg-white p-4 shadow-sm">
            <div className="flex items-start justify-between gap-3">
              <div>
                <h2 className="text-base font-semibold text-zinc-950">{space.name}</h2>
                <p className="mt-1 text-sm text-zinc-500">{space.description || 'No description'}</p>
              </div>
              <Badge tone={space.status === 'ACTIVE' ? 'green' : 'neutral'}>{space.status}</Badge>
            </div>
            <dl className="mt-4 grid grid-cols-2 gap-3 text-sm">
              <div>
                <dt className="text-zinc-500">Type</dt>
                <dd className="font-medium text-zinc-900">{space.type}</dd>
              </div>
              <div>
                <dt className="text-zinc-500">Capacity</dt>
                <dd className="font-medium text-zinc-900">{space.capacity}</dd>
              </div>
              <div className="col-span-2">
                <dt className="text-zinc-500">Price/hour</dt>
                <dd className="font-medium text-zinc-900">{formatCurrency(space.pricePerHour)}</dd>
              </div>
            </dl>
            <div className="mt-4 flex flex-wrap gap-2">
              <Link
                to={`/admin/spaces/${space.id}/availability`}
                className="inline-flex h-9 items-center justify-center gap-2 rounded-md border border-zinc-300 bg-white px-3 text-sm font-medium text-zinc-900 transition hover:bg-zinc-50"
              >
                <CalendarDays size={15} />
                Availability
              </Link>
              {isAdmin ? (
                <>
                  <Button variant="secondary" className="px-2" onClick={() => openEdit(space)}>
                    <Edit size={15} />
                    Edit
                  </Button>
                  <Button variant="danger" className="px-2" onClick={() => removeSpace(space)}>
                    <Trash2 size={15} />
                    Delete
                  </Button>
                </>
              ) : null}
            </div>
          </article>
        ))}
      </div>

      <SpaceModal
        open={modalOpen}
        space={editingSpace}
        onClose={() => {
          setModalOpen(false)
          setEditingSpace(null)
        }}
        onSubmit={(payload) => saveMutation.mutate(payload)}
        saving={saveMutation.isPending}
      />
    </div>
  )
}

function SpaceModal({
  open,
  space,
  onClose,
  onSubmit,
  saving,
}: {
  open: boolean
  space: SpaceResponse | null
  onClose: () => void
  onSubmit: (payload: SpaceRequest) => void
  saving: boolean
}) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<SpaceFormValues>({
    resolver: zodResolver(spaceSchema),
    defaultValues: defaultSpaceValues(space),
  })

  useEffect(() => {
    reset(defaultSpaceValues(space))
  }, [reset, space, open])

  return (
    <Modal title={space ? 'Edit space' : 'Create space'} open={open} onClose={onClose}>
      <form className="grid gap-4" onSubmit={handleSubmit((values) => onSubmit(normalizeSpace(values)))}>
        <Field label="Name" error={errors.name?.message}>
          <Input {...register('name')} />
        </Field>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Type" error={errors.type?.message}>
            <Select {...register('type')}>
              {spaceTypes.map((type) => (
                <option key={type} value={type}>
                  {type}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Status" error={errors.status?.message}>
            <Select {...register('status')}>
              {(['ACTIVE', 'INACTIVE'] satisfies SpaceStatus[]).map((status) => (
                <option key={status} value={status}>
                  {status}
                </option>
              ))}
            </Select>
          </Field>
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Capacity" error={errors.capacity?.message}>
            <Input type="number" min={1} {...register('capacity', { valueAsNumber: true })} />
          </Field>
          <Field label="Price per hour" error={errors.pricePerHour?.message}>
            <Input type="number" min={0} step={1000} {...register('pricePerHour', { valueAsNumber: true })} />
          </Field>
        </div>
        <Field label="Image URL" error={errors.imageUrl?.message}>
          <Input {...register('imageUrl')} />
        </Field>
        <Field label="Description" error={errors.description?.message}>
          <Textarea {...register('description')} />
        </Field>
        <div className="flex justify-end gap-2">
          <Button type="button" variant="secondary" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" disabled={saving}>
            {saving ? 'Saving...' : 'Save'}
          </Button>
        </div>
      </form>
    </Modal>
  )
}

function defaultSpaceValues(space: SpaceResponse | null): SpaceFormValues {
  return {
    name: space?.name ?? '',
    type: space?.type ?? 'MEETING_ROOM',
    description: space?.description ?? '',
    capacity: space?.capacity ?? 1,
    pricePerHour: space?.pricePerHour ?? 0,
    imageUrl: space?.imageUrl ?? '',
    status: space?.status ?? 'ACTIVE',
  }
}

function normalizeSpace(values: SpaceFormValues): SpaceRequest {
  return {
    ...values,
    description: values.description || null,
    imageUrl: values.imageUrl || null,
  }
}
