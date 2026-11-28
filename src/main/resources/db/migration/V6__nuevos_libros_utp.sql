-- Migración V6: Nuevos libros y categorías de referencia académica real de la UTP.

-- 1. Insertar nuevas categorías si no existen
INSERT INTO public.categorias (nombre) VALUES ('Inteligencia Artificial') ON CONFLICT (nombre) DO NOTHING;
INSERT INTO public.categorias (nombre) VALUES ('Investigación') ON CONFLICT (nombre) DO NOTHING;
INSERT INTO public.categorias (nombre) VALUES ('Negocios y Finanzas') ON CONFLICT (nombre) DO NOTHING;
INSERT INTO public.categorias (nombre) VALUES ('Ciencias Básicas') ON CONFLICT (nombre) DO NOTHING;

-- 2. Insertar nuevos libros (B-013 al B-020)
INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-013', 'Inteligencia Artificial: Un Enfoque Moderno', 'Stuart Russell y Peter Norvig', '9780134610993', 2020, c.id
FROM public.categorias c WHERE c.nombre = 'Inteligencia Artificial'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-014', 'Deep Learning', 'Ian Goodfellow, Yoshua Bengio y Aaron Courville', '9780262035613', 2016, c.id
FROM public.categorias c WHERE c.nombre = 'Inteligencia Artificial'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-015', 'Metodología de la Investigación Científica', 'Hernández Sampieri', '9781456260965', 2018, c.id
FROM public.categorias c WHERE c.nombre = 'Investigación'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-016', 'Administración: Una Perspectiva Global y Empresarial', 'Harold Koontz', '9781456264031', 2020, c.id
FROM public.categorias c WHERE c.nombre = 'Negocios y Finanzas'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-017', 'Física Universitaria con Física Moderna', 'Hugh D. Young y Roger A. Freedman', '9786073250917', 2020, c.id
FROM public.categorias c WHERE c.nombre = 'Ciencias Básicas'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-018', 'Química la Ciencia Central', 'Theodore L. Brown', '9786073248310', 2018, c.id
FROM public.categorias c WHERE c.nombre = 'Ciencias Básicas'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-019', 'Clean Code: Código Limpio', 'Robert C. Martin', '9780132350884', 2008, c.id
FROM public.categorias c WHERE c.nombre = 'Programación'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-020', 'Diseño de Sistemas de Software Concurrente y en la Nube', 'Mark Richards', '9781492043454', 2020, c.id
FROM public.categorias c WHERE c.nombre = 'Arquitectura de Software'
ON CONFLICT (codigo) DO NOTHING;

-- 3. Insertar ejemplares (2 por cada nuevo libro: B-013 a B-020)
INSERT INTO public.ejemplares (codigo, estado, libro_id)
SELECT l.codigo || '-1', 'DISPONIBLE', l.id
FROM public.libros l
WHERE l.codigo BETWEEN 'B-013' AND 'B-020'
  AND NOT EXISTS (SELECT 1 FROM public.ejemplares e WHERE e.codigo = l.codigo || '-1');

INSERT INTO public.ejemplares (codigo, estado, libro_id)
SELECT l.codigo || '-2', 'DISPONIBLE', l.id
FROM public.libros l
WHERE l.codigo BETWEEN 'B-013' AND 'B-020'
  AND NOT EXISTS (SELECT 1 FROM public.ejemplares e WHERE e.codigo = l.codigo || '-2');
