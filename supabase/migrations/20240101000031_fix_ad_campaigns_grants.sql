-- Grant required table privileges on public.ad_campaigns (RLS policies already enforce row-level security)
GRANT SELECT ON public.ad_campaigns TO anon, authenticated;
GRANT INSERT, UPDATE, DELETE ON public.ad_campaigns TO authenticated;

-- Also ensure execute grants on ad telemetry RPCs
GRANT EXECUTE ON FUNCTION public.increment_ad_impression(uuid) TO anon, authenticated;
GRANT EXECUTE ON FUNCTION public.increment_ad_click(uuid) TO anon, authenticated;
