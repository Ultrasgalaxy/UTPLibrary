-- Índices para consultas frecuentes del catálogo y del panel de administración.
-- Las columnas únicas ya tienen índice implícito y no se repiten.

CREATE INDEX IF NOT EXISTS idx_libros_categoria ON public.libros (categoria_id);
CREATE INDEX IF NOT EXISTS idx_ejemplares_libro ON public.ejemplares (libro_id);
CREATE INDEX IF NOT EXISTS idx_solicitudes_usuario ON public.solicitudes (usuario_id);
CREATE INDEX IF NOT EXISTS idx_solicitudes_ejemplar ON public.solicitudes (ejemplar_id);
CREATE INDEX IF NOT EXISTS idx_prestamos_usuario ON public.prestamos (usuario_id);
CREATE INDEX IF NOT EXISTS idx_prestamos_ejemplar ON public.prestamos (ejemplar_id);
