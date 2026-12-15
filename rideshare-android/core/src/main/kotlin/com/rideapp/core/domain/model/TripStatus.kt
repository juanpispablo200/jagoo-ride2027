package com.rideapp.core.domain.model

enum class TripStatus {
    REQUESTED,
    ACCEPTED,
    DRIVER_ARRIVED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    NO_DRIVER_FOUND;

    companion object {
        fun fromString(value: String): TripStatus = when (value.lowercase()) {
            "accepted"        -> ACCEPTED
            "driver_arrived"  -> DRIVER_ARRIVED
            "in_progress"     -> IN_PROGRESS
            "completed"       -> COMPLETED
            "cancelled"       -> CANCELLED
            "no_driver_found" -> NO_DRIVER_FOUND
            else              -> REQUESTED
        }
    }
}
