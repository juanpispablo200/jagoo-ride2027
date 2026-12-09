-- Tabla: trip_locations
-- Snapshots de posición del conductor durante el viaje (cada 3-5 segundos).

CREATE TABLE public.trip_locations (
    id          BIGSERIAL       PRIMARY KEY,
    trip_id     UUID            NOT NULL REFERENCES public.trips(id) ON DELETE CASCADE,
    driver_id   UUID            NOT NULL REFERENCES public.drivers(id),
    lat         DOUBLE PRECISION NOT NULL,
    lng         DOUBLE PRECISION NOT NULL,
    heading     NUMERIC(5,2),               -- Dirección en grados (0-360)
    speed_kmh   NUMERIC(6,2),
    recorded_at TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

-- Índice compuesto: consulta por trip + tiempo reciente
CREATE INDEX idx_trip_locations_trip_time ON public.trip_locations(trip_id, recorded_at DESC);
-- Índice solo en trip_id para Realtime CDC filtering
CREATE INDEX idx_trip_locations_trip      ON public.trip_locations(trip_id);

ALTER TABLE public.trip_locations ENABLE ROW LEVEL SECURITY;
