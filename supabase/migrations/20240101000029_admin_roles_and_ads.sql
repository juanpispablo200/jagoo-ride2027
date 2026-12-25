-- Migración 029: Roles Administrativos Granulares (RBAC) + Módulo de Publicidad (Banners y Videos)
-- Compatible con Supabase Postgres 17 y RLS optimizado

-- 1. Enum de sub-roles administrativos
DO $$ BEGIN
    CREATE TYPE public.admin_subrole AS ENUM (
        'super_admin',
        'ads_manager',
        'moderator',
        'finance',
        'auditor'
    );
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

-- 2. Columna admin_role en profiles (retrocompatible: admins existentes pasan a super_admin)
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS admin_role public.admin_subrole;

UPDATE public.profiles
SET admin_role = 'super_admin'
WHERE role = 'admin' AND admin_role IS NULL;

CREATE INDEX IF NOT EXISTS idx_profiles_admin_role
    ON public.profiles (admin_role)
    WHERE role = 'admin';

-- 3. Helper seguro para verificar roles administrativos en RLS
CREATE OR REPLACE FUNCTION public.has_admin_role(allowed_roles public.admin_subrole[])
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.profiles p
        WHERE p.id = (SELECT auth.uid())
          AND p.role = 'admin'
          AND COALESCE(p.is_active, true) = true
          AND COALESCE(p.admin_role, 'super_admin'::public.admin_subrole) = ANY(allowed_roles)
    );
$$;

-- 4. Tabla de campañas publicitarias (banners y videos cortos propios)
CREATE TABLE IF NOT EXISTS public.ad_campaigns (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    title text NOT NULL CHECK (char_length(trim(title)) BETWEEN 2 AND 140),
    description text,
    media_type text NOT NULL CHECK (media_type IN ('banner', 'video')),
    media_url text NOT NULL,
    target_url text,
    placement text NOT NULL DEFAULT 'passenger_home'
        CHECK (placement IN ('passenger_home', 'passenger_searching', 'driver_offline', 'all')),
    audience text NOT NULL DEFAULT 'both'
        CHECK (audience IN ('passenger', 'driver', 'both')),
    is_active boolean NOT NULL DEFAULT true,
    priority integer NOT NULL DEFAULT 0,
    starts_at timestamptz,
    ends_at timestamptz,
    impressions_count bigint NOT NULL DEFAULT 0 CHECK (impressions_count >= 0),
    clicks_count bigint NOT NULL DEFAULT 0 CHECK (clicks_count >= 0),
    created_by uuid REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CHECK (ends_at IS NULL OR starts_at IS NULL OR ends_at > starts_at)
);

CREATE INDEX IF NOT EXISTS idx_ad_campaigns_active_placement
    ON public.ad_campaigns (placement, audience, priority DESC)
    WHERE is_active = true;

CREATE INDEX IF NOT EXISTS idx_ad_campaigns_created_by
    ON public.ad_campaigns (created_by);

-- Trigger updated_at
CREATE OR REPLACE FUNCTION public.set_ad_campaigns_updated_at()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ad_campaigns_updated_at ON public.ad_campaigns;
CREATE TRIGGER trg_ad_campaigns_updated_at
    BEFORE UPDATE ON public.ad_campaigns
    FOR EACH ROW
    EXECUTE FUNCTION public.set_ad_campaigns_updated_at();

-- 5. RLS en ad_campaigns
ALTER TABLE public.ad_campaigns ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "ad_campaigns_public_read_active" ON public.ad_campaigns;
CREATE POLICY "ad_campaigns_public_read_active"
    ON public.ad_campaigns
    FOR SELECT
    TO authenticated, anon
    USING (
        is_active = true
        AND (starts_at IS NULL OR starts_at <= now())
        AND (ends_at IS NULL OR ends_at >= now())
    );

DROP POLICY IF EXISTS "ad_campaigns_admin_read_all" ON public.ad_campaigns;
CREATE POLICY "ad_campaigns_admin_read_all"
    ON public.ad_campaigns
    FOR SELECT
    TO authenticated
    USING (
        public.has_admin_role(ARRAY['super_admin', 'ads_manager', 'auditor']::public.admin_subrole[])
    );

DROP POLICY IF EXISTS "ad_campaigns_admin_manage" ON public.ad_campaigns;
CREATE POLICY "ad_campaigns_admin_manage"
    ON public.ad_campaigns
    FOR ALL
    TO authenticated
    USING (
        public.has_admin_role(ARRAY['super_admin', 'ads_manager']::public.admin_subrole[])
    )
    WITH CHECK (
        public.has_admin_role(ARRAY['super_admin', 'ads_manager']::public.admin_subrole[])
    );

-- 6. RPCs atómicas para métricas de anuncios desde las apps móviles
CREATE OR REPLACE FUNCTION public.increment_ad_impression(p_ad_id uuid)
RETURNS void
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
    UPDATE public.ad_campaigns
    SET impressions_count = impressions_count + 1
    WHERE id = p_ad_id AND is_active = true;
$$;

CREATE OR REPLACE FUNCTION public.increment_ad_click(p_ad_id uuid)
RETURNS void
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
    UPDATE public.ad_campaigns
    SET clicks_count = clicks_count + 1
    WHERE id = p_ad_id AND is_active = true;
$$;

GRANT EXECUTE ON FUNCTION public.increment_ad_impression(uuid) TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.increment_ad_click(uuid) TO authenticated, anon;

-- 7. Bucket público de Storage para banners y videos cortos (máx 25MB)
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'ads-media',
    'ads-media',
    true,
    26214400,
    ARRAY['image/jpeg', 'image/png', 'image/webp', 'video/mp4', 'video/webm']
)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "ads_media_public_read" ON storage.objects;
CREATE POLICY "ads_media_public_read"
    ON storage.objects
    FOR SELECT
    TO public
    USING (bucket_id = 'ads-media');

DROP POLICY IF EXISTS "ads_media_admin_write" ON storage.objects;
CREATE POLICY "ads_media_admin_write"
    ON storage.objects
    FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'ads-media'
        AND public.has_admin_role(ARRAY['super_admin', 'ads_manager']::public.admin_subrole[])
    );

DROP POLICY IF EXISTS "ads_media_admin_delete" ON storage.objects;
CREATE POLICY "ads_media_admin_delete"
    ON storage.objects
    FOR DELETE
    TO authenticated
    USING (
        bucket_id = 'ads-media'
        AND public.has_admin_role(ARRAY['super_admin', 'ads_manager']::public.admin_subrole[])
    );
