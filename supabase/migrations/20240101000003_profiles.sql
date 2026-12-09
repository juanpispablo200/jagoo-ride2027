-- Tabla: profiles
-- Extiende auth.users de Supabase.
-- Se crea automáticamente vía trigger al registrar un usuario (ver 000013_triggers.sql).

CREATE TABLE public.profiles (
    id          UUID        PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name   TEXT        NOT NULL,
    phone       TEXT        UNIQUE,
    avatar_url  TEXT,                               -- URL en Supabase Storage
    role        user_role   NOT NULL DEFAULT 'passenger',
    fcm_token   TEXT,                               -- Token FCM del dispositivo actual
    is_active   BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_profiles_role  ON public.profiles(role);
CREATE INDEX idx_profiles_phone ON public.profiles(phone);

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
