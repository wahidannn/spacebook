import { useQuery } from '@tanstack/react-query'
import { motion, useReducedMotion, type MotionProps } from 'framer-motion'
import {
  ArrowRight,
  CalendarCheck,
  CheckCircle2,
  Clock3,
  CreditCard,
  MapPin,
  ShieldCheck,
  Sparkles,
  Users,
  Wifi,
  Zap,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { spacesApi } from '../lib/api'
import { formatCurrency } from '../lib/format'
import type { SpaceResponse, SpaceType } from '../types'

const fallbackSpaces: Pick<
  SpaceResponse,
  'id' | 'name' | 'type' | 'description' | 'capacity' | 'pricePerHour' | 'imageUrl'
>[] = [
  {
    id: 'meeting-room-sudirman',
    name: 'Ruang Rapat Sudirman',
    type: 'MEETING_ROOM',
    description: 'Private room untuk meeting klien, workshop kecil, dan sprint planning.',
    capacity: 10,
    pricePerHour: 150000,
    imageUrl:
      'https://images.unsplash.com/photo-1497366754035-f200968a6e72?auto=format&fit=crop&w=1200&q=80',
  },
  {
    id: 'hot-desk-menteng',
    name: 'Hot Desk Menteng',
    type: 'HOT_DESK',
    description: 'Meja fleksibel untuk kerja fokus harian dengan internet cepat.',
    capacity: 24,
    pricePerHour: 35000,
    imageUrl:
      'https://images.unsplash.com/photo-1497366811353-6870744d04b2?auto=format&fit=crop&w=1200&q=80',
  },
  {
    id: 'studio-kemang',
    name: 'Studio Kreatif Kemang',
    type: 'STUDIO_ROOM',
    description: 'Studio produksi konten untuk foto, video pendek, dan livestream.',
    capacity: 8,
    pricePerHour: 175000,
    imageUrl:
      'https://images.unsplash.com/photo-1517502884422-41eaead166d4?auto=format&fit=crop&w=1200&q=80',
  },
]

const benefits = [
  {
    title: 'Book spaces in minutes.',
    copy: 'Pilih ruangan aktif, cek slot tersedia, lalu buat booking tanpa bolak-balik chat manual.',
    icon: CalendarCheck,
    tone: 'bg-lime-300 text-lime-950',
  },
  {
    title: 'Invoices stay connected.',
    copy: 'Setiap booking punya invoice dan status pembayaran supaya operasional lebih mudah dilacak.',
    icon: CreditCard,
    tone: 'bg-sky-300 text-sky-950',
  },
  {
    title: 'Operations see the same truth.',
    copy: 'Admin dan staff bisa mengelola space, availability, blocked slot, booking, dan payment dari dashboard.',
    icon: ShieldCheck,
    tone: 'bg-pink-300 text-pink-950',
  },
]

const flowSteps = [
  'Cari space',
  'Cek availability',
  'Booking slot',
  'Bayar invoice',
  'Datang dan kerja',
]

const typeLabels: Record<SpaceType, string> = {
  MEETING_ROOM: 'Meeting room',
  HOT_DESK: 'Hot desk',
  PRIVATE_OFFICE: 'Private office',
  EVENT_SPACE: 'Event space',
  STUDIO_ROOM: 'Studio room',
  PODCAST_ROOM: 'Podcast room',
}

function reveal(reduceMotion: boolean | null, delay = 0): MotionProps {
  return reduceMotion
    ? {}
    : {
        initial: { opacity: 0, y: 24 },
        whileInView: { opacity: 1, y: 0 },
        viewport: { once: true, amount: 0.18 },
        transition: { duration: 0.55, ease: [0.16, 1, 0.3, 1], delay },
      }
}

export function CustomerLandingPage() {
  const reduceMotion = useReducedMotion()
  const spacesQuery = useQuery({
    queryKey: ['landing-spaces'],
    queryFn: spacesApi.list,
    retry: 1,
  })

  const spaces = spacesQuery.data?.length ? spacesQuery.data.slice(0, 3) : fallbackSpaces

  return (
    <main className="min-h-screen bg-[#121411] text-white">
      <header className="fixed inset-x-0 top-0 z-40 border-b border-white/10 bg-[#121411]/85 backdrop-blur-xl">
        <nav className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6">
          <a href="#top" className="flex items-center gap-2 text-sm font-semibold">
            <span className="grid h-8 w-8 place-items-center rounded-md bg-lime-300 text-zinc-950">
              <Zap size={17} />
            </span>
            CoWorkly
          </a>
          <div className="hidden items-center gap-6 text-sm text-zinc-300 md:flex">
            <a href="#spaces" className="transition hover:text-white">
              Spaces
            </a>
            <a href="#workflow" className="transition hover:text-white">
              How it works
            </a>
            <a href="#operations" className="transition hover:text-white">
              Operations
            </a>
          </div>
          <Link
            to="/login"
            className="inline-flex h-9 items-center justify-center rounded-md bg-lime-300 px-4 text-sm font-semibold text-zinc-950 transition hover:bg-lime-200"
          >
            Staff login
          </Link>
        </nav>
      </header>

      <section id="top" className="relative overflow-hidden border-b border-white/10 pt-16">
        <div className="absolute inset-0 bg-[linear-gradient(rgba(255,255,255,.055)_1px,transparent_1px),linear-gradient(90deg,rgba(255,255,255,.055)_1px,transparent_1px)] bg-[size:44px_44px]" />
        <div className="absolute inset-x-0 bottom-0 h-52 bg-gradient-to-t from-[#121411] to-transparent" />
        <div className="relative mx-auto grid min-h-[720px] max-w-7xl content-center gap-10 px-4 py-16 sm:px-6 lg:grid-cols-[1.02fr_.98fr] lg:py-20">
          <motion.div {...reveal(reduceMotion)}>
            <div className="mb-5 inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/5 px-3 py-1 text-xs font-medium text-lime-200">
              <Sparkles size={14} />
              Smart coworking booking for Jakarta teams
            </div>
            <h1 className="max-w-3xl text-5xl font-black leading-[.95] tracking-normal sm:text-6xl lg:text-7xl">
              Work where your day moves best.
            </h1>
            <p className="mt-6 max-w-xl text-base leading-7 text-zinc-300 sm:text-lg">
              CoWorkly membantu customer menemukan ruang kerja, melihat slot yang tersedia, membuat booking, dan
              mengikuti status pembayaran dari satu pengalaman yang rapi.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link
                to="/spaces"
                className="inline-flex h-11 items-center justify-center gap-2 rounded-md bg-lime-300 px-5 text-sm font-bold text-zinc-950 transition hover:bg-lime-200"
              >
                Explore spaces
                <ArrowRight size={17} />
              </Link>
              <Link
                to="/register"
                className="inline-flex h-11 items-center justify-center rounded-md border border-white/15 bg-white/5 px-5 text-sm font-semibold text-white transition hover:bg-white/10"
              >
                Create account
              </Link>
              <a
                href="#workflow"
                className="inline-flex h-11 items-center justify-center rounded-md border border-white/15 bg-white/5 px-5 text-sm font-semibold text-white transition hover:bg-white/10"
              >
                See booking flow
              </a>
            </div>
          </motion.div>

          <motion.div
            {...reveal(reduceMotion, 0.12)}
            className="relative min-h-[430px] overflow-hidden rounded-lg border border-white/10 bg-[#1b1d19] p-3 shadow-2xl"
          >
            <div className="absolute -bottom-8 -left-8 h-48 w-56 rounded-t-full bg-gradient-to-br from-pink-400 via-orange-300 to-lime-300" />
            <div className="absolute -right-10 top-28 h-40 w-72 rounded-l-full bg-sky-300" />
            <div className="relative grid gap-3">
              <div className="rounded-md border border-white/10 bg-black/55 p-4 backdrop-blur">
                <div className="mb-4 flex items-center justify-between">
                  <span className="text-sm font-semibold">Today availability</span>
                  <span className="rounded-full bg-lime-300 px-2 py-1 text-xs font-bold text-zinc-950">Live</span>
                </div>
                <div className="grid grid-cols-4 gap-2">
                  {['09', '10', '11', '12', '13', '14', '15', '16'].map((hour, index) => (
                    <motion.div
                      key={hour}
                      animate={reduceMotion ? undefined : { opacity: [0.72, 1, 0.72] }}
                      transition={{ duration: 2.2, repeat: Infinity, delay: index * 0.12 }}
                      className={`rounded-md px-3 py-4 text-center text-sm font-semibold ${
                        index === 3 || index === 6 ? 'bg-pink-400 text-zinc-950' : 'bg-lime-300 text-zinc-950'
                      }`}
                    >
                      {hour}:00
                    </motion.div>
                  ))}
                </div>
              </div>
              <div className="grid gap-3 sm:grid-cols-2">
                <div className="rounded-md border border-white/10 bg-black/60 p-4">
                  <p className="text-xs uppercase text-zinc-500">Selected space</p>
                  <p className="mt-2 text-xl font-bold">{spaces[0]?.name}</p>
                  <p className="mt-2 text-sm text-zinc-400">{spaces[0]?.capacity} seats ready</p>
                </div>
                <div className="rounded-md border border-white/10 bg-black/60 p-4">
                  <p className="text-xs uppercase text-zinc-500">Invoice</p>
                  <p className="mt-2 text-xl font-bold">UNPAID to PAID</p>
                  <p className="mt-2 text-sm text-zinc-400">Auto confirms booking after payment.</p>
                </div>
              </div>
            </div>
          </motion.div>
        </div>
      </section>

      <section className="bg-[#f7f8f3] text-zinc-950">
        <div className="mx-auto grid max-w-7xl gap-4 px-4 py-6 sm:grid-cols-5 sm:px-6">
          {flowSteps.map((step, index) => (
            <motion.div
              key={step}
              {...reveal(reduceMotion, index * 0.04)}
              className="flex min-h-20 items-center justify-between rounded-lg border border-zinc-200 bg-white px-4 shadow-sm"
            >
              <span className="text-sm font-bold">{step}</span>
              <span className="grid h-7 w-7 place-items-center rounded-full bg-zinc-950 text-xs text-white">
                {index + 1}
              </span>
            </motion.div>
          ))}
        </div>
      </section>

      <section id="spaces" className="bg-[#f7f8f3] px-4 py-16 text-zinc-950 sm:px-6">
        <div className="mx-auto max-w-7xl">
          <motion.div {...reveal(reduceMotion)} className="max-w-2xl">
            <p className="mb-3 inline-flex rounded-full bg-lime-300 px-3 py-1 text-xs font-bold">Spaces</p>
            <h2 className="text-4xl font-black leading-none sm:text-5xl">Choose the room that matches the work.</h2>
          </motion.div>
          <div className="mt-8 grid gap-4 lg:grid-cols-3">
            {spaces.map((space, index) => (
              <motion.article
                key={space.id}
                {...reveal(reduceMotion, index * 0.08)}
                whileHover={reduceMotion ? undefined : { y: -6 }}
                className="overflow-hidden rounded-lg border border-zinc-200 bg-white shadow-sm"
              >
                <div className="aspect-[4/3] overflow-hidden bg-zinc-200">
                  <img src={space.imageUrl ?? fallbackSpaces[index % fallbackSpaces.length].imageUrl ?? ''} alt="" className="h-full w-full object-cover" />
                </div>
                <div className="p-5">
                  <div className="mb-3 flex items-center justify-between gap-2">
                    <span className="rounded-full bg-zinc-950 px-3 py-1 text-xs font-bold text-white">
                      {typeLabels[space.type]}
                    </span>
                    <span className="text-sm font-semibold">{formatCurrency(space.pricePerHour)}/hour</span>
                  </div>
                  <h3 className="text-xl font-black">{space.name}</h3>
                  <p className="mt-2 min-h-12 text-sm leading-6 text-zinc-600">{space.description}</p>
                  <div className="mt-5 flex items-center gap-2 text-sm font-semibold text-zinc-700">
                    <Users size={16} />
                    Capacity {space.capacity}
                  </div>
                </div>
              </motion.article>
            ))}
          </div>
        </div>
      </section>

      <section id="workflow" className="bg-[#121411] px-4 py-16 sm:px-6">
        <div className="mx-auto max-w-7xl">
          <motion.div {...reveal(reduceMotion)} className="mx-auto max-w-3xl text-center">
            <p className="mb-3 inline-flex rounded-full border border-white/10 bg-white/5 px-3 py-1 text-xs font-bold text-lime-200">
              Customer flow
            </p>
            <h2 className="text-4xl font-black leading-none sm:text-5xl">From available slot to confirmed booking.</h2>
          </motion.div>

          <div className="mt-10 grid gap-4 lg:grid-cols-3">
            {benefits.map((benefit, index) => (
              <motion.article
                key={benefit.title}
                {...reveal(reduceMotion, index * 0.08)}
                className="rounded-lg border border-white/10 bg-white/[.04] p-5"
              >
                <div className={`mb-8 grid h-11 w-11 place-items-center rounded-md ${benefit.tone}`}>
                  <benefit.icon size={22} />
                </div>
                <h3 className="text-2xl font-black">{benefit.title}</h3>
                <p className="mt-3 leading-7 text-zinc-300">{benefit.copy}</p>
              </motion.article>
            ))}
          </div>
        </div>
      </section>

      <section id="operations" className="bg-[#f7f8f3] px-4 py-16 text-zinc-950 sm:px-6">
        <div className="mx-auto grid max-w-7xl gap-8 lg:grid-cols-[.9fr_1.1fr]">
          <motion.div {...reveal(reduceMotion)}>
            <p className="mb-3 inline-flex rounded-full bg-pink-300 px-3 py-1 text-xs font-bold">
              Operations dashboard
            </p>
            <h2 className="text-4xl font-black leading-none sm:text-5xl">Built for staff that keep the space moving.</h2>
            <p className="mt-5 text-base leading-7 text-zinc-600">
              Tim operasional bisa mengelola inventory space, rule availability, blocked slot, booking transition, dan
              payment harian dari dashboard admin/staff yang sudah tersedia.
            </p>
            <Link
              to="/login"
              className="mt-7 inline-flex h-11 items-center justify-center gap-2 rounded-md bg-zinc-950 px-5 text-sm font-bold text-white transition hover:bg-zinc-800"
            >
              Open staff dashboard
              <ArrowRight size={17} />
            </Link>
          </motion.div>

          <motion.div {...reveal(reduceMotion, 0.08)} className="grid gap-3">
            {[
              { title: 'Availability rules', copy: 'Admin sets opening windows by day and hour.', icon: Clock3 },
              { title: 'Blocked slots', copy: 'Staff can block maintenance, events, or private reservations.', icon: MapPin },
              { title: 'Booking transitions', copy: 'Confirm, complete, and no-show actions stay role protected.', icon: CheckCircle2 },
              { title: 'Payments today', copy: 'Staff can scan invoice status and payment method in one place.', icon: Wifi },
            ].map((item, index) => (
              <motion.div
                key={item.title}
                {...reveal(reduceMotion, index * 0.05)}
                className="grid grid-cols-[44px_1fr] gap-4 rounded-lg border border-zinc-200 bg-white p-4 shadow-sm"
              >
                <div className="grid h-11 w-11 place-items-center rounded-md bg-lime-300">
                  <item.icon size={20} />
                </div>
                <div>
                  <h3 className="font-black">{item.title}</h3>
                  <p className="mt-1 text-sm leading-6 text-zinc-600">{item.copy}</p>
                </div>
              </motion.div>
            ))}
          </motion.div>
        </div>
      </section>

      <section className="overflow-hidden bg-lime-300 px-4 py-16 text-zinc-950 sm:px-6">
        <div className="mx-auto grid max-w-7xl gap-8 lg:grid-cols-[1fr_.9fr]">
          <motion.div {...reveal(reduceMotion)}>
            <h2 className="max-w-3xl text-5xl font-black leading-none sm:text-6xl">
              Ready for a workspace that books like software?
            </h2>
          </motion.div>
          <motion.div {...reveal(reduceMotion, 0.1)} className="self-end">
            <p className="text-lg leading-8">
              Mulai dari ruang meeting kecil sampai studio konten, CoWorkly memberi customer pengalaman booking yang
              jelas dan tim operasional kontrol yang solid.
            </p>
            <div className="mt-6 flex flex-wrap gap-3">
              <Link
                to="/spaces"
                className="inline-flex h-11 items-center justify-center rounded-md bg-zinc-950 px-5 text-sm font-bold text-white"
              >
                Browse spaces
              </Link>
              <Link
                to="/register"
                className="inline-flex h-11 items-center justify-center rounded-md bg-white px-5 text-sm font-bold text-zinc-950"
              >
                Create account
              </Link>
              <Link
                to="/login"
                className="inline-flex h-11 items-center justify-center rounded-md border border-zinc-950 px-5 text-sm font-bold"
              >
                Staff login
              </Link>
            </div>
          </motion.div>
        </div>
      </section>

      <footer className="border-t border-white/10 bg-[#121411] px-4 py-8 text-sm text-zinc-400 sm:px-6">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3">
          <p>CoWorkly</p>
          <p>Customer landing and operations dashboard MVP.</p>
        </div>
      </footer>
    </main>
  )
}
