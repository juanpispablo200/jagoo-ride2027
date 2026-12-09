CREATE TABLE public.trip_assignments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    trip_id UUID NOT NULL REFERENCES public.trips(id) ON DELETE CASCADE,
    driver_id UUID NOT NULL REFERENCES public.drivers(id),
    notified_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    response TEXT,
    responded_at TIMESTAMPTZ
);
CREATE INDEX idx_trip_assignments_trip ON public.trip_assignments(trip_id);

ALTER TABLE public.trip_assignments ENABLE ROW LEVEL SECURITY;

CREATE POLICY "trip_assignments: conductor ve las suyas"
    ON public.trip_assignments FOR SELECT
    USING (driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid()));

CREATE POLICY "trip_assignments: conductor actualiza su respuesta"
    ON public.trip_assignments FOR UPDATE
    USING (driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid()))
    WITH CHECK (driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid()));

CREATE POLICY "trip_assignments: admin ve todas"
    ON public.trip_assignments FOR SELECT
    USING (auth.user_role() = 'admin');
