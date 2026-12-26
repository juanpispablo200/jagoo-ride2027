-- 1. Lock search_path on functions flagged by Supabase security advisor
ALTER FUNCTION public.calculate_fare(public.vehicle_type, numeric, numeric) SET search_path = public;
ALTER FUNCTION public.on_trip_completed() SET search_path = public;
ALTER FUNCTION public.set_ad_campaigns_updated_at() SET search_path = public;
ALTER FUNCTION public.set_trip_status_timestamps() SET search_path = public;
ALTER FUNCTION public.update_updated_at() SET search_path = public;
ALTER FUNCTION public.enforce_driver_online_status() SET search_path = public;

-- 2. Revoke unnecessary anon EXECUTE on sensitive SECURITY DEFINER RPCs
REVOKE EXECUTE ON FUNCTION public.approve_top_up_request(uuid) FROM anon;
REVOKE EXECUTE ON FUNCTION public.find_nearby_drivers(double precision, double precision, public.vehicle_type, double precision, integer, uuid) FROM anon;
