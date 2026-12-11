-- ============================================================================
-- RideApp: 20 migraciones + seed de tarifas (ejecutar en Supabase SQL Editor)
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
CREATE OR REPLACE FUNCTION handle_new_user()
RETURNS TRIGGER AS $$
BEGIN
    -- Crear perfil con datos básicos del signup (email metadata)
    INSERT INTO public.profiles (id, full_name, phone, role)
    VALUES (
        NEW.id,
        COALESCE(NEW.raw_user_meta_data->>'full_name', ''),
        NEW.raw_user_meta_data->>'phone',
        COALESCE((NEW.raw_user_meta_data->>'role')::user_role, 'passenger')
    );

    -- Crear wallet
    INSERT INTO public.wallets (profile_id)
    VALUES (NEW.id);

    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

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


-- >>> FILE: seed/01_fare_config.sql
-- Seed: tarifas iniciales para Taxi y Moto (ciudad de Loja, Ecuador — USD)
INSERT INTO public.fare_config (vehicle_type, base_fare, per_km, per_minute, minimum_fare)
VALUES
    ('taxi', 1.50, 0.70, 0.12, 3.00),
    ('moto', 1.00, 0.50, 0.08, 2.00)
ON CONFLICT (vehicle_type) DO NOTHING;


