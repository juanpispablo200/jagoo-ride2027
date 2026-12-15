-- ============================================================================
-- JAGOO Ride — Todas las migraciones (001 a 028) + Seed de tarifas
-- Generado automáticamente desde supabase/migrations/ y supabase/seed/
-- ============================================================================

-- >>> FILE: migrations/20240101000001_extensions.sql
-- Habilitar extensiones requeridas por el proyecto
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "postgis";


-- >>> FILE: migrations/20240101000002_enums.sql
-- Crear todos los ENUMs del dominio
-- Uso de bloques DO para idempotencia en entornos que no soportan
-- CREATE TYPE ... IF NOT EXISTS (Postgres >= 9.1 lo soporta directamente,
-- pero el bloque DO garantiza compatibilidad)

DO $$ BEGIN
    CREATE TYPE user_role AS ENUM ('passenger', 'driver', 'admin');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE driver_status AS ENUM ('pending', 'approved', 'blocked');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE vehicle_type AS ENUM ('taxi', 'moto');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE trip_status AS ENUM (
        'requested',
        'accepted',
        'driver_arrived',
        'in_progress',
        'completed',
        'cancelled'
    );
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE payment_method AS ENUM ('cash', 'balance');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE transaction_type AS ENUM (
        'credit',
        'debit',
        'trip_payment',
        'trip_earning',
        'top_up',
        'refund',
        'cancellation_fee'
    );
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE report_status AS ENUM ('open', 'in_review', 'resolved', 'dismissed');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE report_type AS ENUM ('driver', 'passenger', 'trip', 'other');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;


-- >>> FILE: migrations/20240101000003_profiles.sql
-- Tabla: profiles
-- Extiende auth.users de Supabase.
-- Se crea automáticamente vía trigger al registrar un usuario (ver 000013_triggers.sql).

CREATE TABLE public.profiles (
    id          UUID        PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name   TEXT        NOT NULL,
    phone       TEXT        UNIQUE,
    avatar_url  TEXT,                               -- URL en Supabase Storage
    role        user_role   NOT NULL DEFAULT 'passenger',
    fcm_token   TEXT,                               -- Token FCM del dispositivo actual
    is_active   BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_profiles_role  ON public.profiles(role);
CREATE INDEX idx_profiles_phone ON public.profiles(phone);

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;


-- >>> FILE: migrations/20240101000004_drivers_vehicles.sql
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


-- >>> FILE: migrations/20240101000005_trips.sql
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


-- >>> FILE: migrations/20240101000006_trip_locations.sql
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


-- >>> FILE: migrations/20240101000007_ratings.sql
-- Tabla: ratings

CREATE TABLE public.ratings (
    id          UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    trip_id     UUID        NOT NULL REFERENCES public.trips(id) ON DELETE CASCADE,
    rater_id    UUID        NOT NULL REFERENCES public.profiles(id),    -- Quien califica
    rated_id    UUID        NOT NULL REFERENCES public.profiles(id),    -- A quien califica
    stars       SMALLINT    NOT NULL CHECK (stars BETWEEN 1 AND 5),
    comment     TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (trip_id, rater_id)   -- Un usuario no puede calificar el mismo viaje dos veces
);

CREATE INDEX idx_ratings_rated ON public.ratings(rated_id);
CREATE INDEX idx_ratings_trip  ON public.ratings(trip_id);

ALTER TABLE public.ratings ENABLE ROW LEVEL SECURITY;


-- >>> FILE: migrations/20240101000008_fare_config.sql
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


-- >>> FILE: migrations/20240101000009_wallets.sql
-- Tablas: wallets y wallet_transactions

-- ══════════════════════════════════════════════════
-- wallets
-- ══════════════════════════════════════════════════
CREATE TABLE public.wallets (
    id              UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    profile_id      UUID         NOT NULL UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
    balance         NUMERIC(12,2) NOT NULL DEFAULT 0.00 CHECK (balance >= 0),
    lifetime_earned NUMERIC(12,2) NOT NULL DEFAULT 0.00,  -- Solo conductores: ganancias acumuladas
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wallets_profile ON public.wallets(profile_id);

ALTER TABLE public.wallets ENABLE ROW LEVEL SECURITY;

-- ══════════════════════════════════════════════════
-- wallet_transactions
-- ══════════════════════════════════════════════════
CREATE TABLE public.wallet_transactions (
    id             UUID             PRIMARY KEY DEFAULT uuid_generate_v4(),
    wallet_id      UUID             NOT NULL REFERENCES public.wallets(id),
    trip_id        UUID             REFERENCES public.trips(id),
    type           transaction_type NOT NULL,
    amount         NUMERIC(10,2)    NOT NULL,         -- Siempre positivo
    balance_before NUMERIC(12,2)    NOT NULL,
    balance_after  NUMERIC(12,2)    NOT NULL,
    description    TEXT,
    created_at     TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wallet_tx_wallet ON public.wallet_transactions(wallet_id);
CREATE INDEX idx_wallet_tx_trip   ON public.wallet_transactions(trip_id);
CREATE INDEX idx_wallet_tx_date   ON public.wallet_transactions(created_at DESC);

ALTER TABLE public.wallet_transactions ENABLE ROW LEVEL SECURITY;


-- >>> FILE: migrations/20240101000010_notifications.sql
-- Tabla: notifications

CREATE TABLE public.notifications (
    id       UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id  UUID        NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title    TEXT        NOT NULL,
    body     TEXT        NOT NULL,
    data     JSONB,                      -- Payload adicional (trip_id, etc.)
    type     TEXT        NOT NULL,       -- 'trip_request', 'trip_accepted', etc.
    is_read  BOOLEAN     NOT NULL DEFAULT FALSE,
    sent_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    read_at  TIMESTAMPTZ
);

CREATE INDEX idx_notifications_user   ON public.notifications(user_id);
CREATE INDEX idx_notifications_unread ON public.notifications(user_id, is_read) WHERE is_read = FALSE;

ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;


-- >>> FILE: migrations/20240101000011_reports.sql
-- Tabla: reports

CREATE TABLE public.reports (
    id           UUID          PRIMARY KEY DEFAULT uuid_generate_v4(),
    reporter_id  UUID          NOT NULL REFERENCES public.profiles(id),
    reported_id  UUID          REFERENCES public.profiles(id),
    trip_id      UUID          REFERENCES public.trips(id),
    type         report_type   NOT NULL DEFAULT 'other',
    description  TEXT          NOT NULL,
    status       report_status NOT NULL DEFAULT 'open',
    admin_notes  TEXT,
    resolved_by  UUID          REFERENCES public.profiles(id),
    resolved_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reports_status   ON public.reports(status);
CREATE INDEX idx_reports_reporter ON public.reports(reporter_id);
CREATE INDEX idx_reports_reported ON public.reports(reported_id);

ALTER TABLE public.reports ENABLE ROW LEVEL SECURITY;


-- >>> FILE: migrations/20240101000012_rls_policies.sql
-- Todas las políticas RLS del proyecto

-- ══════════════════════════════════════════════════
-- Función auxiliar: obtener rol del usuario actual
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION public.user_role()
RETURNS user_role AS $$
    SELECT role FROM public.profiles WHERE id = auth.uid();
$$ LANGUAGE sql STABLE SECURITY DEFINER;

-- ══════════════════════════════════════════════════
-- profiles
-- ══════════════════════════════════════════════════
CREATE POLICY "profiles: usuario ve su propio perfil"
    ON public.profiles FOR SELECT
    USING (id = auth.uid());

CREATE POLICY "profiles: pasajero ve perfil básico de conductor en viaje activo"
    ON public.profiles FOR SELECT
    USING (
        public.user_role() = 'passenger' AND
        id IN (
            SELECT d.profile_id FROM public.drivers d
            JOIN public.trips t ON t.driver_id = d.id
            WHERE t.passenger_id = auth.uid()
              AND t.status IN ('accepted', 'driver_arrived', 'in_progress')
        )
    );

CREATE POLICY "profiles: admin ve todos"
    ON public.profiles FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "profiles: usuario edita su propio perfil"
    ON public.profiles FOR UPDATE
    USING (id = auth.uid())
    WITH CHECK (id = auth.uid());

-- ══════════════════════════════════════════════════
-- drivers
-- ══════════════════════════════════════════════════
CREATE POLICY "drivers: conductor ve su propio registro"
    ON public.drivers FOR SELECT
    USING (profile_id = auth.uid());

CREATE POLICY "drivers: pasajero ve conductor asignado"
    ON public.drivers FOR SELECT
    USING (
        id IN (
            SELECT driver_id FROM public.trips
            WHERE passenger_id = auth.uid()
              AND status IN ('accepted', 'driver_arrived', 'in_progress')
        )
    );

CREATE POLICY "drivers: admin ve todos"
    ON public.drivers FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "drivers: conductor actualiza su estado"
    ON public.drivers FOR UPDATE
    USING (profile_id = auth.uid())
    WITH CHECK (
        profile_id = auth.uid() AND
        -- Conductor solo puede cambiar: is_online, current_lat, current_lng, etc.
        -- No puede modificar su propio campo status
        status = (SELECT status FROM public.drivers WHERE id = drivers.id)
    );

CREATE POLICY "drivers: admin puede aprobar/bloquear"
    ON public.drivers FOR UPDATE
    USING (public.user_role() = 'admin');

CREATE POLICY "drivers: conductor inserta su propio registro"
    ON public.drivers FOR INSERT
    WITH CHECK (profile_id = auth.uid());

-- ══════════════════════════════════════════════════
-- vehicles
-- ══════════════════════════════════════════════════
CREATE POLICY "vehicles: conductor ve sus propios vehículos"
    ON public.vehicles FOR SELECT
    USING (
        driver_id IN (
            SELECT id FROM public.drivers WHERE profile_id = auth.uid()
        )
    );

CREATE POLICY "vehicles: admin ve todos"
    ON public.vehicles FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "vehicles: conductor inserta sus propios vehículos"
    ON public.vehicles FOR INSERT
    WITH CHECK (
        driver_id IN (
            SELECT id FROM public.drivers WHERE profile_id = auth.uid()
        )
    );

-- ══════════════════════════════════════════════════
-- trips
-- ══════════════════════════════════════════════════
CREATE POLICY "trips: pasajero ve sus viajes"
    ON public.trips FOR SELECT
    USING (passenger_id = auth.uid());

CREATE POLICY "trips: conductor ve viajes asignados o disponibles"
    ON public.trips FOR SELECT
    USING (
        driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
        OR status = 'requested'
    );

CREATE POLICY "trips: admin ve todos"
    ON public.trips FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "trips: pasajero crea viaje"
    ON public.trips FOR INSERT
    WITH CHECK (passenger_id = auth.uid() AND public.user_role() = 'passenger');

CREATE POLICY "trips: pasajero cancela su viaje"
    ON public.trips FOR UPDATE
    USING (passenger_id = auth.uid() AND status = 'requested')
    WITH CHECK (status = 'cancelled');

CREATE POLICY "trips: conductor actualiza estado"
    ON public.trips FOR UPDATE
    USING (
        driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
    );

-- ══════════════════════════════════════════════════
-- trip_locations
-- ══════════════════════════════════════════════════
CREATE POLICY "trip_locations: partes del viaje pueden ver"
    ON public.trip_locations FOR SELECT
    USING (
        trip_id IN (
            SELECT id FROM public.trips
            WHERE passenger_id = auth.uid()
               OR driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
        )
    );

CREATE POLICY "trip_locations: conductor inserta su ubicación"
    ON public.trip_locations FOR INSERT
    WITH CHECK (
        driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
    );

-- ══════════════════════════════════════════════════
-- ratings
-- ══════════════════════════════════════════════════
CREATE POLICY "ratings: partes del viaje pueden ver"
    ON public.ratings FOR SELECT
    USING (rater_id = auth.uid() OR rated_id = auth.uid());

CREATE POLICY "ratings: usuario califica su propio viaje"
    ON public.ratings FOR INSERT
    WITH CHECK (
        rater_id = auth.uid() AND
        trip_id IN (
            SELECT id FROM public.trips
            WHERE passenger_id = auth.uid() OR
                  driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
        )
    );

-- ══════════════════════════════════════════════════
-- fare_config
-- ══════════════════════════════════════════════════
CREATE POLICY "fare_config: todos pueden leer"
    ON public.fare_config FOR SELECT
    USING (TRUE);

CREATE POLICY "fare_config: solo admin edita"
    ON public.fare_config FOR UPDATE
    USING (public.user_role() = 'admin');

-- ══════════════════════════════════════════════════
-- wallets
-- Las actualizaciones de saldo SOLO vía Edge Functions con service_role key.
-- No se otorga UPDATE al usuario final sobre wallets.
-- ══════════════════════════════════════════════════
CREATE POLICY "wallets: usuario ve su propia billetera"
    ON public.wallets FOR SELECT
    USING (profile_id = auth.uid());

CREATE POLICY "wallets: admin ve todas"
    ON public.wallets FOR SELECT
    USING (public.user_role() = 'admin');

-- ══════════════════════════════════════════════════
-- wallet_transactions
-- ══════════════════════════════════════════════════
CREATE POLICY "wallet_tx: usuario ve sus transacciones"
    ON public.wallet_transactions FOR SELECT
    USING (
        wallet_id IN (SELECT id FROM public.wallets WHERE profile_id = auth.uid())
    );

CREATE POLICY "wallet_tx: admin ve todas"
    ON public.wallet_transactions FOR SELECT
    USING (public.user_role() = 'admin');

-- ══════════════════════════════════════════════════
-- notifications
-- ══════════════════════════════════════════════════
CREATE POLICY "notifications: usuario ve las suyas"
    ON public.notifications FOR SELECT
    USING (user_id = auth.uid());

CREATE POLICY "notifications: usuario marca como leída"
    ON public.notifications FOR UPDATE
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

-- ══════════════════════════════════════════════════
-- reports
-- ══════════════════════════════════════════════════
CREATE POLICY "reports: usuario ve sus reportes enviados"
    ON public.reports FOR SELECT
    USING (reporter_id = auth.uid());

CREATE POLICY "reports: admin ve todos"
    ON public.reports FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "reports: usuario autenticado puede crear"
    ON public.reports FOR INSERT
    WITH CHECK (reporter_id = auth.uid());

CREATE POLICY "reports: admin puede actualizar estado"
    ON public.reports FOR UPDATE
    USING (public.user_role() = 'admin');


-- >>> FILE: migrations/20240101000013_triggers.sql
-- Todos los triggers y sus funciones de soporte

-- ══════════════════════════════════════════════════
-- 1. Función base para actualizar updated_at en todas las tablas
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger en profiles
CREATE TRIGGER profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Trigger en drivers
CREATE TRIGGER drivers_updated_at
    BEFORE UPDATE ON public.drivers
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Trigger en trips
CREATE TRIGGER trips_updated_at
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Trigger en wallets
CREATE TRIGGER wallets_updated_at
    BEFORE UPDATE ON public.wallets
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Trigger en reports
CREATE TRIGGER reports_updated_at
    BEFORE UPDATE ON public.reports
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- ══════════════════════════════════════════════════
-- 2. Crear profile + wallet automáticamente al registrar usuario
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    -- Crear perfil con datos básicos del signup (email metadata)
    INSERT INTO public.profiles (id, full_name, phone, role)
    VALUES (
        NEW.id,
        COALESCE(NEW.raw_user_meta_data->>'full_name', ''),
        NULLIF(NEW.raw_user_meta_data->>'phone', ''),
        COALESCE(NULLIF(NEW.raw_user_meta_data->>'role', '')::public.user_role, 'passenger'::public.user_role)
    )
    ON CONFLICT (id) DO NOTHING;

    -- Crear wallet
    INSERT INTO public.wallets (profile_id)
    VALUES (NEW.id)
    ON CONFLICT (profile_id) DO NOTHING;

    RETURN NEW;
END;
$$;

CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION handle_new_user();

-- ══════════════════════════════════════════════════
-- 3. Actualizar rating promedio del conductor cuando se agrega calificación
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION update_driver_avg_rating()
RETURNS TRIGGER AS $$
DECLARE
    v_driver_id UUID;
    v_avg       NUMERIC(3,2);
BEGIN
    -- Encontrar el driver_id del rated_id
    SELECT id INTO v_driver_id
    FROM public.drivers
    WHERE profile_id = NEW.rated_id;

    IF v_driver_id IS NOT NULL THEN
        SELECT ROUND(AVG(stars)::NUMERIC, 2) INTO v_avg
        FROM public.ratings
        WHERE rated_id = NEW.rated_id;

        UPDATE public.drivers
        SET avg_rating = v_avg
        WHERE id = v_driver_id;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

CREATE TRIGGER on_rating_inserted
    AFTER INSERT ON public.ratings
    FOR EACH ROW EXECUTE FUNCTION update_driver_avg_rating();

-- ══════════════════════════════════════════════════
-- 4. Incrementar total_trips del conductor al completar viaje
--    y fijar completed_at
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION on_trip_completed()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.status = 'completed' AND OLD.status != 'completed' THEN
        UPDATE public.drivers
        SET total_trips = total_trips + 1
        WHERE id = NEW.driver_id;

        NEW.completed_at = NOW();
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trip_completed_trigger
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION on_trip_completed();

-- ══════════════════════════════════════════════════
-- 5. Fijar timestamps por cambio de estado del viaje
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION set_trip_status_timestamps()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.status = 'accepted'       AND OLD.status = 'requested'      THEN NEW.accepted_at       = NOW(); END IF;
    IF NEW.status = 'driver_arrived' AND OLD.status = 'accepted'       THEN NEW.driver_arrived_at = NOW(); END IF;
    IF NEW.status = 'in_progress'    AND OLD.status = 'driver_arrived' THEN NEW.started_at        = NOW(); END IF;
    IF NEW.status = 'cancelled'                                         THEN NEW.cancelled_at      = NOW(); END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trip_status_timestamps
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION set_trip_status_timestamps();

-- ══════════════════════════════════════════════════
-- 6. Impedir que conductor no aprobado se ponga en línea
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION enforce_driver_online_status()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.is_online = TRUE AND NEW.status != 'approved' THEN
        RAISE EXCEPTION 'El conductor debe estar aprobado para ponerse en línea';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER check_driver_online_status
    BEFORE UPDATE ON public.drivers
    FOR EACH ROW EXECUTE FUNCTION enforce_driver_online_status();


-- >>> FILE: migrations/20240101000014_functions.sql
-- Funciones de negocio de Postgres

-- ══════════════════════════════════════════════════
-- 1. Calcular tarifa estimada
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION calculate_fare(
    p_vehicle_type vehicle_type,
    p_distance_km  NUMERIC,
    p_duration_min NUMERIC
)
RETURNS NUMERIC AS $$
DECLARE
    v_config public.fare_config%ROWTYPE;
    v_fare   NUMERIC;
BEGIN
    SELECT * INTO v_config
    FROM public.fare_config
    WHERE vehicle_type = p_vehicle_type;

    v_fare := v_config.base_fare
              + (p_distance_km  * v_config.per_km)
              + (p_duration_min * v_config.per_minute);

    RETURN GREATEST(v_fare, v_config.minimum_fare);
END;
$$ LANGUAGE plpgsql STABLE;

-- Ejemplo: SELECT calculate_fare('taxi', 5.2, 12.0);

-- ══════════════════════════════════════════════════
-- 2. Encontrar conductores cercanos (Haversine)
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION find_nearby_drivers(
    p_lat          DOUBLE PRECISION,
    p_lng          DOUBLE PRECISION,
    p_vehicle_type vehicle_type,
    p_radius_km    DOUBLE PRECISION DEFAULT 5.0,
    p_limit        INTEGER          DEFAULT 10
)
RETURNS TABLE(
    driver_id     UUID,
    profile_id    UUID,
    distance_km   NUMERIC,
    avg_rating    NUMERIC,
    license_plate TEXT
) AS $$
BEGIN
    RETURN QUERY
    SELECT
        d.id                AS driver_id,
        d.profile_id        AS profile_id,
        ROUND(
            (6371 * ACOS(
                COS(RADIANS(p_lat)) * COS(RADIANS(d.current_lat)) *
                COS(RADIANS(d.current_lng) - RADIANS(p_lng)) +
                SIN(RADIANS(p_lat)) * SIN(RADIANS(d.current_lat))
            ))::NUMERIC, 3
        )                   AS distance_km,
        d.avg_rating,
        d.license_plate
    FROM public.drivers d
    WHERE d.is_online = TRUE
      AND d.status = 'approved'
      AND d.vehicle_type = p_vehicle_type
      AND d.current_lat IS NOT NULL
      AND d.current_lng IS NOT NULL
      -- Bounding box rápido antes de Haversine completo
      AND d.current_lat BETWEEN p_lat - (p_radius_km / 111.0)
                             AND p_lat + (p_radius_km / 111.0)
      AND d.current_lng BETWEEN p_lng - (p_radius_km / (111.0 * COS(RADIANS(p_lat))))
                             AND p_lng + (p_radius_km / (111.0 * COS(RADIANS(p_lat))))
      -- Solo conductores sin viaje activo
      AND d.id NOT IN (
          SELECT driver_id FROM public.trips
          WHERE status IN ('accepted', 'driver_arrived', 'in_progress')
            AND driver_id IS NOT NULL
      )
    ORDER BY distance_km ASC
    LIMIT p_limit;
END;
$$ LANGUAGE plpgsql STABLE;

-- Ejemplo: SELECT * FROM find_nearby_drivers(-3.9985, -79.2047, 'taxi', 5.0);

-- ══════════════════════════════════════════════════
-- 3. Procesar pago de viaje (usado por Edge Function con service_role)
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION process_trip_payment(
    p_trip_id UUID,
    p_method  payment_method,
    p_amount  NUMERIC
)
RETURNS JSONB AS $$
DECLARE
    v_trip               public.trips%ROWTYPE;
    v_passenger_wallet   public.wallets%ROWTYPE;
    v_driver_wallet      public.wallets%ROWTYPE;
    v_driver_profile_id  UUID;
BEGIN
    SELECT * INTO v_trip FROM public.trips WHERE id = p_trip_id;

    -- Obtener profile_id del conductor
    SELECT profile_id INTO v_driver_profile_id
    FROM public.drivers WHERE id = v_trip.driver_id;

    IF p_method = 'balance' THEN
        -- Verificar saldo del pasajero
        SELECT * INTO v_passenger_wallet
        FROM public.wallets WHERE profile_id = v_trip.passenger_id;

        IF v_passenger_wallet.balance < p_amount THEN
            RETURN jsonb_build_object('success', false, 'error', 'insufficient_balance');
        END IF;

        -- Debitar pasajero
        UPDATE public.wallets
        SET balance = balance - p_amount
        WHERE profile_id = v_trip.passenger_id;

        INSERT INTO public.wallet_transactions
            (wallet_id, trip_id, type, amount, balance_before, balance_after, description)
        VALUES
            (v_passenger_wallet.id, p_trip_id, 'trip_payment', p_amount,
             v_passenger_wallet.balance, v_passenger_wallet.balance - p_amount,
             'Pago de viaje');
    END IF;

    -- Acreditar conductor (en ambos métodos, el conductor recibe en su wallet)
    SELECT * INTO v_driver_wallet
    FROM public.wallets WHERE profile_id = v_driver_profile_id;

    UPDATE public.wallets
    SET balance         = balance + p_amount,
        lifetime_earned = lifetime_earned + p_amount
    WHERE id = v_driver_wallet.id;

    INSERT INTO public.wallet_transactions
        (wallet_id, trip_id, type, amount, balance_before, balance_after, description)
    VALUES
        (v_driver_wallet.id, p_trip_id, 'trip_earning', p_amount,
         v_driver_wallet.balance, v_driver_wallet.balance + p_amount,
         'Ganancia de viaje');

    RETURN jsonb_build_object('success', true);
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;


-- >>> FILE: migrations/20240101000015_storage_buckets.sql
-- Crear buckets de Storage y sus políticas RLS

-- ══════════════════════════════════════════════════
-- Bucket: driver-documents (privado)
-- Almacena cédula, licencia y foto del vehículo del conductor
-- ══════════════════════════════════════════════════
INSERT INTO storage.buckets (id, name, public)
VALUES ('driver-documents', 'driver-documents', false)
ON CONFLICT (id) DO NOTHING;

-- ══════════════════════════════════════════════════
-- Bucket: avatars (público)
-- Almacena fotos de perfil de usuarios
-- ══════════════════════════════════════════════════
INSERT INTO storage.buckets (id, name, public)
VALUES ('avatars', 'avatars', true)
ON CONFLICT (id) DO NOTHING;

-- ══════════════════════════════════════════════════
-- Políticas para driver-documents
-- ══════════════════════════════════════════════════
CREATE POLICY "driver-documents: conductor sube sus propios archivos"
    ON storage.objects FOR INSERT
    WITH CHECK (
        bucket_id = 'driver-documents' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );

CREATE POLICY "driver-documents: conductor ve sus propios archivos"
    ON storage.objects FOR SELECT
    USING (
        bucket_id = 'driver-documents' AND (
            auth.uid()::text = (storage.foldername(name))[1]
            OR EXISTS (
                SELECT 1 FROM public.profiles
                WHERE id = auth.uid() AND role = 'admin'
            )
        )
    );

CREATE POLICY "driver-documents: conductor elimina sus propios archivos"
    ON storage.objects FOR DELETE
    USING (
        bucket_id = 'driver-documents' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );

-- ══════════════════════════════════════════════════
-- Políticas para avatars
-- ══════════════════════════════════════════════════
CREATE POLICY "avatars: acceso público de lectura"
    ON storage.objects FOR SELECT
    USING (bucket_id = 'avatars');

CREATE POLICY "avatars: usuario gestiona su propio avatar"
    ON storage.objects FOR INSERT
    WITH CHECK (
        bucket_id = 'avatars' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );

CREATE POLICY "avatars: usuario actualiza su propio avatar"
    ON storage.objects FOR UPDATE
    USING (
        bucket_id = 'avatars' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );

CREATE POLICY "avatars: usuario elimina su propio avatar"
    ON storage.objects FOR DELETE
    USING (
        bucket_id = 'avatars' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );


-- >>> FILE: migrations/20240101000016_trip_assignments.sql
CREATE TABLE public.trip_assignments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    trip_id UUID NOT NULL REFERENCES public.trips(id) ON DELETE CASCADE,
    driver_id UUID NOT NULL REFERENCES public.drivers(id),
    notified_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    response TEXT,
    responded_at TIMESTAMPTZ
);
CREATE INDEX idx_trip_assignments_trip ON public.trip_assignments(trip_id);

ALTER TABLE public.trip_assignments ENABLE ROW LEVEL SECURITY;

CREATE POLICY "trip_assignments: conductor ve las suyas"
    ON public.trip_assignments FOR SELECT
    USING (driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid()));

CREATE POLICY "trip_assignments: conductor actualiza su respuesta"
    ON public.trip_assignments FOR UPDATE
    USING (driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid()))
    WITH CHECK (driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid()));

CREATE POLICY "trip_assignments: admin ve todas"
    ON public.trip_assignments FOR SELECT
    USING (public.user_role() = 'admin');

-- Permite al conductor asignado (con una asignación pendiente de respuesta)
-- hacer UPDATE en trips para pasar de requested → accepted.
-- Sin esta política, driver_id es NULL en requested y la cláusula USING
-- de la política existente evaluaría FALSE, dejando el UPDATE sin efecto.
CREATE POLICY "trips: conductor acepta viaje asignado"
    ON public.trips FOR UPDATE
    USING (
        id IN (
            SELECT trip_id FROM public.trip_assignments
            WHERE driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
              AND response IS NULL
        )
        AND status = 'requested'
    )
    WITH CHECK (status = 'accepted');


-- >>> FILE: migrations/20240101000017_trip_status_update.sql
ALTER TYPE trip_status ADD VALUE IF NOT EXISTS 'no_driver_found';


-- >>> FILE: migrations/20240101000018_top_up_requests.sql
-- Fase D: Tabla de solicitudes de recarga de saldo
-- Esta migración SOLO crea la tabla nueva; no modifica tablas existentes.

CREATE TABLE public.top_up_requests (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id UUID NOT NULL REFERENCES public.profiles(id),
  amount NUMERIC(10,2) NOT NULL CHECK (amount >= 1.00 AND amount <= 100.00),
  method TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending','approved','rejected')),
  admin_notes TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_top_up_requests_user ON public.top_up_requests(user_id);
CREATE INDEX idx_top_up_requests_status ON public.top_up_requests(status);

ALTER TABLE public.top_up_requests ENABLE ROW LEVEL SECURITY;

-- Trigger para updated_at
CREATE TRIGGER top_up_requests_updated_at
    BEFORE UPDATE ON public.top_up_requests
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- RLS: el usuario ve sus propias solicitudes
CREATE POLICY "top_up: usuario ve las suyas"
  ON public.top_up_requests FOR SELECT
  USING (user_id = auth.uid());

-- RLS: el usuario puede crear su propia solicitud
CREATE POLICY "top_up: usuario crea solicitud"
  ON public.top_up_requests FOR INSERT
  WITH CHECK (user_id = auth.uid());

-- RLS: admin ve todas
CREATE POLICY "top_up: admin ve todas"
  ON public.top_up_requests FOR SELECT
  USING (public.user_role() = 'admin');

-- RLS: admin puede actualizar (aprobar/rechazar)
CREATE POLICY "top_up: admin actualiza"
  ON public.top_up_requests FOR UPDATE
  USING (public.user_role() = 'admin');


-- >>> FILE: migrations/20240101000019_approve_top_up_rpc.sql
-- Fase D: Función RPC para aprobar solicitudes de recarga de forma atómica.
-- Usa SECURITY DEFINER para bypassear RLS (ejecutada con privilegios del owner).
-- Seguridad:
--  * Solo la puede ejecutar el panel admin (service_role) o un admin autenticado.
--  * El usuario y el monto se derivan de la fila de top_up_requests, nunca de parámetros.
--  * Solo se puede aprobar una solicitud en estado 'pending' (una sola vez).

CREATE OR REPLACE FUNCTION public.approve_top_up_request(
  p_request_id UUID
) RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_jwt_role   TEXT;
  v_is_admin   BOOLEAN;
  v_user_id    UUID;
  v_amount     NUMERIC;
  v_status     TEXT;
  v_wallet_id  UUID;
  v_balance_before NUMERIC;
BEGIN
  -- Verificar el llamador: service_role (panel admin) o perfil con rol admin.
  v_jwt_role := COALESCE(
    NULLIF(current_setting('request.jwt.claims', true), '')
      ::json ->> 'role',
    ''
  );

  SELECT role = 'admin' INTO v_is_admin
  FROM public.profiles WHERE id = auth.uid();

  IF v_jwt_role IS DISTINCT FROM 'service_role' AND COALESCE(v_is_admin, FALSE) IS NOT TRUE THEN
    RAISE EXCEPTION 'Solo un administrador puede aprobar recargas';
  END IF;

  -- Cargar y bloquear la solicitud: el monto y el usuario salen de la fila.
  SELECT user_id, amount, status
    INTO v_user_id, v_amount, v_status
  FROM public.top_up_requests
  WHERE id = p_request_id
  FOR UPDATE;

  IF v_user_id IS NULL THEN
    RAISE EXCEPTION 'Solicitud de recarga no encontrada';
  END IF;

  IF v_status <> 'pending' THEN
    RAISE EXCEPTION 'La solicitud ya fue procesada (estado: %)', v_status;
  END IF;

  -- Bloquear la fila del wallet para evitar condiciones de carrera
  SELECT id, balance INTO v_wallet_id, v_balance_before
  FROM public.wallets WHERE profile_id = v_user_id FOR UPDATE;

  IF v_wallet_id IS NULL THEN
    RAISE EXCEPTION 'Wallet no encontrada para el usuario %', v_user_id;
  END IF;

  -- Actualizar el saldo del wallet
  UPDATE public.wallets
  SET balance = balance + v_amount, updated_at = NOW()
  WHERE id = v_wallet_id;

  -- Registrar la transacción
  INSERT INTO public.wallet_transactions (wallet_id, type, amount, balance_before, balance_after, description)
  VALUES (v_wallet_id, 'top_up', v_amount, v_balance_before, v_balance_before + v_amount, 'Recarga aprobada por administrador');

  -- Actualizar el estado de la solicitud
  UPDATE public.top_up_requests
  SET status = 'approved', updated_at = NOW()
  WHERE id = p_request_id;
END;
$$;

-- El RPC solo debe ser alcanzable por el panel (service_role) o un admin autenticado.
REVOKE EXECUTE ON FUNCTION public.approve_top_up_request(UUID) FROM anon, authenticated;


-- >>> FILE: migrations/20240101000020_find_nearby_drivers_params.sql
-- Fase D: Corrige find_nearby_drivers para que la Edge Function assign-driver
-- funcione correctamente:
--  1. Los parámetros ahora coinciden con los nombres que envía assign-driver
--     (lat, lng, vehicle_type_param, radius_km).
--  2. Retorna id, full_name y fcm_token del conductor, necesarios para
--     registrar la asignación, enviar FCM al conductor y notificar al pasajero.

DROP FUNCTION IF EXISTS public.find_nearby_drivers(DOUBLE PRECISION, DOUBLE PRECISION, vehicle_type, DOUBLE PRECISION, INTEGER);

CREATE OR REPLACE FUNCTION public.find_nearby_drivers(
    lat                DOUBLE PRECISION,
    lng                DOUBLE PRECISION,
    vehicle_type_param vehicle_type,
    radius_km          DOUBLE PRECISION DEFAULT 5.0,
    result_limit       INTEGER DEFAULT 10
)
RETURNS TABLE(
    id            UUID,
    profile_id    UUID,
    full_name     TEXT,
    fcm_token     TEXT,
    distance_km   NUMERIC,
    avg_rating    NUMERIC,
    license_plate TEXT
) AS $$
BEGIN
    RETURN QUERY
    WITH candidates AS (
        SELECT
            d.id,
            d.profile_id,
            p.full_name,
            p.fcm_token,
            ROUND(
                (6371 * ACOS(
                    COS(RADIANS(lat)) * COS(RADIANS(d.current_lat)) *
                    COS(RADIANS(d.current_lng) - RADIANS(lng)) +
                    SIN(RADIANS(lat)) * SIN(RADIANS(d.current_lat))
                ))::NUMERIC, 3
            ) AS distance_km,
            d.avg_rating,
            d.license_plate
        FROM public.drivers d
        JOIN public.profiles p ON p.id = d.profile_id
        WHERE d.is_online = TRUE
          AND d.status = 'approved'
          AND d.vehicle_type = vehicle_type_param
          AND d.current_lat IS NOT NULL
          AND d.current_lng IS NOT NULL
          -- Bounding box rápido antes de Haversine completo
          AND d.current_lat BETWEEN lat - (radius_km / 111.0)
                                AND lat + (radius_km / 111.0)
          AND d.current_lng BETWEEN lng - (radius_km / (111.0 * COS(RADIANS(lat))))
                                AND lng + (radius_km / (111.0 * COS(RADIANS(lat))))
          -- Solo conductores sin viaje activo
          AND d.id NOT IN (
              SELECT driver_id FROM public.trips
              WHERE status IN ('accepted', 'driver_arrived', 'in_progress')
                AND driver_id IS NOT NULL
          )
    )
    SELECT
        id, profile_id, full_name, fcm_token,
        distance_km, avg_rating, license_plate
    FROM candidates
    -- Filtro exacto: la distancia Haversine debe respetar el radio pedido
    -- (el bounding box por sí solo permite hasta ~1.4x el radio).
    WHERE distance_km <= radius_km
    ORDER BY distance_km ASC
    LIMIT result_limit;
END;
$$ LANGUAGE plpgsql STABLE;


-- >>> FILE: migrations/20240101000021_fix_rls_recursion.sql
-- Corrige recursión infinita en políticas RLS entre profiles, drivers y trips

CREATE OR REPLACE FUNCTION public.user_role()
RETURNS public.user_role
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT role FROM public.profiles WHERE id = auth.uid();
$$;

CREATE OR REPLACE FUNCTION public.current_driver_id()
RETURNS UUID
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT id FROM public.drivers WHERE profile_id = auth.uid() LIMIT 1;
$$;

CREATE OR REPLACE FUNCTION public.driver_current_status(p_driver_id UUID)
RETURNS public.driver_status
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT status FROM public.drivers WHERE id = p_driver_id;
$$;

CREATE OR REPLACE FUNCTION public.passenger_active_driver_ids()
RETURNS SETOF UUID
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT driver_id FROM public.trips
    WHERE passenger_id = auth.uid()
      AND driver_id IS NOT NULL
      AND status IN ('accepted', 'driver_arrived', 'in_progress');
$$;

CREATE OR REPLACE FUNCTION public.passenger_active_driver_profile_ids()
RETURNS SETOF UUID
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT d.profile_id
    FROM public.drivers d
    JOIN public.trips t ON t.driver_id = d.id
    WHERE t.passenger_id = auth.uid()
      AND t.status IN ('accepted', 'driver_arrived', 'in_progress');
$$;

GRANT EXECUTE ON FUNCTION public.user_role() TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.current_driver_id() TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.driver_current_status(UUID) TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.passenger_active_driver_ids() TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.passenger_active_driver_profile_ids() TO authenticated, anon;

-- Recrear políticas sin recursión
DROP POLICY IF EXISTS "profiles: pasajero ve perfil básico de conductor en viaje activo" ON public.profiles;
CREATE POLICY "profiles: pasajero ve perfil básico de conductor en viaje activo"
    ON public.profiles FOR SELECT
    USING (
        public.user_role() = 'passenger'
        AND id IN (SELECT public.passenger_active_driver_profile_ids())
    );

DROP POLICY IF EXISTS "drivers: pasajero ve conductor asignado" ON public.drivers;
CREATE POLICY "drivers: pasajero ve conductor asignado"
    ON public.drivers FOR SELECT
    USING (id IN (SELECT public.passenger_active_driver_ids()));

DROP POLICY IF EXISTS "drivers: conductor actualiza su estado" ON public.drivers;
CREATE POLICY "drivers: conductor actualiza su estado"
    ON public.drivers FOR UPDATE
    USING (profile_id = auth.uid())
    WITH CHECK (
        profile_id = auth.uid()
        AND status = public.driver_current_status(drivers.id)
    );

DROP POLICY IF EXISTS "vehicles: conductor ve sus propios vehículos" ON public.vehicles;
CREATE POLICY "vehicles: conductor ve sus propios vehículos"
    ON public.vehicles FOR SELECT
    USING (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "vehicles: conductor inserta sus propios vehículos" ON public.vehicles;
CREATE POLICY "vehicles: conductor inserta sus propios vehículos"
    ON public.vehicles FOR INSERT
    WITH CHECK (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "trips: conductor ve viajes asignados o disponibles" ON public.trips;
CREATE POLICY "trips: conductor ve viajes asignados o disponibles"
    ON public.trips FOR SELECT
    USING (driver_id = public.current_driver_id() OR status = 'requested');

DROP POLICY IF EXISTS "trips: conductor actualiza estado" ON public.trips;
CREATE POLICY "trips: conductor actualiza estado"
    ON public.trips FOR UPDATE
    USING (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "trip_locations: partes del viaje pueden ver" ON public.trip_locations;
CREATE POLICY "trip_locations: partes del viaje pueden ver"
    ON public.trip_locations FOR SELECT
    USING (
        trip_id IN (
            SELECT id FROM public.trips
            WHERE passenger_id = auth.uid()
               OR driver_id = public.current_driver_id()
        )
    );

DROP POLICY IF EXISTS "trip_locations: conductor inserta su ubicación" ON public.trip_locations;
CREATE POLICY "trip_locations: conductor inserta su ubicación"
    ON public.trip_locations FOR INSERT
    WITH CHECK (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "ratings: usuario califica su propio viaje" ON public.ratings;
CREATE POLICY "ratings: usuario califica su propio viaje"
    ON public.ratings FOR INSERT
    WITH CHECK (
        rater_id = auth.uid()
        AND trip_id IN (
            SELECT id FROM public.trips
            WHERE passenger_id = auth.uid()
               OR driver_id = public.current_driver_id()
        )
    );

-- Permisos base del esquema public para roles de Supabase (RLS sigue controlando qué filas ve cada usuario)
GRANT USAGE ON SCHEMA public TO anon, authenticated, service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO authenticated, service_role;
GRANT SELECT ON public.fare_config TO anon;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO authenticated, service_role;


-- >>> FILE: migrations/20240101000022_indexes_and_constraints.sql
-- Fase 4: Índices compuestos de rendimiento e idempotencia de pagos

-- 1. Idempotencia a nivel de DB: un viaje no puede generar dos cobros ni dos ganancias
CREATE UNIQUE INDEX IF NOT EXISTS idx_wallet_tx_unique_trip_settlement
    ON public.wallet_transactions(trip_id, type)
    WHERE trip_id IS NOT NULL AND type IN ('trip_payment', 'trip_earning');

-- 2. Consultas frecuentes de viajes por conductor/estado y por pasajero/fecha
CREATE INDEX IF NOT EXISTS idx_trips_driver_status
    ON public.trips(driver_id, status)
    WHERE driver_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_trips_passenger_requested
    ON public.trips(passenger_id, requested_at DESC);

-- 3. Búsqueda de conductores en línea por tipo de vehículo y última actualización GPS
CREATE INDEX IF NOT EXISTS idx_drivers_online_type_updated
    ON public.drivers(vehicle_type, location_updated_at DESC)
    WHERE is_online = TRUE AND status = 'approved';

-- 4. Seguimiento de asignaciones por viaje y respuesta
CREATE INDEX IF NOT EXISTS idx_trip_assignments_trip_response
    ON public.trip_assignments(trip_id, response);

-- 5. Constraints de integridad de tarifas en trips
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'trips_fares_non_negative'
    ) THEN
        ALTER TABLE public.trips
            ADD CONSTRAINT trips_fares_non_negative
            CHECK (
                (calculated_fare IS NULL OR calculated_fare >= 0)
                AND (final_fare IS NULL OR final_fare >= 0)
            );
    END IF;
END $$;


-- >>> FILE: migrations/20240101000023_add_taxi_plus.sql
-- Agrega categoría real 'taxi_plus' para separar Taxi normal de Taxi Plus con tarifa y conductores propios
ALTER TYPE public.vehicle_type ADD VALUE IF NOT EXISTS 'taxi_plus';

-- Tarifa inicial para Taxi Plus (Loja, Ecuador - USD)
INSERT INTO public.fare_config (vehicle_type, base_fare, per_km, per_minute, minimum_fare)
VALUES ('taxi_plus', 2.00, 0.85, 0.15, 3.50)
ON CONFLICT (vehicle_type) DO NOTHING;


-- >>> FILE: migrations/20240101000024_anonymous_ratings.sql
-- Calificaciones mutuas ANÓNIMAS (conductor <-> pasajero)
-- 1) Agregar promedio de calificación a profiles (para pasajeros)
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS avg_rating NUMERIC(3,2) NOT NULL DEFAULT 5.00;

-- 2) Actualizar trigger de promedio para que recalcule tanto drivers.avg_rating como profiles.avg_rating
CREATE OR REPLACE FUNCTION public.update_avg_rating_on_insert()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_avg NUMERIC(3,2);
BEGIN
    SELECT ROUND(AVG(stars)::NUMERIC, 2)
    INTO v_avg
    FROM public.ratings
    WHERE rated_id = NEW.rated_id;

    UPDATE public.profiles
    SET avg_rating = COALESCE(v_avg, 5.00)
    WHERE id = NEW.rated_id;

    UPDATE public.drivers
    SET avg_rating = COALESCE(v_avg, 5.00)
    WHERE profile_id = NEW.rated_id;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ratings_update_avg ON public.ratings;
CREATE TRIGGER trg_ratings_update_avg
    AFTER INSERT OR UPDATE ON public.ratings
    FOR EACH ROW
    EXECUTE FUNCTION public.update_avg_rating_on_insert();

-- 3) Garantizar anonimato por RLS: nadie puede leer quién lo calificó (solo admin o el propio autor)
DROP POLICY IF EXISTS "ratings: usuario ve sus propias calificaciones" ON public.ratings;
DROP POLICY IF EXISTS "ratings: calificaciones anonimas solo autor o admin" ON public.ratings;
CREATE POLICY "ratings: calificaciones anonimas solo autor o admin"
    ON public.ratings
    FOR SELECT
    USING (rater_id = auth.uid() OR public.user_role() = 'admin');


-- >>> FILE: migrations/20240101000025_ten_star_ratings.sql
-- Sistema de calificaciones de 1 a 10 estrellas para pasajeros y conductores
-- Todos inician en 10.00 estrellas y las malas reseñas reducen el promedio automáticamente.

-- 1) Ampliar la restricción CHECK de ratings.stars de 1..5 a 1..10
DO $$
DECLARE
    v_constraint_name TEXT;
BEGIN
    SELECT conname
    INTO v_constraint_name
    FROM pg_constraint
    WHERE conrelid = 'public.ratings'::regclass
      AND contype = 'c'
      AND pg_get_constraintdef(oid) ILIKE '%stars%';

    IF v_constraint_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE public.ratings DROP CONSTRAINT %I', v_constraint_name);
    END IF;
END $$;

ALTER TABLE public.ratings
    ADD CONSTRAINT ratings_stars_check CHECK (stars BETWEEN 1 AND 10);

-- 2) Ampliar precisión de avg_rating a NUMERIC(4,2) (para soportar 10.00) y fijar DEFAULT 10.00
ALTER TABLE public.profiles
    ALTER COLUMN avg_rating TYPE NUMERIC(4,2),
    ALTER COLUMN avg_rating SET DEFAULT 10.00;

ALTER TABLE public.drivers
    ALTER COLUMN avg_rating TYPE NUMERIC(4,2),
    ALTER COLUMN avg_rating SET DEFAULT 10.00;

-- 3) Inicializar en 10.00 a todos los usuarios y conductores que aún no tienen calificaciones
UPDATE public.profiles
SET avg_rating = 10.00
WHERE id NOT IN (SELECT DISTINCT rated_id FROM public.ratings);

UPDATE public.drivers
SET avg_rating = 10.00
WHERE profile_id NOT IN (SELECT DISTINCT rated_id FROM public.ratings);

-- 4) Recalcular promedio partiendo desde la base inicial de 10.00 estrellas:
--    - Con 10 estrellas se mantiene en 10.00
--    - Con reseñas bajas (ej. maltrato, exceso de velocidad, uso de teléfono) baja progresivamente
CREATE OR REPLACE FUNCTION public.update_avg_rating_on_insert()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_avg NUMERIC(4,2);
BEGIN
    SELECT ROUND(((10.00 + SUM(stars)) / (1 + COUNT(*)))::NUMERIC, 2)
    INTO v_avg
    FROM public.ratings
    WHERE rated_id = NEW.rated_id;

    UPDATE public.profiles
    SET avg_rating = COALESCE(v_avg, 10.00)
    WHERE id = NEW.rated_id;

    UPDATE public.drivers
    SET avg_rating = COALESCE(v_avg, 10.00)
    WHERE profile_id = NEW.rated_id;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ratings_update_avg ON public.ratings;
CREATE TRIGGER trg_ratings_update_avg
    AFTER INSERT OR UPDATE ON public.ratings
    FOR EACH ROW
    EXECUTE FUNCTION public.update_avg_rating_on_insert();


-- >>> FILE: migrations/20240101000026_trip_pin_verification.sql
-- Verificación por PIN de 4 dígitos al abordar el viaje (Conductor <-> Pasajero)
ALTER TABLE public.trips
    ADD COLUMN IF NOT EXISTS pin_code VARCHAR(4),
    ADD COLUMN IF NOT EXISTS pin_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- Generar automáticamente un PIN de 4 dígitos al crear un viaje si el pasajero no envió uno propio
CREATE OR REPLACE FUNCTION public.assign_default_trip_pin()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NEW.pin_code IS NULL OR length(trim(NEW.pin_code)) <> 4 THEN
        NEW.pin_code := lpad(floor(random() * 10000)::int::text, 4, '0');
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_trips_assign_pin ON public.trips;
CREATE TRIGGER trg_trips_assign_pin
    BEFORE INSERT ON public.trips
    FOR EACH ROW
    EXECUTE FUNCTION public.assign_default_trip_pin();


-- >>> FILE: migrations/20240101000027_wallet_recharges_withdrawals.sql
-- Sistema completo de Billetera: Recargas (Pasajero), Retiros (Conductor),
-- Ajustes globales, Comprobantes privados (receipts) y RPCs transaccionales idempotentes.

-- 1) Extender transaction_type ENUM sin romper tipos existentes
ALTER TYPE public.transaction_type ADD VALUE IF NOT EXISTS 'withdrawal';
ALTER TYPE public.transaction_type ADD VALUE IF NOT EXISTS 'withdrawal_reversal';
ALTER TYPE public.transaction_type ADD VALUE IF NOT EXISTS 'commission';
ALTER TYPE public.transaction_type ADD VALUE IF NOT EXISTS 'adjustment';

-- 2) Agregar ref_id a wallet_transactions para trazabilidad con recargas/retiros
ALTER TABLE public.wallet_transactions
    ADD COLUMN IF NOT EXISTS ref_id UUID;

CREATE INDEX IF NOT EXISTS idx_wallet_tx_ref_id
    ON public.wallet_transactions(ref_id)
    WHERE ref_id IS NOT NULL;

-- 3) Guardar datos bancarios del conductor en profiles para próximos retiros
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS bank_name           TEXT,
    ADD COLUMN IF NOT EXISTS bank_account_type   TEXT,
    ADD COLUMN IF NOT EXISTS bank_account_number TEXT,
    ADD COLUMN IF NOT EXISTS bank_holder_id      TEXT;

-- 4) Configuración global de billetera (cuentas de Jagoo, mínimo retiro, máximo recarga)
CREATE TABLE IF NOT EXISTS public.wallet_settings (
    id              INTEGER       PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    bank_accounts   JSONB         NOT NULL DEFAULT '[
        {
            "bank": "Banco Pichincha",
            "account_type": "Corriente",
            "account_number": "2200012345",
            "holder_name": "Jagoo Ride Ecuador",
            "holder_id": "1191790001001"
        }
    ]'::jsonb,
    min_withdrawal  NUMERIC(10,2) NOT NULL DEFAULT 5.00 CHECK (min_withdrawal >= 1.00),
    max_recharge    NUMERIC(10,2) NOT NULL DEFAULT 100.00 CHECK (max_recharge >= 5.00),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_by      UUID          REFERENCES public.profiles(id)
);

INSERT INTO public.wallet_settings (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

ALTER TABLE public.wallet_settings ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "wallet_settings: autenticados leen" ON public.wallet_settings;
CREATE POLICY "wallet_settings: autenticados leen"
    ON public.wallet_settings FOR SELECT
    TO authenticated
    USING (TRUE);

DROP POLICY IF EXISTS "wallet_settings: solo admin edita" ON public.wallet_settings;
CREATE POLICY "wallet_settings: solo admin edita"
    ON public.wallet_settings FOR ALL
    USING (public.user_role() = 'admin')
    WITH CHECK (public.user_role() = 'admin');

-- 5) Extender top_up_requests (recargas) con referencia, comprobante y auditoría
ALTER TABLE public.top_up_requests
    ADD COLUMN IF NOT EXISTS reference     TEXT,
    ADD COLUMN IF NOT EXISTS receipt_url   TEXT,
    ADD COLUMN IF NOT EXISTS reject_reason TEXT,
    ADD COLUMN IF NOT EXISTS reviewed_by   UUID REFERENCES public.profiles(id),
    ADD COLUMN IF NOT EXISTS reviewed_at   TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_top_up_requests_created
    ON public.top_up_requests(created_at DESC);

-- Permitir rango dinámico controlado por trigger (manteniendo amount > 0)
DO $$
DECLARE
    v_constraint_name TEXT;
BEGIN
    SELECT conname
    INTO v_constraint_name
    FROM pg_constraint
    WHERE conrelid = 'public.top_up_requests'::regclass
      AND contype = 'c'
      AND pg_get_constraintdef(oid) ILIKE '%amount%';

    IF v_constraint_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE public.top_up_requests DROP CONSTRAINT %I', v_constraint_name);
    END IF;
END $$;

ALTER TABLE public.top_up_requests
    ADD CONSTRAINT top_up_requests_amount_positive CHECK (amount > 0);

-- Validar rango dinámico de recarga según wallet_settings.max_recharge
CREATE OR REPLACE FUNCTION public.validate_top_up_request_amount()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_max_recharge NUMERIC(10,2);
BEGIN
    SELECT COALESCE(max_recharge, 100.00) INTO v_max_recharge
    FROM public.wallet_settings WHERE id = 1;

    IF NEW.amount IS NULL OR NEW.amount <= 0 OR NEW.amount > COALESCE(v_max_recharge, 100.00) THEN
        RAISE EXCEPTION 'El monto de recarga debe ser mayor a $0 y máximo $%', COALESCE(v_max_recharge, 100.00);
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_validate_top_up_request ON public.top_up_requests;
CREATE TRIGGER trg_validate_top_up_request
    BEFORE INSERT ON public.top_up_requests
    FOR EACH ROW EXECUTE FUNCTION public.validate_top_up_request_amount();

-- Asegurar que el usuario solo cree recargas en estado 'pending' y no pueda modificarlas luego
DROP POLICY IF EXISTS "top_up: usuario crea solicitud" ON public.top_up_requests;
CREATE POLICY "top_up: usuario crea solicitud"
    ON public.top_up_requests FOR INSERT
    WITH CHECK (
        user_id = auth.uid()
        AND status = 'pending'
        AND reviewed_by IS NULL
        AND reviewed_at IS NULL
    );

-- 6) Tabla de solicitudes de retiro para conductores
CREATE TABLE IF NOT EXISTS public.withdrawal_requests (
    id               UUID          PRIMARY KEY DEFAULT uuid_generate_v4(),
    driver_id        UUID          NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    amount           NUMERIC(10,2) NOT NULL CHECK (amount >= 1.00),
    bank             TEXT          NOT NULL,
    account_type     TEXT          NOT NULL CHECK (account_type IN ('ahorros', 'corriente')),
    account_number   TEXT          NOT NULL,
    holder_id_number TEXT          NOT NULL,
    status           TEXT          NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'paid', 'rejected')),
    receipt_url      TEXT,
    reject_reason    TEXT,
    reviewed_by      UUID          REFERENCES public.profiles(id),
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    reviewed_at      TIMESTAMPTZ,
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_withdrawal_requests_driver
    ON public.withdrawal_requests(driver_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_withdrawal_requests_status
    ON public.withdrawal_requests(status, created_at DESC);

ALTER TABLE public.withdrawal_requests ENABLE ROW LEVEL SECURITY;

DROP TRIGGER IF EXISTS withdrawal_requests_updated_at ON public.withdrawal_requests;
CREATE TRIGGER withdrawal_requests_updated_at
    BEFORE UPDATE ON public.withdrawal_requests
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

DROP POLICY IF EXISTS "withdrawals: conductor ve las suyas" ON public.withdrawal_requests;
CREATE POLICY "withdrawals: conductor ve las suyas"
    ON public.withdrawal_requests FOR SELECT
    USING (driver_id = auth.uid());

DROP POLICY IF EXISTS "withdrawals: admin ve todas" ON public.withdrawal_requests;
CREATE POLICY "withdrawals: admin ve todas"
    ON public.withdrawal_requests FOR SELECT
    USING (public.user_role() = 'admin');

-- Nota: INSERT y UPDATE sobre withdrawal_requests solo ocurren vía RPCs SECURITY DEFINER.

-- 7) Bucket privado 'receipts' para comprobantes de recarga y pagos de retiro
INSERT INTO storage.buckets (id, name, public)
VALUES ('receipts', 'receipts', false)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "receipts: usuario sube su comprobante" ON storage.objects;
CREATE POLICY "receipts: usuario sube su comprobante"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'receipts'
        AND auth.uid()::text = (storage.foldername(name))[1]
    );

DROP POLICY IF EXISTS "receipts: usuario ve sus comprobantes" ON storage.objects;
CREATE POLICY "receipts: usuario ve sus comprobantes"
    ON storage.objects FOR SELECT
    TO authenticated
    USING (
        bucket_id = 'receipts' AND (
            auth.uid()::text = (storage.foldername(name))[1]
            OR public.user_role() = 'admin'
            OR EXISTS (
                SELECT 1 FROM public.withdrawal_requests wr
                WHERE wr.driver_id = auth.uid()
                  AND wr.receipt_url = name
            )
        )
    );

DROP POLICY IF EXISTS "receipts: admin gestiona comprobantes" ON storage.objects;
CREATE POLICY "receipts: admin gestiona comprobantes"
    ON storage.objects FOR ALL
    TO authenticated
    USING (bucket_id = 'receipts' AND public.user_role() = 'admin')
    WITH CHECK (bucket_id = 'receipts' AND public.user_role() = 'admin');

-- 8) Helper interno para validar rol admin (acepta service_role o usuario admin)
CREATE OR REPLACE FUNCTION public._assert_wallet_admin(p_admin_id UUID DEFAULT NULL)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_jwt_role   TEXT;
    v_caller_id  UUID;
    v_is_admin   BOOLEAN;
BEGIN
    v_jwt_role := COALESCE(
        NULLIF(current_setting('request.jwt.claims', true), '')::json ->> 'role',
        ''
    );

    v_caller_id := COALESCE(auth.uid(), p_admin_id);

    IF v_jwt_role = 'service_role' THEN
        RETURN v_caller_id;
    END IF;

    SELECT role = 'admin' INTO v_is_admin
    FROM public.profiles
    WHERE id = auth.uid();

    IF COALESCE(v_is_admin, FALSE) IS NOT TRUE THEN
        RAISE EXCEPTION 'Solo un administrador puede ejecutar esta operación';
    END IF;

    RETURN auth.uid();
END;
$$;

REVOKE ALL ON FUNCTION public._assert_wallet_admin(UUID) FROM PUBLIC;

-- 9) RPC: approve_recharge(request_id, admin_id)
CREATE OR REPLACE FUNCTION public.approve_recharge(
    p_request_id UUID,
    p_admin_id   UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_admin_id       UUID;
    v_req            public.top_up_requests%ROWTYPE;
    v_max_recharge   NUMERIC(10,2);
    v_wallet_id      UUID;
    v_balance_before NUMERIC(12,2);
    v_balance_after  NUMERIC(12,2);
BEGIN
    v_admin_id := public._assert_wallet_admin(p_admin_id);

    SELECT COALESCE(max_recharge, 100.00) INTO v_max_recharge
    FROM public.wallet_settings WHERE id = 1;

    SELECT * INTO v_req
    FROM public.top_up_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF v_req.id IS NULL THEN
        RAISE EXCEPTION 'Solicitud de recarga no encontrada';
    END IF;

    IF v_req.status <> 'pending' THEN
        RAISE EXCEPTION 'Esta solicitud ya fue procesada (estado actual: %)', v_req.status;
    END IF;

    IF v_req.amount <= 0 OR v_req.amount > COALESCE(v_max_recharge, 100.00) THEN
        RAISE EXCEPTION 'Monto fuera de rango permitido ($0.01 - $%)', COALESCE(v_max_recharge, 100.00);
    END IF;

    -- Obtener o crear wallet y bloquear fila
    INSERT INTO public.wallets (profile_id, balance)
    VALUES (v_req.user_id, 0.00)
    ON CONFLICT (profile_id) DO NOTHING;

    SELECT id, balance INTO v_wallet_id, v_balance_before
    FROM public.wallets
    WHERE profile_id = v_req.user_id
    FOR UPDATE;

    v_balance_after := v_balance_before + v_req.amount;

    UPDATE public.wallets
    SET balance = v_balance_after,
        updated_at = NOW()
    WHERE id = v_wallet_id;

    INSERT INTO public.wallet_transactions (
        wallet_id, type, amount, balance_before, balance_after, ref_id, description
    ) VALUES (
        v_wallet_id,
        'top_up',
        v_req.amount,
        v_balance_before,
        v_balance_after,
        p_request_id,
        'Recarga aprobada (' || v_req.method || COALESCE(' · Ref: ' || v_req.reference, '') || ')'
    );

    UPDATE public.top_up_requests
    SET status = 'approved',
        reviewed_by = v_admin_id,
        reviewed_at = NOW(),
        updated_at = NOW()
    WHERE id = p_request_id;

    INSERT INTO public.notifications (user_id, title, body, type, data)
    VALUES (
        v_req.user_id,
        'Recarga aprobada',
        'Tu recarga de $' || to_char(v_req.amount, 'FM999990.00') || ' fue aprobada. Nuevo saldo: $' || to_char(v_balance_after, 'FM999990.00'),
        'recharge_approved',
        jsonb_build_object('request_id', p_request_id, 'amount', v_req.amount, 'balance_after', v_balance_after)
    );

    RETURN jsonb_build_object(
        'success', true,
        'user_id', v_req.user_id,
        'amount', v_req.amount,
        'balance_after', v_balance_after
    );
END;
$$;

REVOKE ALL ON FUNCTION public.approve_recharge(UUID, UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.approve_recharge(UUID, UUID) TO authenticated, service_role;

-- Mantener compatibilidad con approve_top_up_request(UUID) existente
CREATE OR REPLACE FUNCTION public.approve_top_up_request(p_request_id UUID)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    PERFORM public.approve_recharge(p_request_id, auth.uid());
END;
$$;

REVOKE EXECUTE ON FUNCTION public.approve_top_up_request(UUID) FROM anon, authenticated;

-- 10) RPC: reject_recharge(request_id, reason, admin_id)
CREATE OR REPLACE FUNCTION public.reject_recharge(
    p_request_id UUID,
    p_reason     TEXT,
    p_admin_id   UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_admin_id UUID;
    v_req      public.top_up_requests%ROWTYPE;
    v_reason   TEXT;
BEGIN
    v_admin_id := public._assert_wallet_admin(p_admin_id);
    v_reason := NULLIF(trim(COALESCE(p_reason, '')), '');

    IF v_reason IS NULL THEN
        RAISE EXCEPTION 'Debes ingresar el motivo del rechazo';
    END IF;

    SELECT * INTO v_req
    FROM public.top_up_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF v_req.id IS NULL THEN
        RAISE EXCEPTION 'Solicitud de recarga no encontrada';
    END IF;

    IF v_req.status <> 'pending' THEN
        RAISE EXCEPTION 'Esta solicitud ya fue procesada (estado actual: %)', v_req.status;
    END IF;

    UPDATE public.top_up_requests
    SET status = 'rejected',
        reject_reason = v_reason,
        admin_notes = v_reason,
        reviewed_by = v_admin_id,
        reviewed_at = NOW(),
        updated_at = NOW()
    WHERE id = p_request_id;

    INSERT INTO public.notifications (user_id, title, body, type, data)
    VALUES (
        v_req.user_id,
        'Recarga rechazada',
        'Tu recarga de $' || to_char(v_req.amount, 'FM999990.00') || ' fue rechazada. Motivo: ' || v_reason,
        'recharge_rejected',
        jsonb_build_object('request_id', p_request_id, 'reason', v_reason)
    );

    RETURN jsonb_build_object('success', true, 'user_id', v_req.user_id, 'amount', v_req.amount);
END;
$$;

REVOKE ALL ON FUNCTION public.reject_recharge(UUID, TEXT, UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.reject_recharge(UUID, TEXT, UUID) TO authenticated, service_role;

-- 11) RPC: request_withdrawal(amount, datos bancarios) -> conductor autenticado
CREATE OR REPLACE FUNCTION public.request_withdrawal(
    p_amount           NUMERIC,
    p_bank             TEXT,
    p_account_type     TEXT,
    p_account_number   TEXT,
    p_holder_id_number TEXT
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid            UUID := auth.uid();
    v_role           user_role;
    v_min_withdrawal NUMERIC(10,2);
    v_wallet_id      UUID;
    v_balance_before NUMERIC(12,2);
    v_balance_after  NUMERIC(12,2);
    v_pending_count  INTEGER;
    v_withdrawal_id  UUID;
    v_bank           TEXT := trim(COALESCE(p_bank, ''));
    v_acc_type       TEXT := lower(trim(COALESCE(p_account_type, '')));
    v_acc_num        TEXT := trim(COALESCE(p_account_number, ''));
    v_holder_id      TEXT := trim(COALESCE(p_holder_id_number, ''));
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Usuario no autenticado';
    END IF;

    SELECT role INTO v_role FROM public.profiles WHERE id = v_uid;
    IF v_role IS DISTINCT FROM 'driver' THEN
        RAISE EXCEPTION 'Solo los conductores pueden solicitar retiros';
    END IF;

    SELECT COALESCE(min_withdrawal, 5.00) INTO v_min_withdrawal
    FROM public.wallet_settings WHERE id = 1;

    IF p_amount IS NULL OR p_amount <= 0 THEN
        RAISE EXCEPTION 'El monto debe ser mayor a $0.00';
    END IF;

    IF p_amount < COALESCE(v_min_withdrawal, 5.00) THEN
        RAISE EXCEPTION 'El monto mínimo de retiro es $%', COALESCE(v_min_withdrawal, 5.00);
    END IF;

    IF length(v_bank) < 2 OR length(v_acc_num) < 5 OR length(v_holder_id) < 8 THEN
        RAISE EXCEPTION 'Completa correctamente todos los datos bancarios';
    END IF;

    IF v_acc_type NOT IN ('ahorros', 'corriente') THEN
        RAISE EXCEPTION 'Tipo de cuenta inválido (debe ser ahorros o corriente)';
    END IF;

    -- Bloquear wallet del conductor para evitar race conditions
    INSERT INTO public.wallets (profile_id, balance)
    VALUES (v_uid, 0.00)
    ON CONFLICT (profile_id) DO NOTHING;

    SELECT id, balance INTO v_wallet_id, v_balance_before
    FROM public.wallets
    WHERE profile_id = v_uid
    FOR UPDATE;

    -- Validar que no tenga otro retiro pendiente
    SELECT COUNT(*) INTO v_pending_count
    FROM public.withdrawal_requests
    WHERE driver_id = v_uid AND status = 'pending';

    IF v_pending_count > 0 THEN
        RAISE EXCEPTION 'Ya tienes un retiro pendiente en revisión';
    END IF;

    IF v_balance_before < p_amount THEN
        RAISE EXCEPTION 'Saldo disponible insuficiente (disponible: $%)', to_char(v_balance_before, 'FM999990.00');
    END IF;

    v_balance_after := v_balance_before - p_amount;

    -- Descontar (bloquear) saldo disponible
    UPDATE public.wallets
    SET balance = v_balance_after,
        updated_at = NOW()
    WHERE id = v_wallet_id;

    -- Crear solicitud de retiro
    INSERT INTO public.withdrawal_requests (
        driver_id, amount, bank, account_type, account_number, holder_id_number, status
    ) VALUES (
        v_uid, p_amount, v_bank, v_acc_type, v_acc_num, v_holder_id, 'pending'
    )
    RETURNING id INTO v_withdrawal_id;

    -- Registrar movimiento
    INSERT INTO public.wallet_transactions (
        wallet_id, type, amount, balance_before, balance_after, ref_id, description
    ) VALUES (
        v_wallet_id,
        'withdrawal',
        p_amount,
        v_balance_before,
        v_balance_after,
        v_withdrawal_id,
        'Retiro solicitado (' || v_bank || ' · ' || v_acc_num || ')'
    );

    -- Guardar datos bancarios en el perfil para el próximo retiro
    UPDATE public.profiles
    SET bank_name = v_bank,
        bank_account_type = v_acc_type,
        bank_account_number = v_acc_num,
        bank_holder_id = v_holder_id,
        updated_at = NOW()
    WHERE id = v_uid;

    RETURN jsonb_build_object(
        'success', true,
        'id', v_withdrawal_id,
        'balance_after', v_balance_after
    );
END;
$$;

REVOKE ALL ON FUNCTION public.request_withdrawal(NUMERIC, TEXT, TEXT, TEXT, TEXT) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.request_withdrawal(NUMERIC, TEXT, TEXT, TEXT, TEXT) TO authenticated;

-- 12) RPC: mark_withdrawal_paid(request_id, receipt_url, admin_id)
CREATE OR REPLACE FUNCTION public.mark_withdrawal_paid(
    p_request_id  UUID,
    p_receipt_url TEXT,
    p_admin_id    UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_admin_id UUID;
    v_req      public.withdrawal_requests%ROWTYPE;
    v_receipt  TEXT := NULLIF(trim(COALESCE(p_receipt_url, '')), '');
BEGIN
    v_admin_id := public._assert_wallet_admin(p_admin_id);

    IF v_receipt IS NULL THEN
        RAISE EXCEPTION 'Debes subir el comprobante de transferencia';
    END IF;

    SELECT * INTO v_req
    FROM public.withdrawal_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF v_req.id IS NULL THEN
        RAISE EXCEPTION 'Solicitud de retiro no encontrada';
    END IF;

    IF v_req.status <> 'pending' THEN
        RAISE EXCEPTION 'Este retiro ya fue procesado (estado actual: %)', v_req.status;
    END IF;

    UPDATE public.withdrawal_requests
    SET status = 'paid',
        receipt_url = v_receipt,
        reviewed_by = v_admin_id,
        reviewed_at = NOW(),
        updated_at = NOW()
    WHERE id = p_request_id;

    INSERT INTO public.notifications (user_id, title, body, type, data)
    VALUES (
        v_req.driver_id,
        'Retiro pagado',
        'Tu retiro de $' || to_char(v_req.amount, 'FM999990.00') || ' a ' || v_req.bank || ' fue transferido.',
        'withdrawal_paid',
        jsonb_build_object('request_id', p_request_id, 'amount', v_req.amount)
    );

    RETURN jsonb_build_object('success', true, 'driver_id', v_req.driver_id, 'amount', v_req.amount);
END;
$$;

REVOKE ALL ON FUNCTION public.mark_withdrawal_paid(UUID, TEXT, UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.mark_withdrawal_paid(UUID, TEXT, UUID) TO authenticated, service_role;

-- 13) RPC: reject_withdrawal(request_id, reason, admin_id) -> devuelve saldo con movimiento 'withdrawal_reversal'
CREATE OR REPLACE FUNCTION public.reject_withdrawal(
    p_request_id UUID,
    p_reason     TEXT,
    p_admin_id   UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_admin_id       UUID;
    v_req            public.withdrawal_requests%ROWTYPE;
    v_reason         TEXT := NULLIF(trim(COALESCE(p_reason, '')), '');
    v_wallet_id      UUID;
    v_balance_before NUMERIC(12,2);
    v_balance_after  NUMERIC(12,2);
BEGIN
    v_admin_id := public._assert_wallet_admin(p_admin_id);

    IF v_reason IS NULL THEN
        RAISE EXCEPTION 'Debes ingresar el motivo del rechazo';
    END IF;

    SELECT * INTO v_req
    FROM public.withdrawal_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF v_req.id IS NULL THEN
        RAISE EXCEPTION 'Solicitud de retiro no encontrada';
    END IF;

    IF v_req.status <> 'pending' THEN
        RAISE EXCEPTION 'Este retiro ya fue procesado (estado actual: %)', v_req.status;
    END IF;

    SELECT id, balance INTO v_wallet_id, v_balance_before
    FROM public.wallets
    WHERE profile_id = v_req.driver_id
    FOR UPDATE;

    IF v_wallet_id IS NULL THEN
        RAISE EXCEPTION 'Billetera no encontrada para el conductor %', v_req.driver_id;
    END IF;

    v_balance_after := v_balance_before + v_req.amount;

    UPDATE public.wallets
    SET balance = v_balance_after,
        updated_at = NOW()
    WHERE id = v_wallet_id;

    INSERT INTO public.wallet_transactions (
        wallet_id, type, amount, balance_before, balance_after, ref_id, description
    ) VALUES (
        v_wallet_id,
        'withdrawal_reversal',
        v_req.amount,
        v_balance_before,
        v_balance_after,
        p_request_id,
        'Reverso de retiro rechazado: ' || v_reason
    );

    UPDATE public.withdrawal_requests
    SET status = 'rejected',
        reject_reason = v_reason,
        reviewed_by = v_admin_id,
        reviewed_at = NOW(),
        updated_at = NOW()
    WHERE id = p_request_id;

    INSERT INTO public.notifications (user_id, title, body, type, data)
    VALUES (
        v_req.driver_id,
        'Retiro rechazado',
        'Tu retiro de $' || to_char(v_req.amount, 'FM999990.00') || ' fue rechazado y devuelto a tu saldo. Motivo: ' || v_reason,
        'withdrawal_rejected',
        jsonb_build_object('request_id', p_request_id, 'reason', v_reason, 'balance_after', v_balance_after)
    );

    RETURN jsonb_build_object(
        'success', true,
        'driver_id', v_req.driver_id,
        'amount', v_req.amount,
        'balance_after', v_balance_after
    );
END;
$$;

REVOKE ALL ON FUNCTION public.reject_withdrawal(UUID, TEXT, UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.reject_withdrawal(UUID, TEXT, UUID) TO authenticated, service_role;


-- >>> FILE: migrations/20240101000028_production_hardening_and_commission.sql
-- ============================================================================
-- Migración 028: Hardening de seguridad RLS/RPC, flujo PIN, fix 10 estrellas,
-- comisión de plataforma, contabilidad cash, Realtime y auditoría (idempotente)
-- ============================================================================

-- 1) Comisión de plataforma en wallet_settings (por defecto 15.00%) y saldo de comisión pendiente en wallets
ALTER TABLE public.wallet_settings
    ADD COLUMN IF NOT EXISTS commission_percent NUMERIC(5,2) NOT NULL DEFAULT 15.00;

ALTER TABLE public.wallets
    ADD COLUMN IF NOT EXISTS commission_owed NUMERIC(12,2) NOT NULL DEFAULT 0.00;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = 'public.wallet_settings'::regclass
          AND conname = 'wallet_settings_commission_check'
    ) THEN
        ALTER TABLE public.wallet_settings
            ADD CONSTRAINT wallet_settings_commission_check
            CHECK (commission_percent >= 0 AND commission_percent <= 50);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = 'public.wallets'::regclass
          AND conname = 'wallets_commission_owed_check'
    ) THEN
        ALTER TABLE public.wallets
            ADD CONSTRAINT wallets_commission_owed_check
            CHECK (commission_owed >= 0);
    END IF;
END $$;

-- 2) Tabla de auditoría administrativa
CREATE TABLE IF NOT EXISTS public.audit_logs (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id    UUID         REFERENCES public.profiles(id) ON DELETE SET NULL,
    action      TEXT         NOT NULL,
    entity_type TEXT         NOT NULL,
    entity_id   TEXT,
    details     JSONB        NOT NULL DEFAULT '{}'::jsonb,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_created_at
    ON public.audit_logs(created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_logs_actor
    ON public.audit_logs(actor_id, created_at DESC);

ALTER TABLE public.audit_logs ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "audit_logs: admin lee" ON public.audit_logs;
CREATE POLICY "audit_logs: admin lee"
    ON public.audit_logs FOR SELECT
    TO authenticated
    USING (public.user_role() = 'admin');

DROP POLICY IF EXISTS "audit_logs: admin inserta" ON public.audit_logs;
CREATE POLICY "audit_logs: admin inserta"
    ON public.audit_logs FOR INSERT
    TO authenticated
    WITH CHECK (public.user_role() = 'admin' AND actor_id = auth.uid());

-- 3) Seguridad en registro: NUNCA permitir auto-registro como 'admin'
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_requested_role TEXT;
    v_safe_role      public.user_role;
BEGIN
    v_requested_role := NULLIF(NEW.raw_user_meta_data->>'role', '');
    IF v_requested_role = 'driver' THEN
        v_safe_role := 'driver'::public.user_role;
    ELSE
        v_safe_role := 'passenger'::public.user_role;
    END IF;

    INSERT INTO public.profiles (id, full_name, phone, role)
    VALUES (
        NEW.id,
        COALESCE(NEW.raw_user_meta_data->>'full_name', ''),
        NULLIF(NEW.raw_user_meta_data->>'phone', ''),
        v_safe_role
    )
    ON CONFLICT (id) DO NOTHING;

    INSERT INTO public.wallets (profile_id)
    VALUES (NEW.id)
    ON CONFLICT (profile_id) DO NOTHING;

    RETURN NEW;
END;
$$;

-- 4) Protección de columnas sensibles en profiles (role, is_active, avg_rating)
-- SECURITY INVOKER: permite que funciones SECURITY DEFINER del sistema (como update_avg_rating_on_insert)
-- operen como owner ('postgres') mientras bloquea cualquier UPDATE directo desde clientes ('authenticated'/'anon').
CREATE OR REPLACE FUNCTION public.protect_profile_sensitive_fields()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public
AS $$
DECLARE
    v_jwt_role TEXT;
BEGIN
    v_jwt_role := COALESCE(
        NULLIF(current_setting('request.jwt.claims', true), '')::json ->> 'role',
        ''
    );

    IF current_user IN ('postgres', 'supabase_admin', 'service_role')
       OR v_jwt_role = 'service_role'
       OR public.user_role() = 'admin' THEN
        RETURN NEW;
    END IF;

    IF NEW.role IS DISTINCT FROM OLD.role
       OR NEW.is_active IS DISTINCT FROM OLD.is_active
       OR NEW.avg_rating IS DISTINCT FROM OLD.avg_rating THEN
        RAISE EXCEPTION 'No tienes permiso para modificar role, is_active o avg_rating';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_profiles_protect_sensitive_fields ON public.profiles;
CREATE TRIGGER trg_profiles_protect_sensitive_fields
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW
    EXECUTE FUNCTION public.protect_profile_sensitive_fields();

DROP POLICY IF EXISTS "profiles: admin actualiza perfiles" ON public.profiles;
CREATE POLICY "profiles: admin actualiza perfiles"
    ON public.profiles FOR UPDATE
    TO authenticated
    USING (public.user_role() = 'admin')
    WITH CHECK (public.user_role() = 'admin');

-- Conductor también puede leer perfil del pasajero de su viaje activo
DROP POLICY IF EXISTS "profiles: conductor ve pasajero de viaje activo" ON public.profiles;
CREATE POLICY "profiles: conductor ve pasajero de viaje activo"
    ON public.profiles FOR SELECT
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.trips t
            WHERE t.passenger_id = profiles.id
              AND t.driver_id = public.current_driver_id()
              AND t.status IN ('accepted', 'driver_arrived', 'in_progress')
        )
    );

-- 5) Protección de status y métricas en drivers (evitar auto-aprobación o alterar rating)
-- SECURITY INVOKER: permite escrituras internas de funciones SECURITY DEFINER (postgres) pero bloquea clientes.
CREATE OR REPLACE FUNCTION public.protect_driver_sensitive_fields()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public
AS $$
DECLARE
    v_jwt_role TEXT;
BEGIN
    v_jwt_role := COALESCE(
        NULLIF(current_setting('request.jwt.claims', true), '')::json ->> 'role',
        ''
    );

    IF current_user IN ('postgres', 'supabase_admin', 'service_role')
       OR v_jwt_role = 'service_role'
       OR public.user_role() = 'admin' THEN
        RETURN NEW;
    END IF;

    IF TG_OP = 'INSERT' THEN
        NEW.status := 'pending'::public.driver_status;
        NEW.is_online := FALSE;
        NEW.avg_rating := 10.00;
        NEW.total_trips := 0;
        NEW.reviewed_by := NULL;
        NEW.reviewed_at := NULL;
        NEW.rejection_reason := NULL;
        RETURN NEW;
    END IF;

    IF NEW.status IS DISTINCT FROM OLD.status
       OR NEW.avg_rating IS DISTINCT FROM OLD.avg_rating
       OR NEW.total_trips IS DISTINCT FROM OLD.total_trips
       OR NEW.reviewed_by IS DISTINCT FROM OLD.reviewed_by
       OR NEW.reviewed_at IS DISTINCT FROM OLD.reviewed_at
       OR NEW.rejection_reason IS DISTINCT FROM OLD.rejection_reason THEN
        RAISE EXCEPTION 'No tienes permiso para modificar el estado o métricas del conductor';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_drivers_protect_sensitive_fields ON public.drivers;
CREATE TRIGGER trg_drivers_protect_sensitive_fields
    BEFORE INSERT OR UPDATE ON public.drivers
    FOR EACH ROW
    EXECUTE FUNCTION public.protect_driver_sensitive_fields();

-- 6) Fix crítico de calificaciones a 10 estrellas + anonimato real
DROP TRIGGER IF EXISTS on_rating_inserted ON public.ratings;
DROP FUNCTION IF EXISTS public.update_driver_avg_rating();

DROP POLICY IF EXISTS "ratings: partes del viaje pueden ver" ON public.ratings;

DROP POLICY IF EXISTS "ratings: usuario inserta calificacion de su viaje" ON public.ratings;
CREATE POLICY "ratings: usuario inserta calificacion de su viaje"
    ON public.ratings FOR INSERT
    TO authenticated
    WITH CHECK (
        rater_id = auth.uid()
        AND rated_id <> auth.uid()
        AND EXISTS (
            SELECT 1 FROM public.trips t
            LEFT JOIN public.drivers d ON d.id = t.driver_id
            WHERE t.id = trip_id
              AND t.status = 'completed'
              AND (
                  (t.passenger_id = auth.uid() AND rated_id = d.profile_id)
                  OR (d.profile_id = auth.uid() AND rated_id = t.passenger_id)
              )
        )
    );

-- 7) Seguridad en trips (ocultar viajes requested a no-asignados, proteger campos y PIN en servidor)
DROP POLICY IF EXISTS "trips: conductor ve viajes asignados o disponibles" ON public.trips;
CREATE POLICY "trips: conductor ve sus viajes o asignaciones"
    ON public.trips FOR SELECT
    TO authenticated
    USING (
        driver_id = public.current_driver_id()
        OR EXISTS (
            SELECT 1 FROM public.trip_assignments ta
            WHERE ta.trip_id = trips.id
              AND ta.driver_id = public.current_driver_id()
        )
    );

DROP POLICY IF EXISTS "trips: conductor actualiza estado" ON public.trips;
CREATE POLICY "trips: conductor actualiza estado asignado"
    ON public.trips FOR UPDATE
    TO authenticated
    USING (driver_id = public.current_driver_id())
    WITH CHECK (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "trips: pasajero cancela su viaje" ON public.trips;
CREATE POLICY "trips: pasajero cancela su viaje"
    ON public.trips FOR UPDATE
    TO authenticated
    USING (
        passenger_id = auth.uid()
        AND status IN ('requested', 'accepted', 'driver_arrived')
    )
    WITH CHECK (
        passenger_id = auth.uid()
        AND status = 'cancelled'
    );

DROP POLICY IF EXISTS "trips: admin actualiza viajes" ON public.trips;
CREATE POLICY "trips: admin actualiza viajes"
    ON public.trips FOR UPDATE
    TO authenticated
    USING (public.user_role() = 'admin')
    WITH CHECK (public.user_role() = 'admin');

-- Permitir a admin leer trip_locations
DROP POLICY IF EXISTS "trip_locations: admin ve todas" ON public.trip_locations;
CREATE POLICY "trip_locations: admin ve todas"
    ON public.trip_locations FOR SELECT
    TO authenticated
    USING (public.user_role() = 'admin');

-- Restringir trip_locations INSERT al conductor asignado al viaje
DROP POLICY IF EXISTS "trip_locations: conductor inserta su ubicacion" ON public.trip_locations;
CREATE POLICY "trip_locations: conductor inserta su ubicacion"
    ON public.trip_locations FOR INSERT
    TO authenticated
    WITH CHECK (
        driver_id = public.current_driver_id()
        AND EXISTS (
            SELECT 1 FROM public.trips t
            WHERE t.id = trip_id
              AND t.driver_id = public.current_driver_id()
              AND t.status IN ('accepted', 'driver_arrived', 'in_progress')
        )
    );

-- Restringir aceptación de viaje asignado al propio conductor (corrige 016:30-40)
DROP POLICY IF EXISTS "trips: conductor acepta viaje asignado" ON public.trips;
CREATE POLICY "trips: conductor acepta viaje asignado"
    ON public.trips FOR UPDATE
    TO authenticated
    USING (
        id IN (
            SELECT trip_id FROM public.trip_assignments
            WHERE driver_id = public.current_driver_id()
              AND response IS NULL
        )
        AND status = 'requested'
    )
    WITH CHECK (
        status = 'accepted'
        AND driver_id = public.current_driver_id()
    );

-- Eliminar política antigua de top_up_requests (018:41-43): solo se actualiza vía RPC approve_recharge/reject_recharge
DROP POLICY IF EXISTS "top_up: admin actualiza" ON public.top_up_requests;

-- SECURITY INVOKER: permite que verify_trip_pin() (SECURITY DEFINER, owner postgres) actualice pin_verified/status,
-- pero bloquea a cualquier cliente autenticado que intente saltarse la verificación de PIN o alterar tarifas.
CREATE OR REPLACE FUNCTION public.protect_trip_fields_and_pin()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public
AS $$
DECLARE
    v_jwt_role TEXT;
BEGIN
    v_jwt_role := COALESCE(
        NULLIF(current_setting('request.jwt.claims', true), '')::json ->> 'role',
        ''
    );

    IF current_user IN ('postgres', 'supabase_admin', 'service_role')
       OR v_jwt_role = 'service_role'
       OR public.user_role() = 'admin' THEN
        RETURN NEW;
    END IF;

    -- Clientes normales no pueden alterar montos, método, pasajero ni campos de PIN
    IF NEW.passenger_id IS DISTINCT FROM OLD.passenger_id
       OR NEW.calculated_fare IS DISTINCT FROM OLD.calculated_fare
       OR NEW.final_fare IS DISTINCT FROM OLD.final_fare
       OR NEW.payment_method IS DISTINCT FROM OLD.payment_method
       OR NEW.pin_code IS DISTINCT FROM OLD.pin_code
       OR NEW.pin_verified IS DISTINCT FROM OLD.pin_verified THEN
        RAISE EXCEPTION 'No tienes permiso para modificar tarifas o el código PIN del viaje';
    END IF;

    -- Iniciar viaje requiere PIN verificado previamente por verify_trip_pin()
    IF NEW.status = 'in_progress' AND COALESCE(OLD.pin_verified, FALSE) = FALSE THEN
        RAISE EXCEPTION 'Debes verificar el PIN de 4 dígitos del pasajero antes de iniciar el viaje';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_trips_protect_fields_and_pin ON public.trips;
CREATE TRIGGER trg_trips_protect_fields_and_pin
    BEFORE UPDATE ON public.trips
    FOR EACH ROW
    EXECUTE FUNCTION public.protect_trip_fields_and_pin();

-- RPC transaccional para validar PIN del pasajero desde app-driver
CREATE OR REPLACE FUNCTION public.verify_trip_pin(
    p_trip_id UUID,
    p_pin     TEXT
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_driver_id UUID;
    v_trip      public.trips%ROWTYPE;
    v_clean_pin TEXT;
BEGIN
    v_driver_id := public.current_driver_id();
    IF v_driver_id IS NULL THEN
        RETURN jsonb_build_object('success', false, 'error', 'No eres un conductor autorizado');
    END IF;

    v_clean_pin := trim(COALESCE(p_pin, ''));
    IF length(v_clean_pin) <> 4 THEN
        RETURN jsonb_build_object('success', false, 'error', 'El PIN debe tener exactamente 4 dígitos');
    END IF;

    SELECT * INTO v_trip
    FROM public.trips
    WHERE id = p_trip_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RETURN jsonb_build_object('success', false, 'error', 'Viaje no encontrado');
    END IF;

    IF v_trip.driver_id IS DISTINCT FROM v_driver_id THEN
        RETURN jsonb_build_object('success', false, 'error', 'Este viaje no está asignado a tu cuenta');
    END IF;

    IF v_trip.status = 'in_progress' AND v_trip.pin_verified THEN
        RETURN jsonb_build_object('success', true, 'already_verified', true);
    END IF;

    IF v_trip.status NOT IN ('accepted', 'driver_arrived') THEN
        RETURN jsonb_build_object('success', false, 'error', 'El viaje no está en etapa de recogida');
    END IF;

    IF v_trip.pin_code IS DISTINCT FROM v_clean_pin THEN
        RETURN jsonb_build_object('success', false, 'error', 'PIN incorrecto. Verifica el código con el pasajero.');
    END IF;

    UPDATE public.trips
    SET pin_verified      = TRUE,
        status            = 'in_progress',
        driver_arrived_at = COALESCE(driver_arrived_at, NOW()),
        started_at        = COALESCE(started_at, NOW())
    WHERE id = p_trip_id;

    RETURN jsonb_build_object('success', true);
END;
$$;

REVOKE ALL ON FUNCTION public.verify_trip_pin(UUID, TEXT) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.verify_trip_pin(UUID, TEXT) TO authenticated;

-- 8) Fix Haversine ACOS clamping, GPS reciente y exclusión de ya notificados en find_nearby_drivers
DROP FUNCTION IF EXISTS public.find_nearby_drivers(DOUBLE PRECISION, DOUBLE PRECISION, vehicle_type, DOUBLE PRECISION, INTEGER);
DROP FUNCTION IF EXISTS public.find_nearby_drivers(DOUBLE PRECISION, DOUBLE PRECISION, vehicle_type, DOUBLE PRECISION, INTEGER, UUID);
CREATE OR REPLACE FUNCTION public.find_nearby_drivers(
    lat                DOUBLE PRECISION,
    lng                DOUBLE PRECISION,
    vehicle_type_param vehicle_type,
    radius_km          DOUBLE PRECISION DEFAULT 5.0,
    result_limit       INTEGER DEFAULT 10,
    p_trip_id          UUID DEFAULT NULL
)
RETURNS TABLE(
    id            UUID,
    profile_id    UUID,
    full_name     TEXT,
    fcm_token     TEXT,
    distance_km   NUMERIC,
    avg_rating    NUMERIC,
    license_plate TEXT
)
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    RETURN QUERY
    WITH candidates AS (
        SELECT
            d.id,
            d.profile_id,
            p.full_name,
            p.fcm_token,
            ROUND(
                (6371 * ACOS(
                    LEAST(1.0::DOUBLE PRECISION, GREATEST(-1.0::DOUBLE PRECISION,
                        COS(RADIANS(lat)) * COS(RADIANS(d.current_lat)) *
                        COS(RADIANS(d.current_lng) - RADIANS(lng)) +
                        SIN(RADIANS(lat)) * SIN(RADIANS(d.current_lat))
                    ))
                ))::NUMERIC, 3
            ) AS distance_km,
            d.avg_rating,
            d.license_plate
        FROM public.drivers d
        JOIN public.profiles p ON p.id = d.profile_id
        WHERE d.is_online = TRUE
          AND d.status = 'approved'
          AND p.is_active = TRUE
          AND d.vehicle_type = vehicle_type_param
          AND d.current_lat IS NOT NULL
          AND d.current_lng IS NOT NULL
          AND COALESCE(d.location_updated_at, d.updated_at) >= NOW() - INTERVAL '15 minutes'
          AND d.current_lat BETWEEN lat - (radius_km / 111.0)
                                AND lat + (radius_km / 111.0)
          AND d.current_lng BETWEEN lng - (radius_km / GREATEST(0.01::DOUBLE PRECISION, 111.0 * COS(RADIANS(lat))))
                                AND lng + (radius_km / GREATEST(0.01::DOUBLE PRECISION, 111.0 * COS(RADIANS(lat))))
          AND d.id NOT IN (
              SELECT t.driver_id FROM public.trips t
              WHERE t.status IN ('accepted', 'driver_arrived', 'in_progress')
                AND t.driver_id IS NOT NULL
          )
          AND (
              p_trip_id IS NULL
              OR d.id NOT IN (
                  SELECT ta.driver_id FROM public.trip_assignments ta
                  WHERE ta.trip_id = p_trip_id
              )
          )
    )
    SELECT
        id, profile_id, full_name, fcm_token,
        distance_km, avg_rating, license_plate
    FROM candidates
    WHERE distance_km <= radius_km
    ORDER BY distance_km ASC
    LIMIT result_limit;
END;
$$;

-- 9) Fix calculate_fare (solo tarifas activas)
CREATE OR REPLACE FUNCTION public.calculate_fare(
    p_vehicle_type vehicle_type,
    p_distance_km  NUMERIC,
    p_duration_min NUMERIC
)
RETURNS NUMERIC AS $$
DECLARE
    v_config   public.fare_config%ROWTYPE;
    v_computed NUMERIC;
BEGIN
    SELECT * INTO v_config
    FROM public.fare_config
    WHERE vehicle_type = p_vehicle_type
      AND is_active = TRUE;

    IF NOT FOUND THEN
        RETURN NULL;
    END IF;

    v_computed := v_config.base_fare
                + (p_distance_km  * v_config.per_km)
                + (p_duration_min * v_config.per_minute);

    RETURN ROUND(GREATEST(v_computed, v_config.minimum_fare), 2);
END;
$$ LANGUAGE plpgsql STABLE;

-- 10) Hardening + comisión + contabilidad cash en process_trip_payment
CREATE OR REPLACE FUNCTION public.process_trip_payment(
    p_trip_id UUID,
    p_method  payment_method,
    p_amount  NUMERIC
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_jwt_role           TEXT;
    v_trip               public.trips%ROWTYPE;
    v_passenger_wallet   public.wallets%ROWTYPE;
    v_driver_wallet      public.wallets%ROWTYPE;
    v_driver_profile_id  UUID;
    v_commission_pct     NUMERIC(5,2) := 15.00;
    v_commission_amt     NUMERIC(12,2) := 0.00;
    v_driver_net         NUMERIC(12,2) := 0.00;
    v_cash_fee_deducted  NUMERIC(12,2) := 0.00;
    v_cash_fee_pending   NUMERIC(12,2) := 0.00;
    v_owed_settled       NUMERIC(12,2) := 0.00;
    v_balance_after_earn NUMERIC(12,2) := 0.00;
BEGIN
    v_jwt_role := COALESCE(
        NULLIF(current_setting('request.jwt.claims', true), '')::json ->> 'role',
        ''
    );

    IF current_user NOT IN ('postgres', 'supabase_admin', 'service_role')
       AND v_jwt_role <> 'service_role' THEN
        RETURN jsonb_build_object('success', false, 'error', 'unauthorized_caller');
    END IF;

    IF p_amount IS NULL OR p_amount <= 0 THEN
        RETURN jsonb_build_object('success', false, 'error', 'invalid_amount');
    END IF;

    SELECT * INTO v_trip
    FROM public.trips
    WHERE id = p_trip_id
    FOR UPDATE;

    IF NOT FOUND OR v_trip.driver_id IS NULL THEN
        RETURN jsonb_build_object('success', false, 'error', 'trip_or_driver_not_found');
    END IF;

    IF v_trip.status = 'completed' OR EXISTS (
        SELECT 1 FROM public.wallet_transactions
        WHERE trip_id = p_trip_id AND type = 'trip_earning'
    ) THEN
        RETURN jsonb_build_object('success', true, 'already_processed', true);
    END IF;

    IF v_trip.status <> 'in_progress' OR COALESCE(v_trip.pin_verified, FALSE) = FALSE THEN
        RETURN jsonb_build_object(
            'success', false,
            'error', 'trip_not_in_progress_or_pin_unverified'
        );
    END IF;

    SELECT profile_id INTO v_driver_profile_id
    FROM public.drivers WHERE id = v_trip.driver_id;

    IF v_driver_profile_id IS NULL THEN
        RETURN jsonb_build_object('success', false, 'error', 'driver_profile_not_found');
    END IF;

    SELECT COALESCE(commission_percent, 15.00) INTO v_commission_pct
    FROM public.wallet_settings WHERE id = 1;

    v_commission_amt := ROUND(p_amount * (v_commission_pct / 100.0), 2);
    v_driver_net     := GREATEST(0.00, p_amount - v_commission_amt);

    IF p_method = 'balance' THEN
        SELECT * INTO v_passenger_wallet
        FROM public.wallets WHERE profile_id = v_trip.passenger_id
        FOR UPDATE;

        IF NOT FOUND OR v_passenger_wallet.balance < p_amount THEN
            RETURN jsonb_build_object('success', false, 'error', 'insufficient_balance');
        END IF;

        UPDATE public.wallets
        SET balance = balance - p_amount
        WHERE id = v_passenger_wallet.id;

        -- Convención unificada: wallet_transactions.amount siempre >= 0 (el signo lo define type + balance_before/after)
        INSERT INTO public.wallet_transactions
            (wallet_id, trip_id, ref_id, type, amount, balance_before, balance_after, description)
        VALUES
            (v_passenger_wallet.id, p_trip_id, p_trip_id, 'trip_payment', p_amount,
             v_passenger_wallet.balance, v_passenger_wallet.balance - p_amount,
             'Pago de viaje con saldo');

        SELECT * INTO v_driver_wallet
        FROM public.wallets WHERE profile_id = v_driver_profile_id
        FOR UPDATE;

        IF NOT FOUND THEN
            INSERT INTO public.wallets (profile_id, balance, lifetime_earned, commission_owed)
            VALUES (v_driver_profile_id, 0, 0, 0)
            RETURNING * INTO v_driver_wallet;
        END IF;

        -- Si el conductor tenía comisión pendiente de viajes en efectivo, se liquida automáticamente del neto
        v_owed_settled       := LEAST(v_driver_net, COALESCE(v_driver_wallet.commission_owed, 0.00));
        v_balance_after_earn := v_driver_wallet.balance + v_driver_net;

        UPDATE public.wallets
        SET balance         = v_balance_after_earn - v_owed_settled,
            lifetime_earned = lifetime_earned + v_driver_net,
            commission_owed = GREATEST(0.00, COALESCE(commission_owed, 0.00) - v_owed_settled)
        WHERE id = v_driver_wallet.id;

        INSERT INTO public.wallet_transactions
            (wallet_id, trip_id, ref_id, type, amount, balance_before, balance_after, description)
        VALUES
            (v_driver_wallet.id, p_trip_id, p_trip_id, 'trip_earning', v_driver_net,
             v_driver_wallet.balance, v_balance_after_earn,
             format('Ganancia neta de viaje (comisión %s%% = $%s)', v_commission_pct, v_commission_amt));

        IF v_owed_settled > 0 THEN
            INSERT INTO public.wallet_transactions
                (wallet_id, trip_id, ref_id, type, amount, balance_before, balance_after, description)
            VALUES
                (v_driver_wallet.id, p_trip_id, p_trip_id, 'commission', v_owed_settled,
                 v_balance_after_earn, v_balance_after_earn - v_owed_settled,
                 'Cobro de comisión pendiente acumulada de viajes en efectivo');
        END IF;
    ELSE
        -- Pago en efectivo: el conductor ya cobró el dinero físico.
        -- NO se suma al balance retirable; descuenta comisión del saldo si hay y acumula el faltante en commission_owed.
        SELECT * INTO v_driver_wallet
        FROM public.wallets WHERE profile_id = v_driver_profile_id
        FOR UPDATE;

        IF NOT FOUND THEN
            INSERT INTO public.wallets (profile_id, balance, lifetime_earned, commission_owed)
            VALUES (v_driver_profile_id, 0, 0, 0)
            RETURNING * INTO v_driver_wallet;
        END IF;

        v_cash_fee_deducted := LEAST(v_driver_wallet.balance, v_commission_amt);
        v_cash_fee_pending  := GREATEST(0.00, v_commission_amt - v_cash_fee_deducted);

        UPDATE public.wallets
        SET balance         = balance - v_cash_fee_deducted,
            lifetime_earned = lifetime_earned + v_driver_net,
            commission_owed = COALESCE(commission_owed, 0.00) + v_cash_fee_pending
        WHERE id = v_driver_wallet.id;

        INSERT INTO public.wallet_transactions
            (wallet_id, trip_id, ref_id, type, amount, balance_before, balance_after, description)
        VALUES
            (v_driver_wallet.id, p_trip_id, p_trip_id, 'trip_earning', 0.00,
             v_driver_wallet.balance, v_driver_wallet.balance,
             format('Viaje cobrado en efectivo ($%s). Neto conductor: $%s', p_amount, v_driver_net));

        IF v_cash_fee_deducted > 0 THEN
            INSERT INTO public.wallet_transactions
                (wallet_id, trip_id, ref_id, type, amount, balance_before, balance_after, description)
            VALUES
                (v_driver_wallet.id, p_trip_id, p_trip_id, 'commission', v_cash_fee_deducted,
                 v_driver_wallet.balance, v_driver_wallet.balance - v_cash_fee_deducted,
                 format('Comisión plataforma (%s%%) sobre viaje en efectivo', v_commission_pct));
        END IF;
    END IF;

    RETURN jsonb_build_object(
        'success', true,
        'commission_percent', v_commission_pct,
        'commission_amount', v_commission_amt,
        'commission_owed_added', v_cash_fee_pending,
        'driver_net', v_driver_net
    );
END;
$$;

REVOKE ALL ON FUNCTION public.process_trip_payment(UUID, payment_method, NUMERIC) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.process_trip_payment(UUID, payment_method, NUMERIC) TO service_role;

-- 11) Índices FK faltantes para rendimiento en JOINs y políticas RLS
CREATE INDEX IF NOT EXISTS idx_trip_assignments_driver
    ON public.trip_assignments(driver_id);

CREATE INDEX IF NOT EXISTS idx_trip_locations_driver
    ON public.trip_locations(driver_id);

CREATE INDEX IF NOT EXISTS idx_trips_cancelled_by
    ON public.trips(cancelled_by) WHERE cancelled_by IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_drivers_reviewed_by
    ON public.drivers(reviewed_by) WHERE reviewed_by IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_top_up_requests_reviewed_by
    ON public.top_up_requests(reviewed_by) WHERE reviewed_by IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_withdrawal_requests_reviewed_by
    ON public.withdrawal_requests(reviewed_by) WHERE reviewed_by IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_reports_trip_id
    ON public.reports(trip_id) WHERE trip_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_reports_resolved_by
    ON public.reports(resolved_by) WHERE resolved_by IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_audit_logs_entity
    ON public.audit_logs(entity_type, entity_id);

-- 12) Habilitar publicación Realtime idempotente para tablas clave
DO $$
DECLARE
    v_table TEXT;
BEGIN
    FOREACH v_table IN ARRAY ARRAY['trips', 'trip_locations', 'trip_assignments', 'notifications', 'wallets']
    LOOP
        BEGIN
            EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I', v_table);
        EXCEPTION
            WHEN duplicate_object THEN NULL;
            WHEN undefined_object THEN NULL;
        END;
    END LOOP;
END $$;


-- >>> FILE: seed/01_fare_config.sql
-- Seed: tarifas iniciales para Taxi y Moto (ciudad de Loja, Ecuador — USD)
INSERT INTO public.fare_config (vehicle_type, base_fare, per_km, per_minute, minimum_fare)
VALUES
    ('taxi', 1.50, 0.70, 0.12, 3.00),
    ('moto', 1.00, 0.50, 0.08, 2.00)
ON CONFLICT (vehicle_type) DO NOTHING;
