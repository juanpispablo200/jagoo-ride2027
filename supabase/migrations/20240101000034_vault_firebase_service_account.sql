-- Secure service_role-only helper to read FIREBASE_SERVICE_ACCOUNT_JSON from Supabase Vault
CREATE OR REPLACE FUNCTION public.get_firebase_service_account()
RETURNS text
LANGUAGE sql
STABLE SECURITY DEFINER
SET search_path = public, vault
AS $$
  SELECT decrypted_secret
  FROM vault.decrypted_secrets
  WHERE name = 'FIREBASE_SERVICE_ACCOUNT_JSON'
  ORDER BY updated_at DESC
  LIMIT 1;
$$;

REVOKE ALL ON FUNCTION public.get_firebase_service_account() FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.get_firebase_service_account() TO service_role;
