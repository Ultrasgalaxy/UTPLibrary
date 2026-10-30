-- Datos de recogida y plazo del préstamo para las solicitudes.
-- Columnas opcionales para no romper las solicitudes demo ya existentes.

ALTER TABLE public.solicitudes
    ADD COLUMN IF NOT EXISTS sede VARCHAR(50);

ALTER TABLE public.solicitudes
    ADD COLUMN IF NOT EXISTS fecha_devolucion_estimada DATE;
