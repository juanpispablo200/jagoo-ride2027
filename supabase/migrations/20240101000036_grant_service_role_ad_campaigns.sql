-- Grant full CRUD privileges on ad_campaigns to service_role (used by admin-panel server actions)
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.ad_campaigns TO service_role;
GRANT EXECUTE ON FUNCTION public.increment_ad_impression(uuid) TO service_role;
GRANT EXECUTE ON FUNCTION public.increment_ad_click(uuid) TO service_role;
