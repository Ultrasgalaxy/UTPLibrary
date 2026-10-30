-- El ciclo de vida de un ejemplar pasa por RESERVADO cuando el usuario
-- confirma la reserva del préstamo. Se reemplaza la restricción CHECK vigente.

ALTER TABLE public.ejemplares
    DROP CONSTRAINT IF EXISTS ck_ejemplares_estado;

ALTER TABLE public.ejemplares
    DROP CONSTRAINT IF EXISTS ejemplares_estado_check;

ALTER TABLE public.ejemplares
    ADD CONSTRAINT ck_ejemplares_estado CHECK (estado IN ('DISPONIBLE', 'PRESTADO', 'RESERVADO'));
