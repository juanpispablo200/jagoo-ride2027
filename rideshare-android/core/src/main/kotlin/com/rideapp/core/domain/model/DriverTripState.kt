package com.rideapp.core.domain.model

enum class DriverTripState {
    IDLE,
    TRIP_REQUEST_PENDING,
    HEADING_TO_PASSENGER,
    DRIVER_ARRIVED,
    IN_PROGRESS,
    COMPLETED,
}
