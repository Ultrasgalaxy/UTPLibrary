-- Datos de recogida y plazo del prestamo para las solicitudes.
-- Columnas opcionales para no romper las solicitudes demo ya existentes.

ALTER TABLE public.solicitudes
    ADD COLUMN IF NOT EXISTS sede VARCHAR(50);

ALTER TABLE public.solicitudes
    ADD COLUMN IF NOT EXISTS fecha_devolucion_estimada DATE;

-- Datos de contacto del solicitante para la reserva de un préstamo.
ALTER TABLE public.solicitudes
    ADD COLUMN IF NOT EXISTS telefono VARCHAR(30);

-- El ciclo de vida de un ejemplar pasa por RESERVADO cuando el usuario
-- confirma la reserva del préstamo.
ALTER TABLE public.ejemplares
    DROP CONSTRAINT IF EXISTS ck_ejemplares_estado;

ALTER TABLE public.ejemplares
    ADD CONSTRAINT ck_ejemplares_estado CHECK (estado IN ('DISPONIBLE', 'PRESTADO', 'RESERVADO'));
