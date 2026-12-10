-- Fase D: Función RPC para aprobar solicitudes de recarga de forma atómica.
-- Usa SECURITY DEFINER para bypassear RLS (ejecutada con privilegios del owner).
-- Seguridad:
--  * Solo la puede ejecutar el panel admin (service_role) o un admin autenticado.
--  * El usuario y el monto se derivan de la fila de top_up_requests, nunca de parámetros.
--  * Solo se puede aprobar una solicitud en estado 'pending' (una sola vez).

CREATE OR REPLACE FUNCTION public.approve_top_up_request(
  p_request_id UUID
) RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_jwt_role   TEXT;
  v_is_admin   BOOLEAN;
  v_user_id    UUID;
  v_amount     NUMERIC;
  v_status     TEXT;
  v_wallet_id  UUID;
  v_balance_before NUMERIC;
BEGIN
  -- Verificar el llamador: service_role (panel admin) o perfil con rol admin.
  v_jwt_role := COALESCE(
    NULLIF(current_setting('request.jwt.claims', true), '')
      ::json ->> 'role',
    ''
  );

  SELECT role = 'admin' INTO v_is_admin
  FROM public.profiles WHERE id = auth.uid();

  IF v_jwt_role IS DISTINCT FROM 'service_role' AND COALESCE(v_is_admin, FALSE) IS NOT TRUE THEN
    RAISE EXCEPTION 'Solo un administrador puede aprobar recargas';
  END IF;

  -- Cargar y bloquear la solicitud: el monto y el usuario salen de la fila.
  SELECT user_id, amount, status
    INTO v_user_id, v_amount, v_status
  FROM public.top_up_requests
  WHERE id = p_request_id
  FOR UPDATE;

  IF v_user_id IS NULL THEN
    RAISE EXCEPTION 'Solicitud de recarga no encontrada';
  END IF;

  IF v_status <> 'pending' THEN
    RAISE EXCEPTION 'La solicitud ya fue procesada (estado: %)', v_status;
  END IF;

  -- Bloquear la fila del wallet para evitar condiciones de carrera
  SELECT id, balance INTO v_wallet_id, v_balance_before
  FROM public.wallets WHERE profile_id = v_user_id FOR UPDATE;

  IF v_wallet_id IS NULL THEN
    RAISE EXCEPTION 'Wallet no encontrada para el usuario %', v_user_id;
  END IF;

  -- Actualizar el saldo del wallet
  UPDATE public.wallets
  SET balance = balance + v_amount, updated_at = NOW()
  WHERE id = v_wallet_id;

  -- Registrar la transacción
  INSERT INTO public.wallet_transactions (wallet_id, type, amount, balance_before, balance_after, description)
  VALUES (v_wallet_id, 'top_up', v_amount, v_balance_before, v_balance_before + v_amount, 'Recarga aprobada por administrador');

  -- Actualizar el estado de la solicitud
  UPDATE public.top_up_requests
  SET status = 'approved', updated_at = NOW()
  WHERE id = p_request_id;
END;
$$;

-- El RPC solo debe ser alcanzable por el panel (service_role) o un admin autenticado.
REVOKE EXECUTE ON FUNCTION public.approve_top_up_request(UUID) FROM anon, authenticated;
