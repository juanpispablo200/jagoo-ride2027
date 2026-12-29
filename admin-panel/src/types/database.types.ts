export type UserRole = 'passenger' | 'driver' | 'admin'
export type DriverStatus = 'pending' | 'approved' | 'blocked'
export type VehicleType = 'taxi' | 'moto'
export type TripStatus = 'requested' | 'accepted' | 'driver_arrived' | 'in_progress' | 'completed' | 'cancelled'
export type PaymentMethod = 'cash' | 'balance'
export type ReportStatus = 'open' | 'in_review' | 'resolved' | 'dismissed'
export type TopUpStatus = 'pending' | 'approved' | 'rejected'
export type WithdrawalStatus = 'pending' | 'paid' | 'rejected'

export interface Profile {
  id: string
  full_name: string
  phone: string | null
  avatar_url: string | null
  role: UserRole
  fcm_token: string | null
  is_active: boolean
  created_at: string
  updated_at: string
}

export type VehicleCategory = 'auto' | 'camioneta'

export interface Driver {
  id: string
  profile_id: string
  vehicle_type: VehicleType
  vehicle_category?: VehicleCategory
  status: DriverStatus
  is_online: boolean
  current_lat?: number | null
  current_lng?: number | null
  cedula_url: string | null
  license_url: string | null
  vehicle_photo_url: string | null
  license_plate: string
  vehicle_brand: string
  vehicle_model: string
  vehicle_year: number | null
  vehicle_color: string | null
  avg_rating: number
  total_trips: number
  reviewed_by: string | null
  reviewed_at: string | null
  rejection_reason: string | null
  created_at: string
  profiles?: Profile
}

export interface FareConfig {
  id: string
  vehicle_type: VehicleType
  base_fare: number
  per_km: number
  per_minute: number
  minimum_fare: number
  is_active: boolean
  updated_at: string
}

export interface Trip {
  id: string
  passenger_id: string
  driver_id: string | null
  vehicle_type: VehicleType
  status: TripStatus
  origin_address: string | null
  origin_lat: number | null
  origin_lng: number | null
  destination_address: string | null
  destination_lat: number | null
  destination_lng: number | null
  calculated_fare: number | null
  final_fare: number | null
  payment_method: PaymentMethod
  requested_at: string
  accepted_at: string | null
  driver_arrived_at: string | null
  started_at: string | null
  completed_at: string | null
  cancelled_at: string | null
  profiles?: Profile
  drivers?: Driver
}

export interface Report {
  id: string
  reporter_id: string
  reported_id: string | null
  trip_id: string | null
  type: string
  description: string
  status: ReportStatus
  admin_notes: string | null
  created_at: string
  updated_at: string
  profiles?: Profile
}

export interface TopUpRequest {
  id: string
  user_id: string
  amount: number
  method: string
  reference: string | null
  receipt_url: string | null
  receipt_signed_url?: string | null
  status: TopUpStatus
  admin_notes: string | null
  reject_reason: string | null
  reviewed_by: string | null
  reviewed_at: string | null
  created_at: string
  updated_at: string
  profiles?: Profile
}

export interface WithdrawalRequest {
  id: string
  driver_id: string
  amount: number
  bank: string
  account_type: 'ahorros' | 'corriente'
  account_number: string
  holder_id_number: string
  status: WithdrawalStatus
  receipt_url: string | null
  receipt_signed_url?: string | null
  reject_reason: string | null
  reviewed_by: string | null
  reviewed_at: string | null
  created_at: string
  updated_at: string
  profiles?: Profile
}

export interface JagooBankAccount {
  bank: string
  account_type: string
  account_number: string
  holder_name: string
  holder_id: string
}

export interface WalletSettings {
  bank_accounts: JagooBankAccount[]
  min_withdrawal: number
  max_recharge: number
  commission_percent?: number
  updated_at?: string
}

export interface AuditLog {
  id: string
  actor_id: string | null
  action: string
  entity_type: string
  entity_id: string | null
  details: Record<string, unknown>
  created_at: string
  profiles?: { full_name: string } | null
}

export interface WalletTransaction {
  id: string
  wallet_id: string
  trip_id: string | null
  ref_id: string | null
  type: string
  amount: number
  balance_before: number
  balance_after: number
  description: string | null
  created_at: string
}
