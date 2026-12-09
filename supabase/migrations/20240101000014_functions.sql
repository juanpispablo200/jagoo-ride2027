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
