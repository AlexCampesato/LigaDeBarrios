-- ============================================================================
-- CuestionarioApp - Etapa 12: Antirrepeticion de preguntas por usuario
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable con F5)
-- Prerrequisito: scripts 01 a 07 ejecutados sobre CuestionarioDB
-- ============================================================================

USE [CuestionarioDB];
GO

-- ----------------------------------------------------------------------------
-- 1. Tabla dbo.usuario_pregunta_vista
-- ----------------------------------------------------------------------------
IF OBJECT_ID(N'dbo.usuario_pregunta_vista', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.usuario_pregunta_vista (
        usuario_id         INT          NOT NULL,
        pregunta_id        INT          NOT NULL,
        veces_vista        INT          NOT NULL CONSTRAINT DF_upv_veces_vista DEFAULT (1),
        fallada_ultima_vez BIT          NOT NULL CONSTRAINT DF_upv_fallada     DEFAULT (0),
        ultima_vez         DATETIME2(3) NOT NULL CONSTRAINT DF_upv_ultima_vez  DEFAULT (SYSUTCDATETIME()),

        CONSTRAINT PK_usuario_pregunta_vista PRIMARY KEY CLUSTERED (usuario_id, pregunta_id),
        CONSTRAINT FK_upv_usuarios
            FOREIGN KEY (usuario_id) REFERENCES dbo.usuarios (id) ON DELETE CASCADE,
        CONSTRAINT FK_upv_preguntas
            FOREIGN KEY (pregunta_id) REFERENCES dbo.preguntas (id) ON DELETE CASCADE,
        CONSTRAINT CK_upv_veces_vista CHECK (veces_vista >= 1)
    );
END
GO

-- ----------------------------------------------------------------------------
-- 2. Indice por (usuario_id, ultima_vez) para prioridad por mas antigua
-- ----------------------------------------------------------------------------
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_usuario_pregunta_vista_usuario_ultima'
      AND object_id = OBJECT_ID(N'dbo.usuario_pregunta_vista')
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_usuario_pregunta_vista_usuario_ultima
        ON dbo.usuario_pregunta_vista (usuario_id, ultima_vez)
        INCLUDE (pregunta_id, veces_vista, fallada_ultima_vez);
END
GO

SELECT COUNT(*) AS registros_usuario_pregunta_vista
FROM dbo.usuario_pregunta_vista;
GO
