-- ============================================================================
-- CuestionarioApp - Etapa 6 (Bloque 3): Catalogo de Barrios y barrio_id en Usuarios
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable con F5)
-- Prerrequisito: haber ejecutado 01_schema_y_seed.sql y 02_etapa3_usuarios.sql
-- ============================================================================

USE [CuestionarioDB];
GO

-- ----------------------------------------------------------------------------
-- 1. Tabla dbo.barrios
-- ----------------------------------------------------------------------------
IF OBJECT_ID(N'dbo.barrios', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.barrios (
        id           INT IDENTITY(1,1) NOT NULL,
        nombre       NVARCHAR(60)      NOT NULL,
        zona         NVARCHAR(40)      NOT NULL,
        escudo_clave NVARCHAR(40)      NOT NULL,

        CONSTRAINT PK_barrios              PRIMARY KEY CLUSTERED (id),
        CONSTRAINT UQ_barrios_nombre       UNIQUE (nombre),
        CONSTRAINT UQ_barrios_escudo_clave UNIQUE (escudo_clave)
    );
END
GO

-- ----------------------------------------------------------------------------
-- 2. Columna nullable barrio_id + FK en dbo.usuarios (barrio fijo tras elegir)
-- ----------------------------------------------------------------------------
IF COL_LENGTH(N'dbo.usuarios', N'barrio_id') IS NULL
BEGIN
    ALTER TABLE dbo.usuarios
        ADD barrio_id INT NULL;
END
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.foreign_keys
    WHERE name = N'FK_usuarios_barrios'
      AND parent_object_id = OBJECT_ID(N'dbo.usuarios')
)
BEGIN
    ALTER TABLE dbo.usuarios
        ADD CONSTRAINT FK_usuarios_barrios
            FOREIGN KEY (barrio_id) REFERENCES dbo.barrios (id) ON DELETE SET NULL;
END
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_usuarios_barrio_id'
      AND object_id = OBJECT_ID(N'dbo.usuarios')
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_usuarios_barrio_id ON dbo.usuarios (barrio_id);
END
GO

-- ----------------------------------------------------------------------------
-- 3. Seed inicial idempotente de los 8 barrios aprobados
-- ----------------------------------------------------------------------------
IF NOT EXISTS (SELECT 1 FROM dbo.barrios WHERE escudo_clave = N'almagro')
    INSERT INTO dbo.barrios (nombre, zona, escudo_clave) VALUES (N'Almagro', N'Comuna 5', N'almagro');

IF NOT EXISTS (SELECT 1 FROM dbo.barrios WHERE escudo_clave = N'belgrano')
    INSERT INTO dbo.barrios (nombre, zona, escudo_clave) VALUES (N'Belgrano', N'Comuna 13', N'belgrano');

IF NOT EXISTS (SELECT 1 FROM dbo.barrios WHERE escudo_clave = N'caballito')
    INSERT INTO dbo.barrios (nombre, zona, escudo_clave) VALUES (N'Caballito', N'Comuna 6', N'caballito');

IF NOT EXISTS (SELECT 1 FROM dbo.barrios WHERE escudo_clave = N'flores')
    INSERT INTO dbo.barrios (nombre, zona, escudo_clave) VALUES (N'Flores', N'Comuna 7', N'flores');

IF NOT EXISTS (SELECT 1 FROM dbo.barrios WHERE escudo_clave = N'la-matanza')
    INSERT INTO dbo.barrios (nombre, zona, escudo_clave) VALUES (N'La Matanza', N'Zona Oeste', N'la-matanza');

IF NOT EXISTS (SELECT 1 FROM dbo.barrios WHERE escudo_clave = N'moron')
    INSERT INTO dbo.barrios (nombre, zona, escudo_clave) VALUES (N'Morón', N'Zona Oeste', N'moron');

IF NOT EXISTS (SELECT 1 FROM dbo.barrios WHERE escudo_clave = N'palermo')
    INSERT INTO dbo.barrios (nombre, zona, escudo_clave) VALUES (N'Palermo', N'Comuna 14', N'palermo');

IF NOT EXISTS (SELECT 1 FROM dbo.barrios WHERE escudo_clave = N'recoleta')
    INSERT INTO dbo.barrios (nombre, zona, escudo_clave) VALUES (N'Recoleta', N'Comuna 2', N'recoleta');
GO

SELECT id, nombre, zona, escudo_clave
FROM dbo.barrios
ORDER BY nombre ASC;
GO
