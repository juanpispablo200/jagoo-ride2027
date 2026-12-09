export type UserRole = 'passenger' | 'driver' | 'admin'
export type DriverStatus = 'pending' | 'approved' | 'blocked'
export type VehicleType = 'taxi' | 'moto'
export type TripStatus = 'requested' | 'accepted' | 'driver_arrived' | 'in_progress' | 'completed' | 'cancelled'
export type PaymentMethod = 'cash' | 'balance'

export interface Profile {
  id: string
  full_name: string
  phone: string | null
  avatar_url: string | null
  role: UserRole
  is_active: boolean
  created_at: string
}

export interface Driver {
  id: string
  profile_id: string
  vehicle_type: VehicleType
  status: DriverStatus
  is_online: boolean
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
  destination_address: string | null
  calculated_fare: number | null
  final_fare: number | null
  payment_method: PaymentMethod
  requested_at: string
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
  status: string
  created_at: string
  profiles?: Profile
}
