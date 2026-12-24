-- ============================================================================
-- CuestionarioApp - Etapa 10: Dificultad 1-3, Categoria Matematica y Progreso
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable con F5)
-- Prerrequisito: scripts 01 a 05 ejecutados sobre CuestionarioDB
-- ============================================================================

USE [CuestionarioDB];
GO

-- ----------------------------------------------------------------------------
-- 1. Actualizar dbo.preguntas.dificultad de BIT a INT (1=facil, 2=media, 3=dificil)
-- ----------------------------------------------------------------------------
IF COL_LENGTH(N'dbo.preguntas', N'dificultad') IS NULL
BEGIN
    ALTER TABLE dbo.preguntas
        ADD dificultad INT NOT NULL
            CONSTRAINT DF_preguntas_dificultad DEFAULT (1);
END
GO

DECLARE @TipoDificultad SYSNAME;
SELECT @TipoDificultad = t.name
FROM sys.columns c
INNER JOIN sys.types t ON c.user_type_id = t.user_type_id
WHERE c.object_id = OBJECT_ID(N'dbo.preguntas')
  AND c.name = N'dificultad';

IF @TipoDificultad = N'bit'
BEGIN
    DECLARE @NombreDefault SYSNAME;
    SELECT @NombreDefault = dc.name
    FROM sys.default_constraints dc
    INNER JOIN sys.columns c
        ON dc.parent_object_id = c.object_id
       AND dc.parent_column_id = c.column_id
    WHERE dc.parent_object_id = OBJECT_ID(N'dbo.preguntas')
      AND c.name = N'dificultad';

    IF @NombreDefault IS NOT NULL
    BEGIN
        DECLARE @DropSql NVARCHAR(300) = N'ALTER TABLE dbo.preguntas DROP CONSTRAINT ' + QUOTENAME(@NombreDefault) + N';';
        EXEC sp_executesql @DropSql;
    END

    ALTER TABLE dbo.preguntas
        ALTER COLUMN dificultad INT NOT NULL;

    -- Convertir valores previos de BIT (0 -> 1 facil, 1 -> 3 dificil)
    UPDATE dbo.preguntas
    SET dificultad = CASE WHEN dificultad = 1 THEN 3 ELSE 1 END;
END
GO

-- Normalizar cualquier valor fuera de rango antes de aplicar CHECK
UPDATE dbo.preguntas
SET dificultad = 1
WHERE dificultad < 1 OR dificultad > 3;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.default_constraints dc
    INNER JOIN sys.columns c
        ON dc.parent_object_id = c.object_id
       AND dc.parent_column_id = c.column_id
    WHERE dc.parent_object_id = OBJECT_ID(N'dbo.preguntas')
      AND c.name = N'dificultad'
)
BEGIN
    ALTER TABLE dbo.preguntas
        ADD CONSTRAINT DF_preguntas_dificultad DEFAULT (1) FOR dificultad;
END
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE name = N'CK_preguntas_dificultad'
      AND parent_object_id = OBJECT_ID(N'dbo.preguntas')
)
BEGIN
    ALTER TABLE dbo.preguntas
        ADD CONSTRAINT CK_preguntas_dificultad CHECK (dificultad IN (1, 2, 3));
END
GO

-- ----------------------------------------------------------------------------
-- 2. Ampliar CHECK de categorias en dbo.preguntas y dbo.partida_insignias (+ matematica)
-- ----------------------------------------------------------------------------
IF EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE name = N'CK_preguntas_categoria'
      AND parent_object_id = OBJECT_ID(N'dbo.preguntas')
)
BEGIN
    ALTER TABLE dbo.preguntas DROP CONSTRAINT CK_preguntas_categoria;
END
GO

ALTER TABLE dbo.preguntas
    ADD CONSTRAINT CK_preguntas_categoria
        CHECK (categoria IN (N'historia', N'ciencia', N'deporte', N'geografia', N'arte', N'matematica'));
GO

IF EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE name = N'CK_partida_insignias_categoria'
      AND parent_object_id = OBJECT_ID(N'dbo.partida_insignias')
)
BEGIN
    ALTER TABLE dbo.partida_insignias DROP CONSTRAINT CK_partida_insignias_categoria;
END
GO

ALTER TABLE dbo.partida_insignias
    ADD CONSTRAINT CK_partida_insignias_categoria
        CHECK (categoria IN (N'historia', N'ciencia', N'deporte', N'geografia', N'arte', N'matematica'));
GO

-- ----------------------------------------------------------------------------
-- 3. Ampliar CHECK de modo en dbo.partidas (+ categoria)
-- ----------------------------------------------------------------------------
IF EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE name = N'CK_partidas_modo'
      AND parent_object_id = OBJECT_ID(N'dbo.partidas')
)
BEGIN
    ALTER TABLE dbo.partidas DROP CONSTRAINT CK_partidas_modo;
END
GO

ALTER TABLE dbo.partidas
    ADD CONSTRAINT CK_partidas_modo
        CHECK (modo IN (N'clasico', N'examen', N'categoria'));
GO

-- Indice compuesto para consultas rapidas por categoria y dificultad
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_preguntas_categoria_dificultad'
      AND object_id = OBJECT_ID(N'dbo.preguntas')
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_preguntas_categoria_dificultad
        ON dbo.preguntas (categoria, dificultad);
END
GO

-- ----------------------------------------------------------------------------
-- 4. Nueva tabla dbo.usuario_categoria_progreso
-- ----------------------------------------------------------------------------
IF OBJECT_ID(N'dbo.usuario_categoria_progreso', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.usuario_categoria_progreso (
        usuario_id       INT          NOT NULL,
        categoria        NVARCHAR(50) NOT NULL,
        aciertos_totales INT          NOT NULL CONSTRAINT DF_ucp_aciertos DEFAULT (0),
        nivel_actual     INT          NOT NULL CONSTRAINT DF_ucp_nivel    DEFAULT (0),

        CONSTRAINT PK_usuario_categoria_progreso PRIMARY KEY CLUSTERED (usuario_id, categoria),
        CONSTRAINT FK_ucp_usuarios
            FOREIGN KEY (usuario_id) REFERENCES dbo.usuarios (id) ON DELETE CASCADE,
        CONSTRAINT CK_ucp_categoria
            CHECK (categoria IN (N'historia', N'ciencia', N'deporte', N'geografia', N'arte', N'matematica')),
        CONSTRAINT CK_ucp_aciertos CHECK (aciertos_totales >= 0),
        CONSTRAINT CK_ucp_nivel    CHECK (nivel_actual BETWEEN 0 AND 3)
    );
END
GO

SELECT
    c.name AS columna,
    t.name AS tipo_dato
FROM sys.columns c
INNER JOIN sys.types t ON c.user_type_id = t.user_type_id
WHERE c.object_id = OBJECT_ID(N'dbo.preguntas')
  AND c.name = N'dificultad';
GO
