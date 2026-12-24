-- ============================================================================
-- CuestionarioApp - Etapa 8 (Bloque 5): Perfil editable (nombre_visible y avatar)
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable con F5)
-- Prerrequisito: 01_schema_y_seed.sql, 02_etapa3_usuarios.sql, 03_etapa6_barrios.sql
-- ============================================================================

USE [CuestionarioDB];
GO

-- 1. Columna nullable nombre_visible en dbo.usuarios
IF COL_LENGTH(N'dbo.usuarios', N'nombre_visible') IS NULL
BEGIN
    ALTER TABLE dbo.usuarios
        ADD nombre_visible NVARCHAR(40) NULL;
END
GO

-- 2. Columna avatar con valor por defecto 'clasico' en dbo.usuarios
IF COL_LENGTH(N'dbo.usuarios', N'avatar') IS NULL
BEGIN
    ALTER TABLE dbo.usuarios
        ADD avatar NVARCHAR(30) NOT NULL
            CONSTRAINT DF_usuarios_avatar DEFAULT (N'clasico');
END
GO

-- 3. Restriccion de catalogo de avatares permitidos
IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE name = N'CK_usuarios_avatar'
      AND parent_object_id = OBJECT_ID(N'dbo.usuarios')
)
BEGIN
    ALTER TABLE dbo.usuarios
        ADD CONSTRAINT CK_usuarios_avatar
            CHECK (avatar IN (N'clasico', N'mate', N'pelota', N'musica', N'lectura', N'estrella'));
END
GO

SELECT TOP 10 id, username, nombre_visible, avatar, barrio_id
FROM dbo.usuarios
ORDER BY id ASC;
GO
