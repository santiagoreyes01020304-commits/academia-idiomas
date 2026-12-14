-- =====================================================
-- Datos de prueba: Academias A y B (pruebas del Capitulo V)
-- Ejecutar una sola vez en AcademiaIdiomasDB desde SSMS (F5).
-- Las claves de los usuarios de prueba estan en el entorno de Postman.
-- =====================================================
USE AcademiaIdiomasDB;
SET NOCOUNT ON;

DECLARE @idRolAdmin INT = (SELECT TOP 1 IdRol FROM Roles WHERE nombre = 'ADMIN');
DECLARE @idRolEst INT = (SELECT TOP 1 IdRol FROM Roles WHERE nombre = 'ESTUDIANTE');
DECLARE @idIdioma INT = (SELECT TOP 1 IdIdioma FROM Idiomas ORDER BY IdIdioma);


-- Academia A (pruebas) con su administrador
IF NOT EXISTS (SELECT 1 FROM Academias WHERE Correo = 'academia.a@prueba.test')
    INSERT INTO Academias (NombreAcademia, Correo, Telefono, Estado, FechaRegistro)
    VALUES ('Academia A (pruebas)', 'academia.a@prueba.test', '809-000-0001', 1, SYSDATETIME());

DECLARE @idA INT = (SELECT IdAcademia FROM Academias WHERE Correo = 'academia.a@prueba.test');

IF NOT EXISTS (SELECT 1 FROM Usuarios WHERE Correo = 'admin.a@prueba.test')
    INSERT INTO Usuarios (Nombre, Apellido, Correo, Clave, Estado, FechaRegistro, IdRol, IdAcademia)
    VALUES ('Admin', 'Academia A', 'admin.a@prueba.test', '$2a$10$vfEP4GBk.5xljrQ7shRUc.TGL4sIiaE6cLiG6c92vXOnx52lW/sKK', 1, SYSDATETIME(), @idRolAdmin, @idA);

-- Academia B (pruebas)
IF NOT EXISTS (SELECT 1 FROM Academias WHERE Correo = 'academia.b@prueba.test')
    INSERT INTO Academias (NombreAcademia, Correo, Telefono, Estado, FechaRegistro)
    VALUES ('Academia B (pruebas)', 'academia.b@prueba.test', '809-000-0002', 1, SYSDATETIME());

DECLARE @idB INT = (SELECT IdAcademia FROM Academias WHERE Correo = 'academia.b@prueba.test');

IF NOT EXISTS (SELECT 1 FROM Usuarios WHERE Correo = 'admin.b@prueba.test')
    INSERT INTO Usuarios (Nombre, Apellido, Correo, Clave, Estado, FechaRegistro, IdRol, IdAcademia)
    VALUES ('Admin', 'Academia B', 'admin.b@prueba.test', '$2a$10$U2TZrOV0nXE5M/0000Nb6.5EEWvHap40NvY.WyHZ3ZC8Vv7Re4w2C', 1, SYSDATETIME(), @idRolAdmin, @idB);

IF NOT EXISTS (SELECT 1 FROM Usuarios WHERE Correo = 'estudiante.b@prueba.test')
    INSERT INTO Usuarios (Nombre, Apellido, Correo, Clave, Estado, FechaRegistro, IdRol, IdAcademia)
    VALUES ('Estudiante', 'Academia B', 'estudiante.b@prueba.test', '$2a$10$.V2FBCCKZnYFtrVWYlqz1eDD2zOGkDf6RgSTdgsAIIRhKSzQ8bmEu', 1, SYSDATETIME(), @idRolEst, @idB);

DECLARE @idUsuEstB INT = (SELECT IdUsuario FROM Usuarios WHERE Correo = 'estudiante.b@prueba.test');

IF NOT EXISTS (SELECT 1 FROM Estudiantes WHERE IdUsuario = @idUsuEstB)
    INSERT INTO Estudiantes (IdUsuario, FechaNacimiento, Telefono, Direccion)
    VALUES (@idUsuEstB, '2001-05-10', '809-000-0003', 'Santiago');

IF NOT EXISTS (SELECT 1 FROM Candidatos WHERE Correo = 'candidato.b@prueba.test')
    INSERT INTO Candidatos (Nombre, Apellido, Correo, Telefono, IdAcademia, IdIdioma, NivelAcademico, ExperienciaDocente, FechaRegistro, Estado)
    VALUES ('Candidato', 'Academia B', 'candidato.b@prueba.test', '809-000-0004', @idB, @idIdioma, 'Licenciatura', '2 años', SYSDATETIME(), 1);

SELECT a.IdAcademia, a.NombreAcademia,
       (SELECT COUNT(*) FROM Usuarios u WHERE u.IdAcademia = a.IdAcademia) AS Usuarios,
       (SELECT COUNT(*) FROM Candidatos c WHERE c.IdAcademia = a.IdAcademia) AS Candidatos
FROM Academias a WHERE a.IdAcademia IN (@idA, @idB);
