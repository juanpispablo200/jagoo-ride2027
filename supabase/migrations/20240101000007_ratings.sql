-- Tabla: ratings

CREATE TABLE public.ratings (
    id          UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    trip_id     UUID        NOT NULL REFERENCES public.trips(id) ON DELETE CASCADE,
    rater_id    UUID        NOT NULL REFERENCES public.profiles(id),    -- Quien califica
    rated_id    UUID        NOT NULL REFERENCES public.profiles(id),    -- A quien califica
    stars       SMALLINT    NOT NULL CHECK (stars BETWEEN 1 AND 5),
    comment     TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (trip_id, rater_id)   -- Un usuario no puede calificar el mismo viaje dos veces
);

CREATE INDEX idx_ratings_rated ON public.ratings(rated_id);
CREATE INDEX idx_ratings_trip  ON public.ratings(trip_id);

ALTER TABLE public.ratings ENABLE ROW LEVEL SECURITY;
