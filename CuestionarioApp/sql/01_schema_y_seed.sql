-- ============================================================================
-- CuestionarioApp - Script de creacion de base, tablas y seed inicial
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable varias veces)
-- ============================================================================

IF DB_ID(N'CuestionarioDB') IS NULL
BEGIN
    CREATE DATABASE [CuestionarioDB];
END
GO

USE [CuestionarioDB];
GO

-- ----------------------------------------------------------------------------
-- 1. Tabla dbo.preguntas
-- ----------------------------------------------------------------------------
IF OBJECT_ID(N'dbo.preguntas', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.preguntas (
        id                 INT IDENTITY(1,1) NOT NULL,
        enunciado          NVARCHAR(200)     NOT NULL,
        respuesta_correcta NVARCHAR(100)     NOT NULL,
        inc1               NVARCHAR(100)     NOT NULL,
        inc2               NVARCHAR(100)     NOT NULL,
        inc3               NVARCHAR(100)     NOT NULL,
        categoria          NVARCHAR(30)      NOT NULL,
        dificultad         BIT               NOT NULL CONSTRAINT DF_preguntas_dificultad DEFAULT (0),
        creada_por         NVARCHAR(40)      NOT NULL,
        aciertos           INT               NOT NULL CONSTRAINT DF_preguntas_aciertos   DEFAULT (0),
        fallos             INT               NOT NULL CONSTRAINT DF_preguntas_fallos     DEFAULT (0),
        creada_en          DATETIME2(3)      NOT NULL CONSTRAINT DF_preguntas_creada_en  DEFAULT (SYSUTCDATETIME()),

        CONSTRAINT PK_preguntas PRIMARY KEY CLUSTERED (id),
        CONSTRAINT CK_preguntas_categoria CHECK (categoria IN (N'historia', N'ciencia', N'deporte', N'geografia', N'arte')),
        CONSTRAINT CK_preguntas_aciertos  CHECK (aciertos >= 0),
        CONSTRAINT CK_preguntas_fallos    CHECK (fallos >= 0)
    );
END
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_preguntas_categoria' AND object_id = OBJECT_ID(N'dbo.preguntas')
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_preguntas_categoria ON dbo.preguntas (categoria);
END
GO

-- ----------------------------------------------------------------------------
-- 2. Tabla dbo.partidas
-- ----------------------------------------------------------------------------
IF OBJECT_ID(N'dbo.partidas', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.partidas (
        id               INT IDENTITY(1,1) NOT NULL,
        nombre_jugador   NVARCHAR(40)      NOT NULL,
        modo             NVARCHAR(20)      NOT NULL,
        cant_respondidas INT               NOT NULL,
        aciertos         INT               NOT NULL,
        puntaje_total    INT               NOT NULL,
        jugada_en        DATETIME2(3)      NOT NULL CONSTRAINT DF_partidas_jugada_en DEFAULT (SYSUTCDATETIME()),

        CONSTRAINT PK_partidas PRIMARY KEY CLUSTERED (id),
        CONSTRAINT CK_partidas_modo             CHECK (modo IN (N'clasico', N'examen')),
        CONSTRAINT CK_partidas_cant_respondidas CHECK (cant_respondidas >= 0),
        CONSTRAINT CK_partidas_aciertos         CHECK (aciertos >= 0 AND aciertos <= cant_respondidas),
        CONSTRAINT CK_partidas_puntaje          CHECK (puntaje_total >= 0)
    );
END
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_partidas_jugador' AND object_id = OBJECT_ID(N'dbo.partidas')
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_partidas_jugador ON dbo.partidas (nombre_jugador);
END
GO

-- ----------------------------------------------------------------------------
-- 3. Tabla dbo.partida_insignias
-- ----------------------------------------------------------------------------
IF OBJECT_ID(N'dbo.partida_insignias', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.partida_insignias (
        id         INT IDENTITY(1,1) NOT NULL,
        partida_id INT               NOT NULL,
        categoria  NVARCHAR(30)      NOT NULL,

        CONSTRAINT PK_partida_insignias PRIMARY KEY CLUSTERED (id),
        CONSTRAINT FK_partida_insignias_partidas
            FOREIGN KEY (partida_id) REFERENCES dbo.partidas (id) ON DELETE CASCADE,
        CONSTRAINT CK_partida_insignias_categoria
            CHECK (categoria IN (N'historia', N'ciencia', N'deporte', N'geografia', N'arte')),
        CONSTRAINT UQ_partida_insignia UNIQUE (partida_id, categoria)
    );
END
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_partida_insignias_partida' AND object_id = OBJECT_ID(N'dbo.partida_insignias')
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_partida_insignias_partida ON dbo.partida_insignias (partida_id);
END
GO

-- ----------------------------------------------------------------------------
-- 4. Seed inicial idempotente (10 preguntas: 2 por categoria)
-- ----------------------------------------------------------------------------
DECLARE @SeedPreguntas TABLE (
    enunciado          NVARCHAR(200) NOT NULL,
    respuesta_correcta NVARCHAR(100) NOT NULL,
    inc1               NVARCHAR(100) NOT NULL,
    inc2               NVARCHAR(100) NOT NULL,
    inc3               NVARCHAR(100) NOT NULL,
    categoria          NVARCHAR(30)  NOT NULL,
    dificultad         BIT           NOT NULL,
    creada_por         NVARCHAR(40)  NOT NULL
);

INSERT INTO @SeedPreguntas
    (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por)
VALUES
    -- Historia
    (N'¿Qué hecho ocurrió el 25/05/1810 en Buenos Aires?', N'Revolución de Mayo', N'Declaración de la Independencia', N'Batalla de Caseros', N'Sanción de la Constitución', N'historia', 0, N'Sistema'),
    (N'¿En qué año llegó el ser humano a la Luna por primera vez?', N'1969', N'1965', N'1972', N'1959', N'historia', 0, N'Sistema'),

    -- Ciencia (incluye caracteres especiales !, /, = para probar NDJSON + NVARCHAR)
    (N'¿Cuál es la fórmula química del agua?', N'H2O', N'CO2', N'O2', N'NaCl', N'ciencia', 0, N'Sistema'),
    (N'¡Desafío rápido! Si 1/2 + 1/2 = x, ¿cuánto vale x?', N'1', N'2', N'1/4', N'0', N'ciencia', 0, N'Sistema'),

    -- Deporte
    (N'¿Cuántos jugadores titulares tiene un equipo de fútbol en cancha?', N'11', N'9', N'10', N'12', N'deporte', 0, N'Sistema'),
    (N'¿Cada cuántos años se disputa la Copa Mundial de Fútbol de la FIFA?', N'4 años', N'2 años', N'3 años', N'5 años', N'deporte', 0, N'Sistema'),

    -- Geografia
    (N'¿Cuál es la capital de Argentina?', N'Buenos Aires', N'Córdoba', N'Rosario', N'Mendoza', N'geografia', 0, N'Sistema'),
    (N'¿Cuál es el río más largo de América del Sur?', N'Amazonas', N'Paraná', N'Orinoco', N'Uruguay', N'geografia', 0, N'Sistema'),

    -- Arte
    (N'¿Quién pintó la Mona Lisa?', N'Leonardo da Vinci', N'Pablo Picasso', N'Vincent van Gogh', N'Salvador Dalí', N'arte', 0, N'Sistema'),
    (N'¿Qué compositor escribió la Novena Sinfonía?', N'Ludwig van Beethoven', N'Wolfgang Amadeus Mozart', N'Johann Sebastian Bach', N'Frédéric Chopin', N'arte', 1, N'Sistema');

INSERT INTO dbo.preguntas
    (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por)
SELECT s.enunciado, s.respuesta_correcta, s.inc1, s.inc2, s.inc3, s.categoria, s.dificultad, s.creada_por
FROM @SeedPreguntas s
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.preguntas p WHERE p.enunciado = s.enunciado
);
GO

SELECT COUNT(*) AS total_preguntas_cargadas FROM dbo.preguntas;
GO
