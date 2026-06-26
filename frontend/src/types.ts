export type Role = 'CUSTOMER' | 'STAFF' | 'ADMIN'
export type SpaceType =
  | 'MEETING_ROOM'
  | 'HOT_DESK'
  | 'PRIVATE_OFFICE'
  | 'EVENT_SPACE'
  | 'STUDIO_ROOM'
  | 'PODCAST_ROOM'
export type SpaceStatus = 'ACTIVE' | 'INACTIVE'
export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED' | 'NO_SHOW'
export type PaymentStatus = 'UNPAID' | 'PAID' | 'FAILED' | 'EXPIRED' | 'REFUNDED'
export type PaymentMethod = 'SIMULATION'
export type CustomerBookingView = 'ALL' | 'UPCOMING' | 'PAST'

export interface UserResponse {
  id: string
  fullName: string
  email: string
  role: Role
}

export interface AuthResponse {
  accessToken: string
  tokenType: 'Bearer'
  user: UserResponse
}

export interface RegisterRequest {
  fullName: string
  email: string
  password: string
}

export interface ApiError {
  timestamp: string
  status: number
  error: string
  message: string
  path: string
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface SpaceResponse {
  id: string
  name: string
  type: SpaceType
  description: string | null
  capacity: number
  pricePerHour: number
  imageUrl: string | null
  status: SpaceStatus
  createdAt: string
  updatedAt: string
}

export interface SpaceRequest {
  name: string
  type: SpaceType
  description?: string | null
  capacity: number
  pricePerHour: number
  imageUrl?: string | null
  status: SpaceStatus
}

export interface AvailabilityResponse {
  spaceId: string
  date: string
  slots: AvailabilitySlotResponse[]
}

export interface AvailabilitySlotResponse {
  startAt: string
  endAt: string
  available: boolean
}

export interface AvailabilityRuleRequest {
  dayOfWeek: number
  startTime: string
  endTime: string
  active: boolean
}

export interface AvailabilityRuleResponse extends AvailabilityRuleRequest {
  id: string
  spaceId: string
  createdAt: string
  updatedAt: string
}

export interface BlockedSlotRequest {
  startAt: string
  endAt: string
  reason?: string | null
}

export interface BlockedSlotResponse extends BlockedSlotRequest {
  id: string
  spaceId: string
  createdBy: string
  createdAt: string
}

export interface BookingResponse {
  id: string
  bookingCode: string
  spaceId: string
  spaceName: string
  customerId: string
  customerName: string
  startAt: string
  endAt: string
  status: BookingStatus
  paymentStatus: PaymentStatus | null
  totalPrice: number
  notes: string | null
  createdAt: string
  updatedAt: string
  cancelledAt: string | null
}

export interface BookingRequest {
  spaceId: string
  startAt: string
  endAt: string
  notes?: string | null
}

export interface PaymentResponse {
  id: string
  invoiceNumber: string
  bookingId: string
  bookingCode: string
  customerId: string
  customerName: string
  amount: number
  status: PaymentStatus
  method: PaymentMethod | null
  paidAt: string | null
  failedAt: string | null
  expiredAt: string | null
  createdAt: string
  updatedAt: string
}
