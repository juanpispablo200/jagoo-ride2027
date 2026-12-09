-- Tabla: trips

CREATE TABLE public.trips (
    id                      UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    passenger_id            UUID            NOT NULL REFERENCES public.profiles(id),
    driver_id               UUID            REFERENCES public.drivers(id),
    vehicle_type            vehicle_type    NOT NULL,
    status                  trip_status     NOT NULL DEFAULT 'requested',
    -- Origen
    origin_lat              DOUBLE PRECISION NOT NULL,
    origin_lng              DOUBLE PRECISION NOT NULL,
    origin_address          TEXT,
    -- Destino
    destination_lat         DOUBLE PRECISION NOT NULL,
    destination_lng         DOUBLE PRECISION NOT NULL,
    destination_address     TEXT,
    -- Precio
    estimated_distance_km   NUMERIC(8,3),
    estimated_duration_min  NUMERIC(8,2),
    calculated_fare         NUMERIC(10,2),
    final_fare              NUMERIC(10,2),              -- Puede diferir si hay ajuste manual
    payment_method          payment_method  NOT NULL DEFAULT 'cash',
    -- Tiempos de estado (todos seteados por triggers en 000013_triggers.sql)
    requested_at            TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    accepted_at             TIMESTAMPTZ,
    driver_arrived_at       TIMESTAMPTZ,
    started_at              TIMESTAMPTZ,
    completed_at            TIMESTAMPTZ,
    cancelled_at            TIMESTAMPTZ,
    cancelled_by            UUID            REFERENCES public.profiles(id),
    cancel_reason           TEXT,
    -- Penalización (si aplica)
    cancellation_fee        NUMERIC(10,2)   NOT NULL DEFAULT 0.00,
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_trips_passenger    ON public.trips(passenger_id);
CREATE INDEX idx_trips_driver       ON public.trips(driver_id);
CREATE INDEX idx_trips_status       ON public.trips(status);
CREATE INDEX idx_trips_requested_at ON public.trips(requested_at DESC);
CREATE INDEX idx_trips_active       ON public.trips(status)
    WHERE status IN ('requested', 'accepted', 'driver_arrived', 'in_progress');

ALTER TABLE public.trips ENABLE ROW LEVEL SECURITY;
