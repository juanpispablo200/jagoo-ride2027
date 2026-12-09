-- Crear buckets de Storage y sus políticas RLS

-- ══════════════════════════════════════════════════
-- Bucket: driver-documents (privado)
-- Almacena cédula, licencia y foto del vehículo del conductor
-- ══════════════════════════════════════════════════
INSERT INTO storage.buckets (id, name, public)
VALUES ('driver-documents', 'driver-documents', false)
ON CONFLICT (id) DO NOTHING;

-- ══════════════════════════════════════════════════
-- Bucket: avatars (público)
-- Almacena fotos de perfil de usuarios
-- ══════════════════════════════════════════════════
INSERT INTO storage.buckets (id, name, public)
VALUES ('avatars', 'avatars', true)
ON CONFLICT (id) DO NOTHING;

-- ══════════════════════════════════════════════════
-- Políticas para driver-documents
-- ══════════════════════════════════════════════════
CREATE POLICY "driver-documents: conductor sube sus propios archivos"
    ON storage.objects FOR INSERT
    WITH CHECK (
        bucket_id = 'driver-documents' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );

CREATE POLICY "driver-documents: conductor ve sus propios archivos"
    ON storage.objects FOR SELECT
    USING (
        bucket_id = 'driver-documents' AND (
            auth.uid()::text = (storage.foldername(name))[1]
            OR EXISTS (
                SELECT 1 FROM public.profiles
                WHERE id = auth.uid() AND role = 'admin'
            )
        )
    );

CREATE POLICY "driver-documents: conductor elimina sus propios archivos"
    ON storage.objects FOR DELETE
    USING (
        bucket_id = 'driver-documents' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );

-- ══════════════════════════════════════════════════
-- Políticas para avatars
-- ══════════════════════════════════════════════════
CREATE POLICY "avatars: acceso público de lectura"
    ON storage.objects FOR SELECT
    USING (bucket_id = 'avatars');

CREATE POLICY "avatars: usuario gestiona su propio avatar"
    ON storage.objects FOR INSERT
    WITH CHECK (
        bucket_id = 'avatars' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );

CREATE POLICY "avatars: usuario actualiza su propio avatar"
    ON storage.objects FOR UPDATE
    USING (
        bucket_id = 'avatars' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );

CREATE POLICY "avatars: usuario elimina su propio avatar"
    ON storage.objects FOR DELETE
    USING (
        bucket_id = 'avatars' AND
        auth.uid()::text = (storage.foldername(name))[1]
    );
