-- Tablas: drivers y vehicles

-- ══════════════════════════════════════════════════
-- drivers
-- ══════════════════════════════════════════════════
CREATE TABLE public.drivers (
    id                  UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    profile_id          UUID            NOT NULL UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
    vehicle_type        vehicle_type    NOT NULL,
    status              driver_status   NOT NULL DEFAULT 'pending',
    is_online           BOOLEAN         NOT NULL DEFAULT FALSE,
    -- Documentos (paths en Supabase Storage)
    cedula_url          TEXT,
    license_url         TEXT,
    vehicle_photo_url   TEXT,
    -- Datos del vehículo (desnormalizados para acceso rápido)
    license_plate       TEXT            NOT NULL,
    vehicle_brand       TEXT            NOT NULL,
    vehicle_model       TEXT            NOT NULL,
    vehicle_year        SMALLINT,
    vehicle_color       TEXT,
    -- Ubicación actual (actualizada por la app del conductor)
    current_lat         DOUBLE PRECISION,
    current_lng         DOUBLE PRECISION,
    location_updated_at TIMESTAMPTZ,
    -- Métricas
    avg_rating          NUMERIC(3,2)    NOT NULL DEFAULT 5.00,
    total_trips         INTEGER         NOT NULL DEFAULT 0,
    -- Admin
    reviewed_by         UUID            REFERENCES public.profiles(id),
    reviewed_at         TIMESTAMPTZ,
    rejection_reason    TEXT,
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_drivers_status       ON public.drivers(status);
CREATE INDEX idx_drivers_online       ON public.drivers(is_online) WHERE is_online = TRUE;
CREATE INDEX idx_drivers_vehicle_type ON public.drivers(vehicle_type);
-- Índice espacial para nearest-driver query
CREATE INDEX idx_drivers_location     ON public.drivers(current_lat, current_lng)
    WHERE is_online = TRUE AND status = 'approved';

ALTER TABLE public.drivers ENABLE ROW LEVEL SECURITY;

-- ══════════════════════════════════════════════════
-- vehicles
-- Tabla separada para historial; drivers guarda datos activos desnormalizados.
-- ══════════════════════════════════════════════════
CREATE TABLE public.vehicles (
    id            UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    driver_id     UUID        NOT NULL REFERENCES public.drivers(id) ON DELETE CASCADE,
    brand         TEXT        NOT NULL,
    model         TEXT        NOT NULL,
    year          SMALLINT,
    color         TEXT,
    license_plate TEXT        NOT NULL,
    photo_url     TEXT,
    is_current    BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_vehicles_driver ON public.vehicles(driver_id);
CREATE INDEX idx_vehicles_plate  ON public.vehicles(license_plate);

ALTER TABLE public.vehicles ENABLE ROW LEVEL SECURITY;
