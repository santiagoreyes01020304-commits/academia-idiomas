-- Verificaciones del Capitulo V (PS-06 y PI-02)
USE AcademiaIdiomasDB;

-- PS-06: las contrasenas se guardan como hash BCrypt, nunca en texto plano
SELECT COUNT(*) AS TotalUsuarios,
       SUM(CASE WHEN Clave LIKE '$2_$%' AND LEN(Clave) = 60 THEN 1 ELSE 0 END) AS ConHashBCrypt,
       SUM(CASE WHEN Clave NOT LIKE '$2_$%' OR LEN(Clave) <> 60 THEN 1 ELSE 0 END) AS SinHash
FROM Usuarios;

SELECT TOP 5 Correo, LEFT(Clave, 7) + '...' AS InicioDelHash, LEN(Clave) AS Longitud
FROM Usuarios ORDER BY IdUsuario DESC;

-- PI-02: el estudiante creado desde la API (PF-06) existe con sus claves foraneas
SELECT TOP 1 e.IdEstudiante, e.IdUsuario, u.Correo, u.IdAcademia, a.NombreAcademia, r.nombre AS Rol
FROM Estudiantes e
JOIN Usuarios u ON u.IdUsuario = e.IdUsuario
JOIN Academias a ON a.IdAcademia = u.IdAcademia
JOIN Roles r ON r.IdRol = u.IdRol
WHERE u.Correo LIKE 'usuario%@prueba.test'
ORDER BY e.IdEstudiante DESC;
