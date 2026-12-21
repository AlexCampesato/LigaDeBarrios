-- ============================================================================
-- CuestionarioApp - Etapa 3: Usuarios, Roles y vinculo nullable en Partidas
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable con F5)
-- Prerrequisito: haber ejecutado 01_schema_y_seed.sql
-- ============================================================================

USE [CuestionarioDB];
GO

-- ----------------------------------------------------------------------------
-- 1. Tabla dbo.usuarios
-- ----------------------------------------------------------------------------
IF OBJECT_ID(N'dbo.usuarios', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.usuarios (
        id            INT IDENTITY(1,1) NOT NULL,
        username      NVARCHAR(50)      NOT NULL,
        password_hash NVARCHAR(255)     NOT NULL,
        rol           NVARCHAR(20)      NOT NULL,
        creado_en     DATETIME2(3)      NOT NULL CONSTRAINT DF_usuarios_creado_en DEFAULT (SYSUTCDATETIME()),

        CONSTRAINT PK_usuarios          PRIMARY KEY CLUSTERED (id),
        CONSTRAINT UQ_usuarios_username UNIQUE (username),
        CONSTRAINT CK_usuarios_rol      CHECK (rol IN (N'ADMIN', N'JUGADOR'))
    );
END
GO

-- ----------------------------------------------------------------------------
-- 2. Columna nullable usuario_id + FK en dbo.partidas (compatible con datos previos)
-- ----------------------------------------------------------------------------
IF COL_LENGTH(N'dbo.partidas', N'usuario_id') IS NULL
BEGIN
    ALTER TABLE dbo.partidas
        ADD usuario_id INT NULL;
END
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.foreign_keys
    WHERE name = N'FK_partidas_usuarios'
      AND parent_object_id = OBJECT_ID(N'dbo.partidas')
)
BEGIN
    ALTER TABLE dbo.partidas
        ADD CONSTRAINT FK_partidas_usuarios
            FOREIGN KEY (usuario_id) REFERENCES dbo.usuarios (id) ON DELETE SET NULL;
END
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_partidas_usuario_id'
      AND object_id = OBJECT_ID(N'dbo.partidas')
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_partidas_usuario_id ON dbo.partidas (usuario_id);
END
GO

-- ----------------------------------------------------------------------------
-- 3. Usuario ADMIN inicial (OPCIONAL - sin contrasenas hardcodeadas en SQL)
-- ----------------------------------------------------------------------------
-- Opcion recomendada: definir antes de iniciar Mains.Main:
--   $env:CUESTIONARIO_ADMIN_USER     = "admin"
--   $env:CUESTIONARIO_ADMIN_PASSWORD = "TuClaveSegura123"
-- El servidor generara el hash PBKDF2WithHmacSHA256 (salt$hash) e insertara el ADMIN.
--
-- Alternativa desde SSMS 22: registrate como jugador normal desde el cliente C#
-- y luego promove esa cuenta a ADMIN descomentando la siguiente linea:
-- UPDATE dbo.usuarios SET rol = N'ADMIN' WHERE LOWER(username) = LOWER(N'tu_usuario');

SELECT COUNT(*) AS total_usuarios FROM dbo.usuarios;
GO
