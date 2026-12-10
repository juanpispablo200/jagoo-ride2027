-- Fase D: Tabla de solicitudes de recarga de saldo
-- Esta migración SOLO crea la tabla nueva; no modifica tablas existentes.

CREATE TABLE public.top_up_requests (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id UUID NOT NULL REFERENCES public.profiles(id),
  amount NUMERIC(10,2) NOT NULL CHECK (amount >= 1.00 AND amount <= 100.00),
  method TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending','approved','rejected')),
  admin_notes TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_top_up_requests_user ON public.top_up_requests(user_id);
CREATE INDEX idx_top_up_requests_status ON public.top_up_requests(status);

ALTER TABLE public.top_up_requests ENABLE ROW LEVEL SECURITY;

-- Trigger para updated_at
CREATE TRIGGER top_up_requests_updated_at
    BEFORE UPDATE ON public.top_up_requests
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- RLS: el usuario ve sus propias solicitudes
CREATE POLICY "top_up: usuario ve las suyas"
  ON public.top_up_requests FOR SELECT
  USING (user_id = auth.uid());

-- RLS: el usuario puede crear su propia solicitud
CREATE POLICY "top_up: usuario crea solicitud"
  ON public.top_up_requests FOR INSERT
  WITH CHECK (user_id = auth.uid());

-- RLS: admin ve todas
CREATE POLICY "top_up: admin ve todas"
  ON public.top_up_requests FOR SELECT
  USING (public.user_role() = 'admin');

-- RLS: admin puede actualizar (aprobar/rechazar)
CREATE POLICY "top_up: admin actualiza"
  ON public.top_up_requests FOR UPDATE
  USING (public.user_role() = 'admin');
