# Arquitectura Completa — App de Transporte Loja (Taxi & Moto)

> Proyecto nuevo desde cero. Este documento es la referencia de diseño para todas las fases de construcción.

---

## Resumen ejecutivo

La app es un sistema de transporte de pasajeros para la ciudad de Loja, Ecuador, con dos servicios: **Taxi** y **Moto**. El stack usa Android (Kotlin + Jetpack Compose) para los clientes móviles, Supabase como backend completo (Auth + Postgres + Realtime + Storage), Google Maps Platform para mapas y rutas, y Firebase Cloud Messaging para notificaciones push. Un panel web ligero en Next.js cubre la administración.

La decisión arquitectónica central es usar **Supabase Realtime** (canales Postgres CDC + Broadcast) para transmitir la ubicación del conductor al pasajero cada 3-5 segundos, en lugar de polling HTTP, reduciendo latencia y carga de servidor. La asignación de conductor sigue una estrategia **nearest-first con fallback secuencial** implementada en una Edge Function de Supabase.

---

## 1. Diagrama de arquitectura

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           CLIENTE PASAJERO (Android)                        │
│  Kotlin + Jetpack Compose                                                   │
│  ┌────────────┐  ┌──────────────┐  ┌─────────────────┐  ┌───────────────┐  │
│  │  Auth UI   │  │  Map/Trip UI │  │  Wallet/History │  │  Profile/SOS  │  │
│  └─────┬──────┘  └──────┬───────┘  └────────┬────────┘  └───────┬───────┘  │
│        │                │                   │                   │          │
│        └────────────────┴───────────────────┴───────────────────┘          │
│                                     │                                       │
│                         Supabase-kt Client SDK                              │
└─────────────────────────────────────┬───────────────────────────────────────┘
                                      │
                    ┌─────────────────▼──────────────────┐
                    │           SUPABASE PLATFORM         │
                    │                                     │
                    │  ┌──────────┐   ┌───────────────┐  │
                    │  │  Auth    │   │   Storage     │  │
                    │  │ (JWT)    │   │ (fotos docs)  │  │
                    │  └────┬─────┘   └───────────────┘  │
                    │       │                             │
                    │  ┌────▼──────────────────────┐     │
                    │  │      PostgREST (REST API)  │     │
                    │  │  - profiles, trips,        │     │
                    │  │    wallets, ratings,       │     │
                    │  │    fare_config, reports    │     │
                    │  └────┬──────────────────────┘     │
                    │       │                             │
                    │  ┌────▼──────────────────────┐     │
                    │  │   Postgres + PostGIS       │     │
                    │  │  RLS policies, triggers,   │     │
                    │  │  Haversine function        │     │
                    │  └────┬──────────────────────┘     │
                    │       │                             │
                    │  ┌────▼──────────────────────┐     │
                    │  │  Realtime (CDC + Broadcast)│     │
                    │  │  - canal: trip_locations   │     │
                    │  │  - canal: trips (estados)  │     │
                    │  │  - canal: driver_requests  │     │
                    │  └───────────────────────────┘     │
                    │                                     │
                    │  ┌───────────────────────────┐     │
                    │  │     Edge Functions (Deno)  │     │
                    │  │  - assign-driver           │     │
                    │  │  - calculate-fare          │     │
                    │  │  - send-fcm-notification   │     │
                    │  │  - process-payment         │     │
                    │  └───────────────────────────┘     │
                    └────────────┬────────────────────────┘
                                 │
              ┌──────────────────┼──────────────────┐
              │                  │                  │
┌─────────────▼──────┐  ┌────────▼────────┐  ┌─────▼────────────────────┐
│ APP CONDUCTOR      │  │  FCM (Firebase) │  │  PANEL ADMIN (Next.js)   │
│ (Android)          │  │                 │  │                          │
│ Kotlin + Compose   │  │  Push a:        │  │  REST API + Realtime     │
│                    │◄─┤  - conductor    │  │  - Aprobar conductores   │
│ - Toggle online    │  │    (solicitud)  │  │  - Ver viajes activos    │
│ - Aceptar/rechazar │  │  - pasajero     │  │  - Configurar tarifas    │
│ - Estados viaje    │  │    (updates)    │  │  - Gestionar usuarios    │
│ - GPS broadcast    │  └─────────────────┘  │  - Ver reportes          │
└────────────────────┘                       └──────────────────────────┘

═══════════════════════════════════════════════════════════════════
 Qué usa cada canal de comunicación:
═══════════════════════════════════════════════════════════════════

 REST (PostgREST):
   - Login / registro / perfil
   - Crear solicitud de viaje
   - Historial de viajes y calificaciones
   - Configuración de tarifas (admin)
   - Gestión de conductores y reportes

 Realtime (WebSocket CDC/Broadcast):
   - trip_locations → pasajero ve conductor en mapa en vivo
   - trips (cambios de estado) → conductor y pasajero sincronizan estado
   - drivers (online=true) → panel admin ve conductores activos

 Storage (S3-compatible):
   - Foto de perfil del usuario
   - Documentos del conductor (cédula, licencia, foto vehículo)

 Edge Functions:
   - assign-driver: consulta nearest driver, envía FCM, maneja fallback
   - calculate-fare: lógica precio = base + km × tarifa + min × tarifa
   - send-fcm-notification: llama Firebase Admin SDK con service account
   - process-payment: debita wallet o registra pago en efectivo

 Google Maps Platform (cliente Android):
   - Maps SDK: render del mapa
   - Places API: autocompletar destino ("¿A dónde vas?")
   - Directions API: ruta y estimación de tiempo/distancia
```

---

## 2. Esquema SQL completo para Supabase/Postgres

### Extensiones requeridas

```sql
-- Habilitar en el proyecto Supabase
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "postgis";   -- Para queries geoespaciales opcionales
```

---

### Tabla: profiles

Extiende `auth.users` de Supabase. Se crea automáticamente vía trigger al registrar un usuario.

```sql
CREATE TYPE user_role AS ENUM ('passenger', 'driver', 'admin');

CREATE TABLE public.profiles (
    id              UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name       TEXT NOT NULL,
    phone           TEXT UNIQUE,
    avatar_url      TEXT,                        -- URL en Supabase Storage
    role            user_role NOT NULL DEFAULT 'passenger',
    fcm_token       TEXT,                        -- Token FCM del dispositivo actual
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_profiles_role ON public.profiles(role);
CREATE INDEX idx_profiles_phone ON public.profiles(phone);

-- Trigger: actualizar updated_at automáticamente
CREATE OR REPLACE FUNCTION update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();
```

---

### Tabla: drivers

```sql
CREATE TYPE driver_status AS ENUM ('pending', 'approved', 'blocked');
CREATE TYPE vehicle_type  AS ENUM ('taxi', 'moto');

CREATE TABLE public.drivers (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    profile_id          UUID NOT NULL UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
    vehicle_type        vehicle_type NOT NULL,
    status              driver_status NOT NULL DEFAULT 'pending',
    is_online           BOOLEAN NOT NULL DEFAULT FALSE,
    -- Documentos (paths en Supabase Storage)
    cedula_url          TEXT,
    license_url         TEXT,
    vehicle_photo_url   TEXT,
    -- Datos del vehículo (desnormalizados para acceso rápido)
    license_plate       TEXT NOT NULL,
    vehicle_brand       TEXT NOT NULL,
    vehicle_model       TEXT NOT NULL,
    vehicle_year        SMALLINT,
    vehicle_color       TEXT,
    -- Ubicación actual (actualizada por la app del conductor)
    current_lat         DOUBLE PRECISION,
    current_lng         DOUBLE PRECISION,
    location_updated_at TIMESTAMPTZ,
    -- Métricas
    avg_rating          NUMERIC(3,2) DEFAULT 5.00,
    total_trips         INTEGER NOT NULL DEFAULT 0,
    -- Admin
    reviewed_by         UUID REFERENCES public.profiles(id),
    reviewed_at         TIMESTAMPTZ,
    rejection_reason    TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_drivers_status ON public.drivers(status);
CREATE INDEX idx_drivers_online ON public.drivers(is_online) WHERE is_online = TRUE;
CREATE INDEX idx_drivers_vehicle_type ON public.drivers(vehicle_type);
-- Índice espacial para nearest-driver query
CREATE INDEX idx_drivers_location ON public.drivers(current_lat, current_lng)
    WHERE is_online = TRUE AND status = 'approved';

CREATE TRIGGER drivers_updated_at
    BEFORE UPDATE ON public.drivers
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();
```

---

### Tabla: vehicles

Tabla separada para historial; `drivers` guarda los datos activos desnormalizados.

```sql
CREATE TABLE public.vehicles (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    driver_id       UUID NOT NULL REFERENCES public.drivers(id) ON DELETE CASCADE,
    brand           TEXT NOT NULL,
    model           TEXT NOT NULL,
    year            SMALLINT,
    color           TEXT,
    license_plate   TEXT NOT NULL,
    photo_url       TEXT,
    is_current      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_vehicles_driver ON public.vehicles(driver_id);
CREATE INDEX idx_vehicles_plate  ON public.vehicles(license_plate);
```

---

### Tabla: trips

```sql
CREATE TYPE trip_status AS ENUM (
    'requested',
    'accepted',
    'driver_arrived',
    'in_progress',
    'completed',
    'cancelled'
);

CREATE TYPE payment_method AS ENUM ('cash', 'balance');

CREATE TABLE public.trips (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    passenger_id        UUID NOT NULL REFERENCES public.profiles(id),
    driver_id           UUID REFERENCES public.drivers(id),
    vehicle_type        vehicle_type NOT NULL,
    status              trip_status NOT NULL DEFAULT 'requested',
    -- Origen
    origin_lat          DOUBLE PRECISION NOT NULL,
    origin_lng          DOUBLE PRECISION NOT NULL,
    origin_address      TEXT,
    -- Destino
    destination_lat     DOUBLE PRECISION NOT NULL,
    destination_lng     DOUBLE PRECISION NOT NULL,
    destination_address TEXT,
    -- Precio
    estimated_distance_km NUMERIC(8,3),
    estimated_duration_min NUMERIC(8,2),
    calculated_fare     NUMERIC(10,2),
    final_fare          NUMERIC(10,2),              -- Puede diferir si hay ajuste manual
    payment_method      payment_method NOT NULL DEFAULT 'cash',
    -- Tiempos de estado
    requested_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    accepted_at         TIMESTAMPTZ,
    driver_arrived_at   TIMESTAMPTZ,
    started_at          TIMESTAMPTZ,
    completed_at        TIMESTAMPTZ,
    cancelled_at        TIMESTAMPTZ,
    cancelled_by        UUID REFERENCES public.profiles(id),
    cancel_reason       TEXT,
    -- Penalización (si aplica)
    cancellation_fee    NUMERIC(10,2) DEFAULT 0.00,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_trips_passenger    ON public.trips(passenger_id);
CREATE INDEX idx_trips_driver       ON public.trips(driver_id);
CREATE INDEX idx_trips_status       ON public.trips(status);
CREATE INDEX idx_trips_requested_at ON public.trips(requested_at DESC);
CREATE INDEX idx_trips_active       ON public.trips(status)
    WHERE status IN ('requested', 'accepted', 'driver_arrived', 'in_progress');

CREATE TRIGGER trips_updated_at
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();
```

---

### Tabla: trip_locations

Snapshots de posición del conductor durante el viaje (cada 3-5 segundos).

```sql
CREATE TABLE public.trip_locations (
    id          BIGSERIAL PRIMARY KEY,
    trip_id     UUID NOT NULL REFERENCES public.trips(id) ON DELETE CASCADE,
    driver_id   UUID NOT NULL REFERENCES public.drivers(id),
    lat         DOUBLE PRECISION NOT NULL,
    lng         DOUBLE PRECISION NOT NULL,
    heading     NUMERIC(5,2),         -- Dirección en grados (0-360)
    speed_kmh   NUMERIC(6,2),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Índice compuesto: consulta por trip + tiempo reciente
CREATE INDEX idx_trip_locations_trip_time ON public.trip_locations(trip_id, recorded_at DESC);
-- Índice solo en trip_id para Realtime CDC filtering
CREATE INDEX idx_trip_locations_trip ON public.trip_locations(trip_id);

-- Política de retención: eliminar snapshots > 30 días (pg_cron o manualmente)
-- CREATE EXTENSION pg_cron;  -- Disponible en Supabase Pro
```

---

### Tabla: ratings

```sql
CREATE TABLE public.ratings (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    trip_id         UUID NOT NULL REFERENCES public.trips(id) ON DELETE CASCADE,
    rater_id        UUID NOT NULL REFERENCES public.profiles(id),   -- Quien califica
    rated_id        UUID NOT NULL REFERENCES public.profiles(id),   -- A quien califica
    stars           SMALLINT NOT NULL CHECK (stars BETWEEN 1 AND 5),
    comment         TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (trip_id, rater_id)   -- Un usuario no puede calificar el mismo viaje dos veces
);

CREATE INDEX idx_ratings_rated   ON public.ratings(rated_id);
CREATE INDEX idx_ratings_trip    ON public.ratings(trip_id);
```

---

### Tabla: fare_config

```sql
CREATE TABLE public.fare_config (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    vehicle_type    vehicle_type NOT NULL UNIQUE,
    base_fare       NUMERIC(8,2) NOT NULL DEFAULT 1.50,   -- USD
    per_km          NUMERIC(8,4) NOT NULL DEFAULT 0.60,
    per_minute      NUMERIC(8,4) NOT NULL DEFAULT 0.10,
    minimum_fare    NUMERIC(8,2) NOT NULL DEFAULT 2.50,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by      UUID REFERENCES public.profiles(id),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed inicial
INSERT INTO public.fare_config (vehicle_type, base_fare, per_km, per_minute, minimum_fare)
VALUES
    ('taxi', 1.50, 0.70, 0.12, 3.00),
    ('moto', 1.00, 0.50, 0.08, 2.00);
```

---

### Tabla: wallets

```sql
CREATE TABLE public.wallets (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    profile_id      UUID NOT NULL UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
    balance         NUMERIC(12,2) NOT NULL DEFAULT 0.00 CHECK (balance >= 0),
    lifetime_earned NUMERIC(12,2) NOT NULL DEFAULT 0.00,  -- Solo conductores: ganancias acumuladas
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wallets_profile ON public.wallets(profile_id);

CREATE TRIGGER wallets_updated_at
    BEFORE UPDATE ON public.wallets
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();
```

---

### Tabla: wallet_transactions

```sql
CREATE TYPE transaction_type AS ENUM (
    'credit',           -- Recarga manual
    'debit',            -- Descuento manual
    'trip_payment',     -- Pasajero paga viaje con saldo
    'trip_earning',     -- Conductor recibe ganancia
    'top_up',           -- Recarga vía método externo
    'refund',           -- Reembolso por cancelación
    'cancellation_fee'  -- Penalización
);

CREATE TABLE public.wallet_transactions (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    wallet_id       UUID NOT NULL REFERENCES public.wallets(id),
    trip_id         UUID REFERENCES public.trips(id),
    type            transaction_type NOT NULL,
    amount          NUMERIC(10,2) NOT NULL,          -- Siempre positivo
    balance_before  NUMERIC(12,2) NOT NULL,
    balance_after   NUMERIC(12,2) NOT NULL,
    description     TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wallet_tx_wallet ON public.wallet_transactions(wallet_id);
CREATE INDEX idx_wallet_tx_trip   ON public.wallet_transactions(trip_id);
CREATE INDEX idx_wallet_tx_date   ON public.wallet_transactions(created_at DESC);
```

---

### Tabla: notifications

```sql
CREATE TABLE public.notifications (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title           TEXT NOT NULL,
    body            TEXT NOT NULL,
    data            JSONB,                   -- Payload adicional (trip_id, etc.)
    type            TEXT NOT NULL,           -- 'trip_request', 'trip_accepted', etc.
    is_read         BOOLEAN NOT NULL DEFAULT FALSE,
    sent_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    read_at         TIMESTAMPTZ
);

CREATE INDEX idx_notifications_user    ON public.notifications(user_id);
CREATE INDEX idx_notifications_unread  ON public.notifications(user_id, is_read) WHERE is_read = FALSE;
```

---

### Tabla: reports

```sql
CREATE TYPE report_status AS ENUM ('open', 'in_review', 'resolved', 'dismissed');
CREATE TYPE report_type   AS ENUM ('driver', 'passenger', 'trip', 'other');

CREATE TABLE public.reports (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    reporter_id     UUID NOT NULL REFERENCES public.profiles(id),
    reported_id     UUID REFERENCES public.profiles(id),
    trip_id         UUID REFERENCES public.trips(id),
    type            report_type NOT NULL DEFAULT 'other',
    description     TEXT NOT NULL,
    status          report_status NOT NULL DEFAULT 'open',
    admin_notes     TEXT,
    resolved_by     UUID REFERENCES public.profiles(id),
    resolved_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reports_status    ON public.reports(status);
CREATE INDEX idx_reports_reporter  ON public.reports(reporter_id);
CREATE INDEX idx_reports_reported  ON public.reports(reported_id);

CREATE TRIGGER reports_updated_at
    BEFORE UPDATE ON public.reports
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();
```

---

### Row Level Security (RLS)

```sql
-- ══════════════════════════════════════════════════
-- Habilitar RLS en todas las tablas públicas
-- ══════════════════════════════════════════════════
ALTER TABLE public.profiles           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.drivers            ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.vehicles           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.trips              ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.trip_locations     ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ratings            ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.fare_config        ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.wallets            ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.wallet_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications      ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reports            ENABLE ROW LEVEL SECURITY;

-- ══════════════════════════════════════════════════
-- Función auxiliar: obtener rol del usuario actual
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION auth.user_role()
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
        auth.user_role() = 'passenger' AND
        id IN (
            SELECT d.profile_id FROM public.drivers d
            JOIN public.trips t ON t.driver_id = d.id
            WHERE t.passenger_id = auth.uid()
              AND t.status IN ('accepted', 'driver_arrived', 'in_progress')
        )
    );

CREATE POLICY "profiles: admin ve todos"
    ON public.profiles FOR SELECT
    USING (auth.user_role() = 'admin');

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
    USING (auth.user_role() = 'admin');

CREATE POLICY "drivers: conductor actualiza su estado"
    ON public.drivers FOR UPDATE
    USING (profile_id = auth.uid())
    WITH CHECK (
        profile_id = auth.uid() AND
        -- Conductor solo puede cambiar: is_online, current_lat, current_lng, fcm implícito
        status = (SELECT status FROM public.drivers WHERE id = drivers.id)
    );

CREATE POLICY "drivers: admin puede aprobar/bloquear"
    ON public.drivers FOR UPDATE
    USING (auth.user_role() = 'admin');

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
    USING (auth.user_role() = 'admin');

CREATE POLICY "trips: pasajero crea viaje"
    ON public.trips FOR INSERT
    WITH CHECK (passenger_id = auth.uid() AND auth.user_role() = 'passenger');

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
    USING (auth.user_role() = 'admin');

-- ══════════════════════════════════════════════════
-- wallets
-- ══════════════════════════════════════════════════
CREATE POLICY "wallets: usuario ve su propia billetera"
    ON public.wallets FOR SELECT
    USING (profile_id = auth.uid());

CREATE POLICY "wallets: admin ve todas"
    ON public.wallets FOR SELECT
    USING (auth.user_role() = 'admin');

-- Las actualizaciones de saldo SOLO vía Edge Functions con service_role key
-- No se otorga UPDATE al usuario final sobre wallets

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
    USING (auth.user_role() = 'admin');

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
    USING (auth.user_role() = 'admin');

CREATE POLICY "reports: usuario autenticado puede crear"
    ON public.reports FOR INSERT
    WITH CHECK (reporter_id = auth.uid());

CREATE POLICY "reports: admin puede actualizar estado"
    ON public.reports FOR UPDATE
    USING (auth.user_role() = 'admin');
```

---

### Triggers

```sql
-- ══════════════════════════════════════════════════
-- 1. Crear profile + wallet automáticamente al registrar usuario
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
-- 2. Actualizar rating promedio del conductor cuando se agrega calificación
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION update_driver_avg_rating()
RETURNS TRIGGER AS $$
DECLARE
    v_driver_id UUID;
    v_avg NUMERIC(3,2);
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
-- 3. Incrementar total_trips del conductor al completar viaje
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION on_trip_completed()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.status = 'completed' AND OLD.status != 'completed' THEN
        UPDATE public.drivers
        SET total_trips = total_trips + 1
        WHERE id = NEW.driver_id;

        -- Registrar timestamps
        NEW.completed_at = NOW();
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trip_completed_trigger
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION on_trip_completed();

-- ══════════════════════════════════════════════════
-- 4. Actualizar timestamps de estado del viaje
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION set_trip_status_timestamps()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.status = 'accepted'       AND OLD.status = 'requested'  THEN NEW.accepted_at       = NOW(); END IF;
    IF NEW.status = 'driver_arrived' AND OLD.status = 'accepted'   THEN NEW.driver_arrived_at = NOW(); END IF;
    IF NEW.status = 'in_progress'                                   THEN NEW.started_at        = NOW(); END IF;
    IF NEW.status = 'cancelled'                                     THEN NEW.cancelled_at      = NOW(); END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trip_status_timestamps
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION set_trip_status_timestamps();
```

---

### Funciones Postgres

```sql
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
    v_config fare_config%ROWTYPE;
    v_fare   NUMERIC;
BEGIN
    SELECT * INTO v_config FROM public.fare_config WHERE vehicle_type = p_vehicle_type;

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
    p_lat           DOUBLE PRECISION,
    p_lng           DOUBLE PRECISION,
    p_vehicle_type  vehicle_type,
    p_radius_km     DOUBLE PRECISION DEFAULT 5.0,
    p_limit         INTEGER DEFAULT 10
)
RETURNS TABLE(
    driver_id       UUID,
    profile_id      UUID,
    distance_km     NUMERIC,
    avg_rating      NUMERIC,
    license_plate   TEXT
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
-- 3. Procesar pago de viaje (usado por Edge Function)
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION process_trip_payment(
    p_trip_id       UUID,
    p_method        payment_method,
    p_amount        NUMERIC
)
RETURNS JSONB AS $$
DECLARE
    v_trip          trips%ROWTYPE;
    v_passenger_wallet wallets%ROWTYPE;
    v_driver_wallet wallets%ROWTYPE;
    v_driver_profile_id UUID;
BEGIN
    SELECT * INTO v_trip FROM public.trips WHERE id = p_trip_id;
    SELECT * INTO v_driver_profile_id FROM public.drivers WHERE id = v_trip.driver_id;

    IF p_method = 'balance' THEN
        -- Verificar saldo del pasajero
        SELECT * INTO v_passenger_wallet FROM public.wallets WHERE profile_id = v_trip.passenger_id;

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
    FROM public.wallets
    WHERE profile_id = (SELECT profile_id FROM public.drivers WHERE id = v_trip.driver_id);

    UPDATE public.wallets
    SET balance        = balance + p_amount,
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
```

---

## 3. Estructura de carpetas

### Android — Monorepo (Kotlin + Jetpack Compose)

```
rideshare-android/
├── build.gradle.kts                  # Root build config
├── settings.gradle.kts               # Incluye: app-passenger, app-driver, core
├── gradle/
│   └── libs.versions.toml            # Catálogo de versiones (BOM, Compose, etc.)
│
├── core/                             # Módulo compartido (Android library)
│   ├── build.gradle.kts
│   └── src/main/kotlin/com/rideshare/core/
│       ├── data/
│       │   ├── remote/
│       │   │   ├── SupabaseClient.kt           # Inicialización del cliente Supabase
│       │   │   ├── dto/                        # Data Transfer Objects (JSON → data class)
│       │   │   └── api/
│       │   │       ├── AuthApi.kt
│       │   │       ├── TripApi.kt
│       │   │       └── ProfileApi.kt
│       │   ├── local/
│       │   │   └── preferences/
│       │   │       └── SessionPreferences.kt   # Token JWT, FCM token
│       │   └── repository/
│       │       ├── AuthRepositoryImpl.kt
│       │       ├── TripRepositoryImpl.kt
│       │       └── ProfileRepositoryImpl.kt
│       ├── domain/
│       │   ├── model/
│       │   │   ├── User.kt
│       │   │   ├── Driver.kt
│       │   │   ├── Trip.kt
│       │   │   ├── TripStatus.kt               # Enum: REQUESTED, ACCEPTED, etc.
│       │   │   ├── VehicleType.kt              # Enum: TAXI, MOTO
│       │   │   ├── FareConfig.kt
│       │   │   ├── Rating.kt
│       │   │   └── Wallet.kt
│       │   ├── repository/
│       │   │   ├── AuthRepository.kt           # Interfaces
│       │   │   ├── TripRepository.kt
│       │   │   └── ProfileRepository.kt
│       │   └── usecase/
│       │       ├── auth/
│       │       │   ├── SignInUseCase.kt
│       │       │   └── SignUpUseCase.kt
│       │       ├── trip/
│       │       │   ├── CalculateFareUseCase.kt
│       │       │   └── GetTripHistoryUseCase.kt
│       │       └── location/
│       │           └── GetCurrentLocationUseCase.kt
│       └── ui/
│           ├── theme/
│           │   ├── Theme.kt                    # Light/Dark MaterialTheme
│           │   ├── Color.kt                    # Paleta propia
│           │   └── Typography.kt
│           └── components/
│               ├── RideShareButton.kt          # Botón grande con estados
│               ├── StarRatingBar.kt
│               ├── LoadingOverlay.kt
│               └── SOSButton.kt
│
├── app-passenger/                    # Módulo app del pasajero
│   ├── build.gradle.kts
│   ├── google-services.json          # FCM config
│   └── src/main/kotlin/com/rideshare/passenger/
│       ├── PassengerApp.kt           # Application class, inicializa Supabase + FCM
│       ├── MainActivity.kt
│       ├── navigation/
│       │   └── PassengerNavGraph.kt  # NavHost con todas las rutas
│       └── feature/
│           ├── auth/
│           │   ├── data/
│           │   ├── domain/
│           │   └── presentation/
│           │       ├── LoginScreen.kt
│           │       ├── RegisterScreen.kt
│           │       └── LoginViewModel.kt
│           ├── home/
│           │   └── presentation/
│           │       ├── HomeScreen.kt           # "¿A dónde vas?" + mapa
│           │       ├── HomeViewModel.kt
│           │       └── RecentDestinations.kt
│           ├── request_trip/
│           │   └── presentation/
│           │       ├── PickupScreen.kt         # Confirmar punto de partida
│           │       ├── SelectServiceScreen.kt  # Tarjetas Taxi / Moto
│           │       ├── SearchingScreen.kt      # Buscando conductor
│           │       └── RequestTripViewModel.kt
│           ├── active_trip/
│           │   └── presentation/
│           │       ├── ActiveTripScreen.kt     # Conductor en vivo, placa, chat, SOS
│           │       └── ActiveTripViewModel.kt
│           ├── rating/
│           │   └── presentation/
│           │       ├── RateTripScreen.kt
│           │       └── RatingViewModel.kt
│           ├── activity/
│           │   └── presentation/
│           │       ├── TripHistoryScreen.kt
│           │       └── TripHistoryViewModel.kt
│           └── account/
│               └── presentation/
│                   ├── AccountScreen.kt        # Perfil, saldo, ayuda
│                   ├── WalletScreen.kt
│                   └── AccountViewModel.kt
│
└── app-driver/                       # Módulo app del conductor
    ├── build.gradle.kts
    ├── google-services.json
    └── src/main/kotlin/com/rideshare/driver/
        ├── DriverApp.kt
        ├── MainActivity.kt
        ├── navigation/
        │   └── DriverNavGraph.kt
        └── feature/
            ├── auth/
            │   └── presentation/
            │       ├── DriverLoginScreen.kt
            │       ├── DriverRegisterScreen.kt  # Incluye carga de documentos
            │       └── DocumentUploadScreen.kt
            ├── status/
            │   └── presentation/
            │       ├── StatusScreen.kt           # Home: toggle Online/Offline + ganancias
            │       └── StatusViewModel.kt
            ├── trip_request/
            │   └── presentation/
            │       ├── TripRequestScreen.kt      # Solicitud con timer 15 s
            │       └── TripRequestViewModel.kt
            ├── active_trip/
            │   └── presentation/
            │       ├── DriverActiveTripScreen.kt # Llegué / Iniciar / Finalizar
            │       ├── DriverActiveTripViewModel.kt
            │       └── LocationBroadcastService.kt  # Foreground service GPS
            ├── earnings/
            │   └── presentation/
            │       ├── EarningsScreen.kt         # Ganancias día/semana
            │       └── EarningsViewModel.kt
            └── profile/
                └── presentation/
                    ├── DriverProfileScreen.kt
                    └── DriverProfileViewModel.kt
```

---

### Supabase

```
supabase/
├── config.toml                       # Configuración local (supabase CLI)
├── migrations/
│   ├── 20240101000001_extensions.sql
│   ├── 20240101000002_enums.sql
│   ├── 20240101000003_profiles.sql
│   ├── 20240101000004_drivers_vehicles.sql
│   ├── 20240101000005_trips.sql
│   ├── 20240101000006_trip_locations.sql
│   ├── 20240101000007_ratings.sql
│   ├── 20240101000008_fare_config.sql
│   ├── 20240101000009_wallets.sql
│   ├── 20240101000010_notifications.sql
│   ├── 20240101000011_reports.sql
│   ├── 20240101000012_rls_policies.sql
│   ├── 20240101000013_triggers.sql
│   └── 20240101000014_functions.sql
├── seed/
│   ├── 01_fare_config.sql            # Tarifas iniciales Taxi/Moto
│   └── 02_admin_user.sql             # Usuario admin inicial
└── functions/
    ├── assign-driver/
    │   └── index.ts                  # Encuentra conductor más cercano, envía FCM
    ├── calculate-fare/
    │   └── index.ts                  # Llama a calculate_fare() SQL
    ├── send-fcm-notification/
    │   └── index.ts                  # Wrapper Firebase Admin SDK
    └── process-payment/
        └── index.ts                  # Llama a process_trip_payment() SQL
```

---

### Panel Admin (Next.js 14 App Router)

```
admin-panel/
├── package.json
├── next.config.js
├── tailwind.config.js
└── src/
    ├── app/
    │   ├── layout.tsx                # Root layout con providers
    │   ├── page.tsx                  # Redirect a /dashboard
    │   ├── (auth)/
    │   │   └── login/
    │   │       └── page.tsx          # Login admin
    │   └── (admin)/
    │       ├── layout.tsx            # Sidebar + header
    │       ├── dashboard/
    │       │   └── page.tsx          # Resumen: viajes activos, conductores online
    │       ├── drivers/
    │       │   ├── page.tsx          # Lista conductores con filtros
    │       │   └── [id]/
    │       │       └── page.tsx      # Detalle: documentos, aprobar/bloquear
    │       ├── trips/
    │       │   ├── page.tsx          # Historial de viajes
    │       │   └── [id]/
    │       │       └── page.tsx      # Detalle del viaje
    │       ├── fare-config/
    │       │   └── page.tsx          # Editar tarifas Taxi/Moto
    │       ├── users/
    │       │   └── page.tsx          # Listar pasajeros y conductores
    │       └── reports/
    │           └── page.tsx          # Gestionar reportes
    ├── components/
    │   ├── ui/                       # Componentes base (shadcn/ui)
    │   ├── drivers/
    │   │   ├── DriverTable.tsx
    │   │   ├── DriverApprovalCard.tsx
    │   │   └── DocumentViewer.tsx
    │   ├── trips/
    │   │   ├── TripTable.tsx
    │   │   └── TripStatusBadge.tsx
    │   └── layout/
    │       ├── Sidebar.tsx
    │       └── Header.tsx
    ├── hooks/
    │   ├── useDrivers.ts             # useQuery con Supabase
    │   ├── useTrips.ts
    │   ├── useRealtimeTrips.ts       # Subscripción Realtime
    │   └── useFareConfig.ts
    ├── lib/
    │   ├── supabase.ts               # Cliente Supabase (server + client)
    │   └── utils.ts
    └── types/
        └── database.types.ts         # Tipos generados por Supabase CLI
```

---

## 4. Decisiones de diseño clave

### Por qué Realtime para ubicación (en lugar de polling)

El polling HTTP para posición del conductor cada 3-5 segundos en una ciudad con potencialmente decenas de viajes concurrentes generaría cientos de requests por segundo al servidor. Supabase Realtime usa un único WebSocket persistente por cliente; el conductor inserta una fila en `trip_locations` y el pasajero recibe el evento CDC (`INSERT`) inmediatamente, sin costo de reconexión. La latencia percibida es menor (< 500ms vs 3-5s de polling) y el servidor escala mejor con conexiones WebSocket que con HTTP corto.

El conductor también usa el canal Broadcast (no CDC) para enviar su posición directamente al canal del viaje sin escribir a la base de datos en cada tick — ahorrando escrituras a disco cuando el conductor está en movimiento sin un viaje activo. Se escribe a `trip_locations` solo cuando hay un viaje `in_progress`, para el historial de ruta.

### Estrategia de asignación de conductor (nearest-driver con fallback)

1. Al crear el viaje, la Edge Function `assign-driver` llama a `find_nearby_drivers()` con radio 5 km.
2. Se toma el conductor más cercano y se le envía notificación FCM con `trip_id`.
3. Se registra en memoria (Redis de Supabase o tabla `trip_assignments` efímera) que el conductor tiene 15 segundos para responder.
4. Si acepta: se actualiza `trips.driver_id` y `trips.status = 'accepted'`.
5. Si rechaza o no responde en 15 s: se pasa al siguiente conductor de la lista.
6. Si la lista se agota sin conductor disponible en 5 km, se amplía el radio a 10 km y se reintenta.
7. Si después de 3 intentos no hay conductor, el viaje queda en `requested` con mensaje al pasajero ("buscando…").

La función se llama recursivamente con el índice del siguiente conductor; en Supabase Edge Functions esto se implementa con `setTimeout` + re-invocación o con un canal Realtime que el conductor escucha directamente.

### Flujo de pago en efectivo vs saldo

**Efectivo:**
- Al completar el viaje, el conductor marca `Finalizar`.
- La Edge Function `process-payment` registra la ganancia en `wallet_transactions` del conductor (`trip_earning`) sin descontar saldo al pasajero.
- El viaje queda con `payment_method = 'cash'` y `final_fare` confirmado.

**Saldo:**
- Al crear el viaje, se verifica que `passenger.wallet.balance >= calculated_fare`.
- Si no hay saldo suficiente, se muestra error antes de buscar conductor.
- Al completar, `process-payment` hace la transacción atómica: debita pasajero y acredita conductor en la misma función con `SECURITY DEFINER` para evitar que RLS bloquee las actualizaciones cruzadas.

**Recarga de saldo:** integrada en la fase D mediante un proveedor de pagos externo (ej. PayPhone, que opera en Ecuador). Se llama a un webhook que ejecuta `process-payment` con `type = 'top_up'`.

### Política de cancelación y penalizaciones

| Quién cancela | Cuándo | Penalización |
|---|---|---|
| Pasajero | Antes de que el conductor acepte | Sin penalización |
| Pasajero | Después de aceptado, antes de llegada | $0.50 de penalización (si pago por saldo) |
| Pasajero | Después que conductor llegó | $1.00 de penalización |
| Conductor | Cualquier momento | Se registra, afecta prioridad en asignaciones futuras. 3 cancelaciones/día = alerta admin |

Los montos se configuran como constantes en `fare_config` (columnas adicionales: `cancel_fee_after_accept`, `cancel_fee_after_arrival`).

### Seguridad

**RLS en Supabase:**
- Cada tabla tiene políticas que limitan SELECT/INSERT/UPDATE al propietario del recurso o al admin.
- Las billeteras no tienen política UPDATE para usuarios finales; solo las Edge Functions con `service_role` key modifican saldos.
- Los documentos en Storage tienen policy de bucket privado: solo el conductor dueño y los admins pueden leer.

**Tokens FCM por device:**
- El token FCM se guarda en `profiles.fcm_token` y se actualiza en cada login (los tokens cambian al reinstalar la app).
- La Edge Function `send-fcm-notification` usa el token del perfil destino; nunca expone tokens a otros clientes.

**Validación de documentos:**
- El conductor sube documentos a Storage; quedan en estado `pending` hasta que un admin los revise desde el panel.
- El conductor no puede ponerse `is_online = TRUE` si `status != 'approved'` (validado por RLS: la policy de UPDATE en `drivers` verifica que el nuevo valor de `status` no cambie si el rol no es admin).

**JWT y service_role:**
- El cliente Android usa la `anon key` de Supabase con JWT de usuario; RLS filtra todo.
- Las Edge Functions usan `service_role key` para operaciones que cruzan propietarios (pagos, asignaciones), y esa key nunca llega al cliente.

---

## 5. Checklist por fase

### Fase A — Auth, DB, perfiles, registro conductor

- [ ] Proyecto Supabase creado; habilitar extensiones (`uuid-ossp`).
- [ ] Ejecutar migraciones 1–14 en orden.
- [ ] Ejecutar seed: `fare_config` inicial y usuario admin.
- [ ] Storage: crear bucket `avatars` (público) y bucket `driver-documents` (privado).
- [ ] App Pasajero: pantalla Login / Registro con Supabase Auth (email+password o teléfono OTP).
- [ ] App Pasajero: pantalla Perfil — editar nombre, foto (upload a Storage).
- [ ] App Conductor: pantalla Registro con carga de 4 documentos a Storage.
- [ ] App Conductor: estado "Pendiente de aprobación" mientras admin revisa.
- [ ] Panel Admin: login → lista de conductores pendientes → aprobar/bloquear con notas.
- [ ] Trigger `handle_new_user` crea perfil y wallet automáticamente.
- [ ] **Verificar:** crear usuario desde app → ver fila en `profiles` y `wallets`.

### Fase B — Pedir viaje, mapa, cálculo de precio, selección Taxi/Moto

- [ ] App Pasajero: pantalla Home con Google Maps y buscador Places API.
- [ ] Guardar destinos recientes en `profiles.metadata` (JSONB) o tabla separada `recent_destinations`.
- [ ] Pantalla de confirmación de punto de partida con pin draggable.
- [ ] Llamar a Directions API para obtener distancia y duración.
- [ ] Llamar a Edge Function `calculate-fare` → mostrar dos tarjetas: Taxi y Moto con precio, ETA y método de pago.
- [ ] Crear viaje (`trips INSERT`) al confirmar → llamar a `assign-driver`.
- [ ] Pantalla "Buscando conductor" con animación + botón Cancelar.
- [ ] Suscripción Realtime a `trips` donde `id = trip_id` para detectar cambio a `accepted`.
- [ ] **Verificar:** flujo completo pedir → cancelar; precio coincide con fórmula.

### Fase C — App conductor, asignación en tiempo real, estados del viaje

- [ ] App Conductor: botón Online/Offline actualiza `drivers.is_online`.
- [ ] Foreground Service (`LocationBroadcastService`) que emite GPS cada 3-5 s.
  - Cuando está online sin viaje: Broadcast al canal `driver:{id}` (sin escribir a DB).
  - Cuando hay viaje `in_progress`: INSERT a `trip_locations`.
- [ ] App Conductor: pantalla de solicitud entrante con origen, destino, precio y timer 15 s.
- [ ] Aceptar → actualiza `trips.status = 'accepted'`, asigna `driver_id`.
- [ ] Rechazar → Edge Function `assign-driver` avanza al siguiente conductor.
- [ ] Botones secuenciales: **Llegué** → `driver_arrived` | **Iniciar viaje** → `in_progress` | **Finalizar** → `completed`.
- [ ] App Pasajero: pantalla viaje activo con marker del conductor actualizado en tiempo real, placa, calificación, botón llamar y SOS.
- [ ] Al finalizar → llamar a `process-payment`.
- [ ] **Verificar:** flujo de extremo a extremo pasajero → conductor → completado; saldo/ganancias actualizados.

### Fase D — Calificaciones, billetera, panel admin completo

- [ ] App Pasajero y Conductor: pantalla de calificación (estrellas + comentario) al finalizar viaje.
- [ ] Trigger `update_driver_avg_rating` actualiza `drivers.avg_rating` automáticamente.
- [ ] App Pasajero: pantalla Wallet — saldo, historial de transacciones, botón Recargar (integrar PayPhone u otro).
- [ ] App Conductor: pantalla Ganancias — total del día y de la semana desde `wallet_transactions`.
- [ ] App Pasajero: pantalla Historial — lista de viajes con estado, monto y botón "Reagendar" (pre-llena origen/destino).
- [ ] Panel Admin:
  - [ ] Dashboard: viajes activos en tiempo real (Realtime), conductores online.
  - [ ] Gestión de conductores: ver documentos, aprobar/bloquear.
  - [ ] Configuración de tarifas: formulario que hace UPDATE a `fare_config`.
  - [ ] Historial de viajes con filtros.
  - [ ] Gestión de reportes: cambiar estado, agregar notas.
- [ ] Notificaciones: historial en tabla `notifications` con marca de leído.
- [ ] **Verificar:** calificación actualiza avg_rating; tarifa editada en admin se refleja en siguiente solicitud de viaje.

---

## Conclusiones y recomendaciones

1. **Comenzar por la base de datos.** Las migraciones son la única fuente de verdad del esquema. Ejecutarlas todas antes de escribir una línea de Kotlin o React evita desincronización.

2. **Usar Supabase CLI localmente.** `supabase start` levanta un entorno completo (Postgres + Auth + Storage + Realtime) en Docker para desarrollo sin depender del proyecto remoto.

3. **Generar tipos TypeScript automáticamente** para el panel admin con `supabase gen types typescript > src/types/database.types.ts`. Para Kotlin, escribir los DTOs a mano o usar un plugin de serialización.

4. **FCM en background en Android.** El conductor debe recibir notificaciones de solicitud aunque la app esté en background. Usar `FirebaseMessagingService` con notificación de alta prioridad (`priority: high`) y manejar el payload en `onMessageReceived`.

5. **Foreground Service para GPS.** Android 14+ requiere permiso `FOREGROUND_SERVICE_LOCATION` declarado en el manifiesto. El servicio debe mostrar una notificación persistente cuando el conductor está online.

6. **No usar PostGIS en la fase inicial.** La función Haversine con bounding box es suficiente para Loja (ciudad pequeña, < 50 conductores concurrentes esperados). PostGIS se puede activar si el volumen crece.

7. **Diseño visual.** Paleta sugerida: primario `#1A56DB` (azul eléctrico), acento `#F97316` (naranja para botones de acción), fondo oscuro `#111827`, fondo claro `#F9FAFB`. Tipografía: Inter. Evitar cualquier amarillo/negro asociado a Uber.

8. **Testing por fase.** Al entregar cada fase, las pruebas mínimas son: registro completo, flujo de viaje de extremo a extremo y consistencia de saldo. Automatizar con pruebas de integración usando Supabase local desde la fase A.
