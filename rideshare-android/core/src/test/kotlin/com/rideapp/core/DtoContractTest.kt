package com.rideapp.core

import com.rideapp.core.data.remote.dto.DriverDto
import com.rideapp.core.data.remote.dto.FareConfigDto
import com.rideapp.core.data.remote.dto.TripDto
import com.rideapp.core.data.remote.dto.UserDto
import com.rideapp.core.domain.model.DriverStatus
import com.rideapp.core.domain.model.PaymentMethod
import com.rideapp.core.domain.model.TripStatus
import com.rideapp.core.domain.model.UserRole
import com.rideapp.core.domain.model.VehicleType
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DtoContractTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `UserDto deserializes Supabase profile payload with extra fields`() {
        val raw = """
            {
              "id": "u-1",
              "full_name": "Juan Pablo",
              "phone": "+593990330074",
              "avatar_url": null,
              "role": "passenger",
              "is_active": true,
              "fcm_token": "tok_123"
            }
        """.trimIndent()

        val dto = json.decodeFromString<UserDto>(raw)
        val user = dto.toDomain("juan@rideapp.com")
        assertEquals("u-1", user.id)
        assertEquals("Juan Pablo", user.fullName)
        assertEquals(UserRole.PASSENGER, user.role)
        assertNull(user.avatarUrl)
    }

    @Test
    fun `DriverDto deserializes approved driver payload`() {
        val raw = """
            {
              "id": "d-1",
              "profile_id": "u-2",
              "vehicle_type": "moto",
              "status": "approved",
              "is_online": true,
              "license_plate": "LA-901",
              "vehicle_brand": "Honda",
              "vehicle_model": "CB125",
              "vehicle_year": 2023,
              "vehicle_color": "Rojo",
              "avg_rating": 4.85,
              "total_trips": 42
            }
        """.trimIndent()

        val driver = json.decodeFromString<DriverDto>(raw).toDomain()
        assertEquals(VehicleType.MOTO, driver.vehicleType)
        assertEquals(DriverStatus.APPROVED, driver.status)
        assertEquals(42, driver.totalTrips)
    }

    @Test
    fun `TripDto deserializes requested trip with nullable driver`() {
        val raw = """
            {
              "id": "t-1",
              "passenger_id": "u-1",
              "driver_id": null,
              "vehicle_type": "taxi",
              "status": "requested",
              "origin_lat": -3.9985,
              "origin_lng": -79.2047,
              "origin_address": "Parque Central",
              "destination_lat": -4.0079,
              "destination_lng": -79.2113,
              "destination_address": "UTPL",
              "calculated_fare": 3.50,
              "payment_method": "cash"
            }
        """.trimIndent()

        val trip = json.decodeFromString<TripDto>(raw).toTrip()
        assertEquals(TripStatus.REQUESTED, trip.status)
        assertEquals(PaymentMethod.CASH, trip.paymentMethod)
        assertNull(trip.driverId)
        assertEquals(3.50, trip.calculatedFare ?: 0.0, 0.001)
    }

    @Test
    fun `FareConfigDto deserializes taxi fare config`() {
        val raw = """
            {
              "id": "f-1",
              "vehicle_type": "taxi",
              "base_fare": 1.50,
              "per_km": 0.70,
              "per_minute": 0.12,
              "minimum_fare": 3.00,
              "is_active": true
            }
        """.trimIndent()

        val config = json.decodeFromString<FareConfigDto>(raw).toFareConfig()
        assertEquals(VehicleType.TAXI, config.vehicleType)
        assertEquals(3.00, config.minimumFare, 0.001)
    }
}
