-- ============================================================================
-- CuestionarioApp - Etapa 7 (Bloque 4): Indice opcional para Copa Semanal
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable con F5)
-- Prerrequisito: 01_schema_y_seed.sql, 02_etapa3_usuarios.sql, 03_etapa6_barrios.sql
-- ============================================================================

USE [CuestionarioDB];
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_partidas_jugada_en_usuario'
      AND object_id = OBJECT_ID(N'dbo.partidas')
)
BEGIN
    CREATE NONCLUSTERED INDEX IX_partidas_jugada_en_usuario
        ON dbo.partidas (jugada_en, usuario_id)
        INCLUDE (puntaje_total, aciertos, nombre_jugador);
END
GO

SELECT name, type_desc
FROM sys.indexes
WHERE object_id = OBJECT_ID(N'dbo.partidas')
ORDER BY name;
GO
