-- Migración V8: datos iniciales de producción.
-- Crea el catálogo completo (20 libros con 40 ejemplares) y los 3 usuarios de demostración,
-- resolviendo el conflicto con DataSeeder: en prod el seeder está desactivado
-- (app.seed.enabled=false) y su guard saltaría porque V6 ya inserta libros antes de él.
-- Idempotente: puede aplicarse sobre una base vacía o ya poblada sin efectos secundarios.
-- IMPORTANTE: una vez committeado y aplicado por Flyway, no editar este archivo (cambia el checksum).

-- 1. Categorías del catálogo (V6 ya creó 4; se completan las 8 restantes)
INSERT INTO public.categorias (nombre) VALUES
    ('Programación'),
    ('Bases de Datos'),
    ('Redes'),
    ('Ingeniería de Software'),
    ('Arquitectura de Software'),
    ('Matemáticas'),
    ('Seguridad'),
    ('Gestión de Proyectos'),
    ('Inteligencia Artificial'),
    ('Investigación'),
    ('Negocios y Finanzas'),
    ('Ciencias Básicas')
ON CONFLICT (nombre) DO NOTHING;

-- 2. Libros B-001 a B-012 (V6 ya creó B-013 a B-020)
INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-001', 'Introducción a la Ingeniería de Software', 'Ian Sommerville',
       '9780135183957', 2021, c.id
FROM public.categorias c WHERE c.nombre = 'Ingeniería de Software'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-002', 'Estructuras de Datos y Algoritmos en Java', 'Michael T. Goodrich',
       '9780134855684', 2020, c.id
FROM public.categorias c WHERE c.nombre = 'Programación'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-003', 'Sistemas de Bases de Datos: Diseño e Implementación', 'Carlos Coronel',
       '9780357030343', 2019, c.id
FROM public.categorias c WHERE c.nombre = 'Bases de Datos'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-004', 'Redes de Computadoras: Un Enfoque Descendente', 'James F. Kurose',
       '9780136681557', 2021, c.id
FROM public.categorias c WHERE c.nombre = 'Redes'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-005', 'Fundamentos de Ingeniería de Requisitos', 'Klaus Pohl',
       '9783642125775', 2018, c.id
FROM public.categorias c WHERE c.nombre = 'Ingeniería de Software'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-006', 'Patrones de Diseño: Elementos de Software Reutilizables', 'Erich Gamma',
       '9780201633610', 1995, c.id
FROM public.categorias c WHERE c.nombre = 'Arquitectura de Software'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-007', 'Cálculo: Trascendentes Tempranas', 'James Stewart',
       '9781305266632', 2016, c.id
FROM public.categorias c WHERE c.nombre = 'Matemáticas'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-008', 'Probabilidad y Estadística para Ingeniería', 'Ronald E. Walpole',
       '9780134115856', 2016, c.id
FROM public.categorias c WHERE c.nombre = 'Matemáticas'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-009', 'Seguridad Informática: Principios y Práctica', 'William Stallings',
       '9780134796390', 2019, c.id
FROM public.categorias c WHERE c.nombre = 'Seguridad'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-010', 'Arquitectura de Software para la Nube', 'Michael J. Kavis',
       '9781492056421', 2019, c.id
FROM public.categorias c WHERE c.nombre = 'Arquitectura de Software'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-011', 'Ingeniería de Requerimientos', 'Roberto Canales Mora',
       '9781456231442', 2018, c.id
FROM public.categorias c WHERE c.nombre = 'Ingeniería de Software'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-012', 'Scrum: El Arte de Hacer el Doble de Trabajo en la Mitad de Tiempo', 'Jeff Sutherland',
       '9788492921231', 2020, c.id
FROM public.categorias c WHERE c.nombre = 'Gestión de Proyectos'
ON CONFLICT (codigo) DO NOTHING;

-- 2b. Libros que V6 dejó pendientes: sus categorías ('Programación' y 'Arquitectura de Software')
--     solo existen desde este paso, así que el INSERT SELECT de V6 no encontraba la categoría
INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-019', 'Clean Code: Código Limpio', 'Robert C. Martin',
       '9780132350884', 2008, c.id
FROM public.categorias c WHERE c.nombre = 'Programación'
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.libros (codigo, titulo, autor, isbn, anio, categoria_id)
SELECT 'B-020', 'Diseño de Sistemas de Software Concurrente y en la Nube', 'Mark Richards',
       '9781492043454', 2020, c.id
FROM public.categorias c WHERE c.nombre = 'Arquitectura de Software'
ON CONFLICT (codigo) DO NOTHING;

-- 3. Ejemplares de los 20 libros (2 por libro; los que ya creó V6 se omiten por el ON CONFLICT)
INSERT INTO public.ejemplares (codigo, estado, libro_id)
SELECT l.codigo || s.sufijo, 'DISPONIBLE', l.id
FROM public.libros l
CROSS JOIN (VALUES ('-1'), ('-2')) AS s(sufijo)
WHERE l.codigo BETWEEN 'B-001' AND 'B-020'
ON CONFLICT (codigo) DO NOTHING;

-- 4. Usuarios de demostración con contraseña cifrada con BCrypt cost 12
--    alumno12345 / alumno123 (ALUMNO), docente12345 / docente123 (DOCENTE),
--    administrador12345 / admin123 (ADMIN)
INSERT INTO public.usuarios (codigo, nombre, correo, contrasena, tipo) VALUES
    ('U-001', 'María Pérez', 'alumno12345',
     '$2a$12$vrtUOjYG.6IU4AgM20aXt.J4N.0lO2TPYw6ZWe673usZxUOhxNkIW', 'ALUMNO'),
    ('U-002', 'Dr. Luis Mendoza', 'docente12345',
     '$2a$12$/34vbJi6KSqnanujBAFPlevIm4rVHMJ.P9WPgHx63/HnQj4fdM8Gy', 'DOCENTE'),
    ('U-003', 'Rosa Huamán', 'administrador12345',
     '$2a$12$.wYfDnVH46jqJ8hEOWT6quEzoTHEerx9zvyhGdRHv7A0FKd90lGN.', 'ADMIN')
ON CONFLICT (codigo) DO NOTHING;
