-- 1. Relax stale GPS window from 15 minutes to 2 hours so parked/waiting online taxis are always discoverable
CREATE OR REPLACE FUNCTION public.find_nearby_drivers(
    lat double precision,
    lng double precision,
    vehicle_type_param public.vehicle_type,
    radius_km double precision DEFAULT 5.0,
    result_limit integer DEFAULT 10,
    p_trip_id uuid DEFAULT NULL::uuid
)
RETURNS TABLE(
    id uuid,
    profile_id uuid,
    full_name text,
    fcm_token text,
    distance_km numeric,
    avg_rating numeric,
    license_plate text
)
LANGUAGE plpgsql
STABLE SECURITY DEFINER
SET search_path TO 'public'
AS $function$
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
          AND GREATEST(COALESCE(d.location_updated_at, d.updated_at), d.updated_at) >= NOW() - INTERVAL '2 hours'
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
$function$;

REVOKE EXECUTE ON FUNCTION public.find_nearby_drivers(double precision, double precision, public.vehicle_type, double precision, integer, uuid) FROM anon;

-- 2. Automatically refresh location_updated_at whenever a driver goes online with valid coordinates
CREATE OR REPLACE FUNCTION public.touch_driver_location_on_online()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public
AS $$
BEGIN
    IF NEW.is_online = TRUE AND NEW.current_lat IS NOT NULL AND NEW.current_lng IS NOT NULL THEN
        IF OLD.is_online IS DISTINCT FROM TRUE OR NEW.location_updated_at IS NULL THEN
            NEW.location_updated_at := NOW();
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_touch_driver_location_on_online ON public.drivers;
CREATE TRIGGER trg_touch_driver_location_on_online
BEFORE UPDATE ON public.drivers
FOR EACH ROW
EXECUTE FUNCTION public.touch_driver_location_on_online();
