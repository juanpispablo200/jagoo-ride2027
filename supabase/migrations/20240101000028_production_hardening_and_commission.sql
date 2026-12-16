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
        c.id,
        c.profile_id,
        c.full_name,
        c.fcm_token,
        c.distance_km,
        c.avg_rating,
        c.license_plate
    FROM candidates c
    WHERE c.distance_km <= radius_km
    ORDER BY c.distance_km ASC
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
