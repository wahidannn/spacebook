import axios, { AxiosError } from 'axios'
import type {
  ApiError,
  AuthResponse,
  AvailabilityResponse,
  AvailabilityRuleRequest,
  AvailabilityRuleResponse,
  BlockedSlotRequest,
  BlockedSlotResponse,
  BookingResponse,
  BookingRequest,
  BookingStatus,
  CustomerBookingView,
  PageResponse,
  PaymentResponse,
  PaymentStatus,
  RegisterRequest,
  SpaceRequest,
  SpaceResponse,
  UserResponse,
} from '../types'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'
const TOKEN_KEY = 'coworkly.token'

export const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
})

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

api.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export function getApiErrorMessage(error: unknown) {
  const axiosError = error as AxiosError<ApiError>
  return axiosError.response?.data?.message ?? axiosError.message ?? 'Request failed'
}

export const authApi = {
  register: async (payload: RegisterRequest) => {
    const { data } = await api.post<AuthResponse>('/api/v1/auth/register', payload)
    return data
  },
  login: async (email: string, password: string) => {
    const { data } = await api.post<AuthResponse>('/api/v1/auth/login', { email, password })
    return data
  },
  me: async () => {
    const { data } = await api.get<UserResponse>('/api/v1/auth/me')
    return data
  },
}

export const spacesApi = {
  list: async () => {
    const { data } = await api.get<SpaceResponse[]>('/api/v1/spaces')
    return data
  },
  detail: async (id: string) => {
    const { data } = await api.get<SpaceResponse>(`/api/v1/spaces/${id}`)
    return data
  },
  create: async (payload: SpaceRequest) => {
    const { data } = await api.post<SpaceResponse>('/api/v1/admin/spaces', payload)
    return data
  },
  update: async (id: string, payload: SpaceRequest) => {
    const { data } = await api.put<SpaceResponse>(`/api/v1/admin/spaces/${id}`, payload)
    return data
  },
  remove: async (id: string) => {
    const { data } = await api.delete<SpaceResponse>(`/api/v1/admin/spaces/${id}`)
    return data
  },
}

export const availabilityApi = {
  get: async (spaceId: string, date: string) => {
    const { data } = await api.get<AvailabilityResponse>(`/api/v1/spaces/${spaceId}/availability`, {
      params: { date },
    })
    return data
  },
  createRule: async (spaceId: string, payload: AvailabilityRuleRequest) => {
    const { data } = await api.post<AvailabilityRuleResponse>(
      `/api/v1/admin/spaces/${spaceId}/availability-rules`,
      payload,
    )
    return data
  },
  listRules: async (spaceId: string) => {
    const { data } = await api.get<AvailabilityRuleResponse[]>(
      `/api/v1/staff/spaces/${spaceId}/availability-rules`,
    )
    return data
  },
  updateRule: async (spaceId: string, ruleId: string, payload: AvailabilityRuleRequest) => {
    const { data } = await api.put<AvailabilityRuleResponse>(
      `/api/v1/admin/spaces/${spaceId}/availability-rules/${ruleId}`,
      payload,
    )
    return data
  },
  deleteRule: async (spaceId: string, ruleId: string) => {
    await api.delete(`/api/v1/admin/spaces/${spaceId}/availability-rules/${ruleId}`)
  },
  createBlockedSlot: async (spaceId: string, payload: BlockedSlotRequest) => {
    const { data } = await api.post<BlockedSlotResponse>(
      `/api/v1/staff/spaces/${spaceId}/blocked-slots`,
      payload,
    )
    return data
  },
  listBlockedSlots: async (spaceId: string, date: string) => {
    const { data } = await api.get<BlockedSlotResponse[]>(
      `/api/v1/staff/spaces/${spaceId}/blocked-slots`,
      { params: { date } },
    )
    return data
  },
  deleteBlockedSlot: async (spaceId: string, blockedSlotId: string) => {
    await api.delete(`/api/v1/staff/spaces/${spaceId}/blocked-slots/${blockedSlotId}`)
  },
}

export interface BookingFilters {
  date?: string
  status?: BookingStatus | ''
  paymentStatus?: PaymentStatus | ''
  spaceId?: string
  bookingCode?: string
  page: number
  size: number
}

export interface CustomerBookingFilters {
  view: CustomerBookingView
  status?: BookingStatus | ''
  paymentStatus?: PaymentStatus | ''
  dateFrom?: string
  dateTo?: string
  page: number
  size: number
}

export const bookingsApi = {
  create: async (payload: BookingRequest) => {
    const { data } = await api.post<BookingResponse>('/api/v1/bookings', payload)
    return data
  },
  my: async (filters: CustomerBookingFilters) => {
    const { data } = await api.get<PageResponse<BookingResponse>>('/api/v1/bookings/my', {
      params: {
        ...filters,
        status: filters.status || undefined,
        paymentStatus: filters.paymentStatus || undefined,
        dateFrom: filters.dateFrom || undefined,
        dateTo: filters.dateTo || undefined,
      },
    })
    return data
  },
  myDetail: async (id: string) => {
    const { data } = await api.get<BookingResponse>(`/api/v1/bookings/${id}`)
    return data
  },
  cancelMine: async (id: string) => {
    const { data } = await api.post<BookingResponse>(`/api/v1/bookings/${id}/cancel`)
    return data
  },
  search: async (filters: BookingFilters) => {
    const { data } = await api.get<PageResponse<BookingResponse>>('/api/v1/staff/bookings', {
      params: {
        ...filters,
        status: filters.status || undefined,
        paymentStatus: filters.paymentStatus || undefined,
        spaceId: filters.spaceId || undefined,
        bookingCode: filters.bookingCode || undefined,
        date: filters.date || undefined,
      },
    })
    return data
  },
  detail: async (id: string) => {
    const { data } = await api.get<BookingResponse>(`/api/v1/staff/bookings/${id}`)
    return data
  },
  confirm: async (id: string) => {
    const { data } = await api.post<BookingResponse>(`/api/v1/staff/bookings/${id}/confirm`)
    return data
  },
  complete: async (id: string) => {
    const { data } = await api.post<BookingResponse>(`/api/v1/staff/bookings/${id}/complete`)
    return data
  },
  noShow: async (id: string) => {
    const { data } = await api.post<BookingResponse>(`/api/v1/staff/bookings/${id}/no-show`)
    return data
  },
}

export const paymentsApi = {
  my: async () => {
    const { data } = await api.get<PaymentResponse[]>('/api/v1/payments/my')
    return data
  },
  forBooking: async (bookingId: string) => {
    const { data } = await api.get<PaymentResponse>(`/api/v1/bookings/${bookingId}/payment`)
    return data
  },
  simulateSuccess: async (paymentId: string) => {
    const { data } = await api.post<PaymentResponse>(`/api/v1/payments/${paymentId}/simulate-success`)
    return data
  },
  simulateFailed: async (paymentId: string) => {
    const { data } = await api.post<PaymentResponse>(`/api/v1/payments/${paymentId}/simulate-failed`)
    return data
  },
  today: async () => {
    const { data } = await api.get<PaymentResponse[]>('/api/v1/staff/payments/today')
    return data
  },
}
