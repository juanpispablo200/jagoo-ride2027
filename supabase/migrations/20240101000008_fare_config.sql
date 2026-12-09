-- Tabla: fare_config

CREATE TABLE public.fare_config (
    id           UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    vehicle_type vehicle_type NOT NULL UNIQUE,
    base_fare    NUMERIC(8,2) NOT NULL DEFAULT 1.50,     -- USD
    per_km       NUMERIC(8,4) NOT NULL DEFAULT 0.60,
    per_minute   NUMERIC(8,4) NOT NULL DEFAULT 0.10,
    minimum_fare NUMERIC(8,2) NOT NULL DEFAULT 2.50,
    is_active    BOOLEAN      NOT NULL DEFAULT TRUE,
    updated_by   UUID         REFERENCES public.profiles(id),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

ALTER TABLE public.fare_config ENABLE ROW LEVEL SECURITY;
