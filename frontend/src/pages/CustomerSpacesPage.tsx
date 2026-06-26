import { useQuery } from '@tanstack/react-query'
import { ArrowRight, Search, Users } from 'lucide-react'
import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Badge, EmptyState, Input } from '../components/ui'
import { spacesApi } from '../lib/api'
import { formatCurrency } from '../lib/format'
import type { SpaceType } from '../types'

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

export function CustomerSpacesPage() {
  const [search, setSearch] = useState('')
  const spacesQuery = useQuery({
    queryKey: ['spaces'],
    queryFn: spacesApi.list,
  })

  const spaces = useMemo(() => {
    const value = search.trim().toLowerCase()
    if (!value) return spacesQuery.data ?? []
    return (spacesQuery.data ?? []).filter((space) =>
      [space.name, space.type, space.description ?? ''].some((item) => item.toLowerCase().includes(value)),
    )
  }, [search, spacesQuery.data])

  return (
    <div className="grid gap-6">
      <section className="overflow-hidden rounded-lg bg-zinc-950 p-6 text-white sm:p-8">
        <div className="max-w-3xl">
          <p className="mb-3 inline-flex rounded-full bg-lime-300 px-3 py-1 text-xs font-bold text-zinc-950">
            Customer spaces
          </p>
          <h1 className="text-4xl font-black leading-none sm:text-5xl">Pick a space and reserve the hour.</h1>
          <p className="mt-4 max-w-xl leading-7 text-zinc-300">
            Browse active coworking rooms, compare capacity and pricing, then open availability to book a slot.
          </p>
        </div>
      </section>

      <div className="relative max-w-md">
        <Search className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-zinc-400" size={17} />
        <Input
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Search by name, type, or description"
          className="pl-9"
        />
      </div>

      {spacesQuery.isLoading ? <p className="text-sm text-zinc-500">Loading spaces...</p> : null}
      {spacesQuery.isError ? <EmptyState title="Could not load spaces" description="Check backend and try again." /> : null}
      {!spacesQuery.isLoading && spaces.length === 0 ? (
        <EmptyState title="No spaces found" description="Try another search or ask staff to activate a space." />
      ) : null}

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        {spaces.map((space) => (
          <article key={space.id} className="overflow-hidden rounded-lg border border-zinc-200 bg-white shadow-sm">
            <div className="aspect-[4/3] overflow-hidden bg-zinc-200">
              <img src={space.imageUrl || fallbackImage} alt="" className="h-full w-full object-cover" />
            </div>
            <div className="p-5">
              <div className="mb-3 flex items-center justify-between gap-2">
                <Badge tone="blue">{typeLabels[space.type]}</Badge>
                <span className="text-sm font-bold">{formatCurrency(space.pricePerHour)}/hour</span>
              </div>
              <h2 className="text-xl font-black">{space.name}</h2>
              <p className="mt-2 min-h-12 text-sm leading-6 text-zinc-600">{space.description || 'No description'}</p>
              <div className="mt-5 flex items-center justify-between gap-3">
                <span className="inline-flex items-center gap-2 text-sm font-semibold text-zinc-700">
                  <Users size={16} />
                  {space.capacity} seats
                </span>
                <Link
                  to={`/spaces/${space.id}`}
                  className="inline-flex h-9 items-center justify-center gap-2 rounded-md bg-zinc-950 px-3 text-sm font-bold text-white transition hover:bg-zinc-800"
                >
                  View slots
                  <ArrowRight size={15} />
                </Link>
              </div>
            </div>
          </article>
        ))}
      </div>
    </div>
  )
}
