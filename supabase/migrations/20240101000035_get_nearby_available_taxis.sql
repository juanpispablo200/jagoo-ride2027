-- Public fleet proximity RPC for authenticated passengers to view nearby online taxis on the map
CREATE OR REPLACE FUNCTION public.get_nearby_available_taxis(
    p_lat double precision,
    p_lng double precision,
    p_radius_km double precision DEFAULT 10.0,
    p_limit integer DEFAULT 12
)
RETURNS TABLE(
    id uuid,
    current_lat double precision,
    current_lng double precision,
    distance_km numeric,
    license_plate text
)
LANGUAGE plpgsql
STABLE SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    RETURN QUERY
    WITH candidates AS (
        SELECT
            d.id,
            d.current_lat,
            d.current_lng,
            ROUND(
                (6371 * ACOS(
                    LEAST(1.0::DOUBLE PRECISION, GREATEST(-1.0::DOUBLE PRECISION,
                        COS(RADIANS(p_lat)) * COS(RADIANS(d.current_lat)) *
                        COS(RADIANS(d.current_lng) - RADIANS(p_lng)) +
                        SIN(RADIANS(p_lat)) * SIN(RADIANS(d.current_lat))
                    ))
                ))::NUMERIC, 2
            ) AS distance_km,
            d.license_plate
        FROM public.drivers d
        JOIN public.profiles p ON p.id = d.profile_id
        WHERE d.is_online = TRUE
          AND d.status = 'approved'
          AND p.is_active = TRUE
          AND d.vehicle_type = 'taxi'
          AND d.current_lat IS NOT NULL
          AND d.current_lng IS NOT NULL
          AND GREATEST(COALESCE(d.location_updated_at, d.updated_at), d.updated_at) >= NOW() - INTERVAL '2 hours'
          AND d.id NOT IN (
              SELECT t.driver_id FROM public.trips t
              WHERE t.status IN ('accepted', 'driver_arrived', 'in_progress')
                AND t.driver_id IS NOT NULL
          )
    )
    SELECT c.id, c.current_lat, c.current_lng, c.distance_km, c.license_plate
    FROM candidates c
    WHERE c.distance_km <= p_radius_km
    ORDER BY c.distance_km ASC
    LIMIT p_limit;
END;
$$;

REVOKE ALL ON FUNCTION public.get_nearby_available_taxis(double precision, double precision, double precision, integer) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.get_nearby_available_taxis(double precision, double precision, double precision, integer) TO authenticated, service_role;
