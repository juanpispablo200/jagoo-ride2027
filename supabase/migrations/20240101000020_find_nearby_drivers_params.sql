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
