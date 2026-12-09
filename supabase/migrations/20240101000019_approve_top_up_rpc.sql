-- Fase D: Función RPC para aprobar solicitudes de recarga de forma atómica.
-- Usa SECURITY DEFINER para bypassear RLS (ejecutada con privilegios del owner).

CREATE OR REPLACE FUNCTION public.approve_top_up_request(
  p_request_id UUID,
  p_user_id UUID,
  p_amount NUMERIC
) RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
  v_wallet_id UUID;
  v_balance_before NUMERIC;
BEGIN
  -- Bloquear la fila del wallet para evitar condiciones de carrera
  SELECT id, balance INTO v_wallet_id, v_balance_before
  FROM public.wallets WHERE profile_id = p_user_id FOR UPDATE;

  IF v_wallet_id IS NULL THEN
    RAISE EXCEPTION 'Wallet no encontrada para el usuario %', p_user_id;
  END IF;

  -- Actualizar el saldo del wallet
  UPDATE public.wallets
  SET balance = balance + p_amount, updated_at = NOW()
  WHERE id = v_wallet_id;

  -- Registrar la transacción
  INSERT INTO public.wallet_transactions (wallet_id, type, amount, balance_before, balance_after, description)
  VALUES (v_wallet_id, 'top_up', p_amount, v_balance_before, v_balance_before + p_amount, 'Recarga aprobada por administrador');

  -- Actualizar el estado de la solicitud
  UPDATE public.top_up_requests
  SET status = 'approved', updated_at = NOW()
  WHERE id = p_request_id;
END;
$$;
