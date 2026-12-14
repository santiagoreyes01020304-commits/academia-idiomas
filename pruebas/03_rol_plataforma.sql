/* =====================================================================
   Asignar el rol PLATAFORMA (propietario de AcademiaIdiomas)
   ---------------------------------------------------------------------
   Solo los usuarios con este rol pueden ver todas las academias,
   registrarlas, activarlas o desactivarlas. El ADMIN de cada academia
   solo administra la suya.

   1. Inicie el backend una vez: crea el rol PLATAFORMA si no existe.
   2. Escriba en @Correo la cuenta del propietario de la plataforma.
   3. Ejecute el script. Cierre sesión y vuelva a entrar con esa cuenta.

   El usuario conserva su rol ADMIN en su academia y recibe además
   PLATAFORMA. El rol no se puede asignar desde la aplicación.
   ===================================================================== */
USE AcademiaIdiomasDB;
GO

DECLARE @Correo NVARCHAR(150) = N'escriba_aqui_el_correo_del_propietario';

DECLARE @IdUsuario INT, @IdAcademia INT, @IdAdmin INT, @IdPlataforma INT;

SELECT @IdUsuario = IdUsuario, @IdAcademia = IdAcademia FROM Usuarios WHERE Correo = @Correo;
SELECT @IdAdmin = IdRol FROM Roles WHERE UPPER(nombre) = 'ADMIN';
SELECT @IdPlataforma = IdRol FROM Roles WHERE UPPER(nombre) = 'PLATAFORMA';

IF @IdUsuario IS NULL     BEGIN RAISERROR('No existe un usuario con ese correo.', 16, 1); RETURN; END
IF @IdPlataforma IS NULL  BEGIN RAISERROR('El rol PLATAFORMA no existe: inicie el backend primero.', 16, 1); RETURN; END

-- Conserva el rol ADMIN en su academia (las asignaciones reemplazan al rol antiguo).
IF NOT EXISTS (SELECT 1 FROM UsuarioRoles WHERE IdUsuario = @IdUsuario AND IdRol = @IdAdmin AND IdAcademia = @IdAcademia)
    INSERT INTO UsuarioRoles (IdUsuario, IdRol, IdAcademia, FechaAsignacion) VALUES (@IdUsuario, @IdAdmin, @IdAcademia, SYSDATETIME());

IF NOT EXISTS (SELECT 1 FROM UsuarioRoles WHERE IdUsuario = @IdUsuario AND IdRol = @IdPlataforma)
    INSERT INTO UsuarioRoles (IdUsuario, IdRol, IdAcademia, FechaAsignacion) VALUES (@IdUsuario, @IdPlataforma, @IdAcademia, SYSDATETIME());

SELECT u.Correo, r.nombre AS Rol, ur.IdAcademia
FROM UsuarioRoles ur JOIN Usuarios u ON u.IdUsuario = ur.IdUsuario JOIN Roles r ON r.IdRol = ur.IdRol
WHERE ur.IdUsuario = @IdUsuario;
GO
