-- ============================================================================
-- CuestionarioApp - Etapa 10: Seed idempotente de 90 preguntas
-- 6 categorias x 15 preguntas (5 dificultad 1, 5 dificultad 2, 5 dificultad 3)
-- Compatible con SQL Server / SSMS 22 (idempotente por enunciado)
-- Prerrequisito: haber ejecutado 06_etapa10_categorias_dificultad.sql
-- ============================================================================

USE [CuestionarioDB];
GO

DECLARE @Banco90 TABLE (
    enunciado          NVARCHAR(200) NOT NULL,
    respuesta_correcta NVARCHAR(100) NOT NULL,
    inc1               NVARCHAR(100) NOT NULL,
    inc2               NVARCHAR(100) NOT NULL,
    inc3               NVARCHAR(100) NOT NULL,
    categoria          NVARCHAR(30)  NOT NULL,
    dificultad         INT           NOT NULL,
    creada_por         NVARCHAR(40)  NOT NULL
);

-- ============================================================================
-- 1. HISTORIA (15 preguntas: 5 facil, 5 media, 5 dificil)
-- ============================================================================
INSERT INTO @Banco90 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1
(N'¿En qué ciudad argentina se declaró la Independencia el 9 de julio de 1816?', N'San Miguel de Tucumán', N'Buenos Aires', N'Córdoba', N'Salta', N'historia', 1, N'Sistema'),
(N'¿Quién creó la bandera argentina en 1812?', N'Manuel Belgrano', N'José de San Martín', N'Mariano Moreno', N'Cornelio Saavedra', N'historia', 1, N'Sistema'),
(N'¿Qué imperio construyó el Coliseo de Roma?', N'Imperio Romano', N'Imperio Griego', N'Imperio Otomano', N'Imperio Bizantino', N'historia', 1, N'Sistema'),
(N'¿En qué año cayó el Muro de Berlín?', N'1989', N'1985', N'1991', N'1979', N'historia', 1, N'Sistema'),
(N'¿Qué civilización antigua construyó las pirámides de Guiza?', N'Antiguo Egipto', N'Mesopotamia', N'Imperio Inca', N'Fenicia', N'historia', 1, N'Sistema'),
-- Dificultad 2
(N'¿Qué batalla de 1817 aseguró la independencia de Chile con el Ejército de los Andes?', N'Batalla de Chacabuco', N'Batalla de Cepeda', N'Batalla de Pavón', N'Batalla de Ayacucho', N'historia', 2, N'Sistema'),
(N'¿En qué año comenzó la Primera Guerra Mundial?', N'1914', N'1912', N'1916', N'1918', N'historia', 2, N'Sistema'),
(N'¿Quién fue el primer presidente constitucional de la República Argentina tras la Constitución de 1853?', N'Justo José de Urquiza', N'Bernardino Rivadavia', N'Bartolomé Mitre', N'Domingo Faustino Sarmiento', N'historia', 2, N'Sistema'),
(N'¿Qué documento histórico firmó el rey Juan I de Inglaterra en 1215?', N'Carta Magna', N'Tratado de Westfalia', N'Edicto de Nantes', N'Declaración de Derechos', N'historia', 2, N'Sistema'),
(N'¿En qué ciudad se produjo la revuelta que dio inicio a la Revolución Francesa en 1789?', N'París', N'Lyon', N'Marsella', N'Versalles', N'historia', 2, N'Sistema'),
-- Dificultad 3
(N'¿Qué tratado de 1494 dividió las tierras recién descubiertas entre España y Portugal?', N'Tratado de Tordesillas', N'Tratado de Utrecht', N'Tratado de Alcáçovas', N'Paz de Augsburgo', N'historia', 3, N'Sistema'),
(N'¿En qué año se sancionó la Ley Sáenz Peña de voto secreto y obligatorio en Argentina?', N'1912', N'1904', N'1916', N'1898', N'historia', 3, N'Sistema'),
(N'¿Qué líder militar cartaginés cruzó los Alpes con elefantes en la Segunda Guerra Púnica?', N'Aníbal Barca', N'Amílcar Barca', N'Escipión el Africano', N'Asdrúbal', N'historia', 3, N'Sistema'),
(N'¿Cuál fue la capital del Imperio Bizantino durante más de mil años?', N'Constantinopla', N'Antioquía', N'Alejandría', N'Tesalónica', N'historia', 3, N'Sistema'),
(N'¿Qué asamblea de 1813 abolió la esclavitud de vientres y los títulos de nobleza en las Provincias Unidas?', N'Asamblea del Año XIII', N'Congreso de Tucumán', N'Cabildo Abierto de 1810', N'Congreso de Paraná', N'historia', 3, N'Sistema');

-- ============================================================================
-- 2. CIENCIA (15 preguntas: 5 facil, 5 media, 5 dificil)
-- ============================================================================
INSERT INTO @Banco90 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1
(N'¿Qué planeta del sistema solar es conocido como el planeta rojo?', N'Marte', N'Venus', N'Júpiter', N'Mercurio', N'ciencia', 1, N'Sistema'),
(N'¿Qué gas absorben principalmente las plantas durante la fotosíntesis?', N'Dióxido de carbono', N'Nitrógeno', N'Helio', N'Metano', N'ciencia', 1, N'Sistema'),
(N'¿Cuál es el órgano encargado de bombear la sangre en el cuerpo humano?', N'Corazón', N'Hígado', N'Pulmón', N'Riñón', N'ciencia', 1, N'Sistema'),
(N'¿A qué temperatura hierve el agua pura a nivel del mar en grados Celsius?', N'100 °C', N'90 °C', N'80 °C', N'120 °C', N'ciencia', 1, N'Sistema'),
(N'¿Cuál es el satélite natural de la Tierra?', N'La Luna', N'Fobos', N'Europa', N'Titán', N'ciencia', 1, N'Sistema'),
-- Dificultad 2
(N'¿Cuál es el símbolo químico del oro en la tabla periódica?', N'Au', N'Ag', N'Go', N'Fe', N'ciencia', 2, N'Sistema'),
(N'¿Qué científica ganó dos premios Nobel en disciplinas distintas: Física y Química?', N'Marie Curie', N'Rosalind Franklin', N'Ada Lovelace', N'Lise Meitner', N'ciencia', 2, N'Sistema'),
(N'¿Qué tipo de célula sanguínea se encarga principalmente de transportar oxígeno?', N'Glóbulo rojo', N'Glóbulo blanco', N'Plaqueta', N'Neurona', N'ciencia', 2, N'Sistema'),
(N'¿En qué unidad del Sistema Internacional se mide la fuerza?', N'Newton', N'Joule', N'Watt', N'Pascal', N'ciencia', 2, N'Sistema'),
(N'¿Cuál es la velocidad aproximada de la luz en el vacío?', N'300.000 km/s', N'150.000 km/s', N'30.000 km/s', N'1.000.000 km/s', N'ciencia', 2, N'Sistema'),
-- Dificultad 3
(N'¿Qué orgánulo celular contiene su propio ADN y genera la mayor parte del ATP?', N'Mitocondria', N'Aparato de Golgi', N'Lisosoma', N'Ribosoma', N'ciencia', 3, N'Sistema'),
(N'¿Qué premio Nobel argentino descubrió los nucleótidos del azúcar y su rol en la biosíntesis de carbohidratos?', N'Luis Federico Leloir', N'Bernardo Houssay', N'César Milstein', N'René Favaloro', N'ciencia', 3, N'Sistema'),
(N'¿Qué ley de la termodinámica establece que la entropía de un sistema aislado tiende a aumentar?', N'Segunda ley', N'Primera ley', N'Ley cero', N'Tercera ley', N'ciencia', 3, N'Sistema'),
(N'¿Cuál es el elemento químico con número atómico 26?', N'Hierro', N'Cobre', N'Níquel', N'Cobalto', N'ciencia', 3, N'Sistema'),
(N'¿Qué partícula subatómica no posee carga eléctrica?', N'Neutrón', N'Protón', N'Electrón', N'Positrón', N'ciencia', 3, N'Sistema');

-- ============================================================================
-- 3. DEPORTE (15 preguntas: 5 facil, 5 media, 5 dificil)
-- ============================================================================
INSERT INTO @Banco90 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1
(N'¿En qué país ganó Argentina su tercera Copa Mundial de Fútbol en 2022?', N'Qatar', N'Rusia', N'Brasil', N'Francia', N'deporte', 1, N'Sistema'),
(N'¿Cuántos jugadores de un mismo equipo están en cancha al mismo tiempo en un partido de básquet?', N'5', N'6', N'7', N'11', N'deporte', 1, N'Sistema'),
(N'¿En qué superficie se juega el torneo de tenis Roland Garros?', N'Polvo de ladrillo', N'Césped', N'Cemento', N'Parquet', N'deporte', 1, N'Sistema'),
(N'¿Cuánto dura el tiempo reglamentario de un partido profesional de fútbol?', N'90 minutos', N'60 minutos', N'80 minutos', N'100 minutos', N'deporte', 1, N'Sistema'),
(N'¿Qué colores tienen los cinco aros olímpicos sobre fondo blanco?', N'Azul, amarillo, negro, verde y rojo', N'Azul, blanco, rojo, verde y gris', N'Amarillo, naranja, negro, azul y rojo', N'Verde, violeta, azul, negro y rojo', N'deporte', 1, N'Sistema'),
-- Dificultad 2
(N'¿Qué basquetbolista argentino ganó cuatro anillos de la NBA con San Antonio Spurs?', N'Emanuel Ginóbili', N'Luis Scola', N'Fabricio Oberto', N'Andrés Nocioni', N'deporte', 2, N'Sistema'),
(N'¿En qué año ganó Argentina la medalla de oro olímpica en básquet masculino?', N'2004', N'2000', N'2008', N'2012', N'deporte', 2, N'Sistema'),
(N'¿Cuántos puntos vale un try en el rugby sin conversión?', N'5 puntos', N'3 puntos', N'4 puntos', N'7 puntos', N'deporte', 2, N'Sistema'),
(N'¿Qué tenista argentino ganó el US Open en 2009?', N'Juan Martín del Potro', N'Guillermo Vilas', N'David Nalbandian', N'Gastón Gaudio', N'deporte', 2, N'Sistema'),
(N'¿Qué piloto argentino fue quíntuple campeón mundial de Fórmula 1?', N'Juan Manuel Fangio', N'Carlos Reutemann', N'José Froilán González', N'Oscar Gálvez', N'deporte', 2, N'Sistema'),
-- Dificultad 3
(N'¿Qué club argentino ganó la Copa Libertadores en cuatro ediciones consecutivas entre 1972 y 1975?', N'Independiente', N'Estudiantes de La Plata', N'Boca Juniors', N'River Plate', N'deporte', 3, N'Sistema'),
(N'¿Cuál es la distancia oficial de una maratón olímpica?', N'42,195 km', N'40,000 km', N'42,500 km', N'41,800 km', N'deporte', 3, N'Sistema'),
(N'¿En qué ciudad se disputaron los primeros Juegos Olímpicos de la era moderna en 1896?', N'Atenas', N'París', N'Londres', N'Roma', N'deporte', 3, N'Sistema'),
(N'¿Qué jugadora argentina de hockey sobre césped fue elegida 8 veces mejor del mundo por la FIH?', N'Luciana Aymar', N'Agustina Albertario', N'Noel Barrionuevo', N'Carla Rebecchi', N'deporte', 3, N'Sistema'),
(N'¿Quién anotó el primer gol en la historia de los Mundiales de Fútbol en 1930?', N'Lucien Laurent', N'Guillermo Stábile', N'Héctor Castro', N'Pedro Cea', N'deporte', 3, N'Sistema');

-- ============================================================================
-- 4. GEOGRAFIA (15 preguntas: 5 facil, 5 media, 5 dificil)
-- ============================================================================
INSERT INTO @Banco90 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1
(N'¿Cuál es la cordillera que recorre el oeste de América del Sur?', N'Cordillera de los Andes', N'Montañas Rocosas', N'Alpes', N'Himalaya', N'geografia', 1, N'Sistema'),
(N'¿Cuál es el océano más grande del planeta?', N'Océano Pacífico', N'Océano Atlántico', N'Océano Índico', N'Océano Ártico', N'geografia', 1, N'Sistema'),
(N'¿En qué provincia argentina se encuentran las Cataratas del Iguazú?', N'Misiones', N'Corrientes', N'Salta', N'Entre Ríos', N'geografia', 1, N'Sistema'),
(N'¿Cuál es la capital de Uruguay?', N'Montevideo', N'Punta del Este', N'Colonia del Sacramento', N'Salto', N'geografia', 1, N'Sistema'),
(N'¿En qué continente se encuentra el desierto del Sahara?', N'África', N'Asia', N'Oceanía', N'América', N'geografia', 1, N'Sistema'),
-- Dificultad 2
(N'¿Cuál es la montaña más alta de América?', N'Aconcagua', N'Ojos del Salado', N'Huascarán', N'Chimborazo', N'geografia', 2, N'Sistema'),
(N'¿Cuál es la capital de la provincia de Río Negro en Argentina?', N'Viedma', N'San Carlos de Bariloche', N'General Roca', N'Cipolletti', N'geografia', 2, N'Sistema'),
(N'¿Qué país tiene la mayor superficie territorial del mundo?', N'Rusia', N'Canadá', N'China', N'Estados Unidos', N'geografia', 2, N'Sistema'),
(N'¿Qué estrecho separa a España de Marruecos?', N'Estrecho de Gibraltar', N'Estrecho de Magallanes', N'Estrecho de Bering', N'Estrecho de Ormuz', N'geografia', 2, N'Sistema'),
(N'¿Cuál es la capital de Australia?', N'Canberra', N'Sídney', N'Melbourne', N'Brisbane', N'geografia', 2, N'Sistema'),
-- Dificultad 3
(N'¿Cuál es el lago navegable más alto del mundo?', N'Lago Titicaca', N'Lago Nahuel Huapi', N'Lago Baikal', N'Lago Victoria', N'geografia', 3, N'Sistema'),
(N'¿Qué país sudamericano es el único que tiene costas tanto en el océano Pacífico como en el mar Caribe?', N'Colombia', N'Venezuela', N'Ecuador', N'Perú', N'geografia', 3, N'Sistema'),
(N'¿Cuál es el punto geográfico más bajo de América, ubicado en la provincia de Santa Cruz?', N'Laguna del Carbón', N'Salinas Grandes', N'Depresión de Gualicho', N'Valle de la Luna', N'geografia', 3, N'Sistema'),
(N'¿Qué río europeo atraviesa mayor cantidad de países?', N'Danubio', N'Rin', N'Volga', N'Sena', N'geografia', 3, N'Sistema'),
(N'¿Cuál es la capital de Islandia?', N'Reikiavik', N'Oslo', N'Helsinki', N'Tórshavn', N'geografia', 3, N'Sistema');

-- ============================================================================
-- 5. ARTE (15 preguntas: 5 facil, 5 media, 5 dificil)
-- ============================================================================
INSERT INTO @Banco90 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1
(N'¿Quién escribió la novela Don Quijote de la Mancha?', N'Miguel de Cervantes', N'Lope de Vega', N'Federico García Lorca', N'Gabriel García Márquez', N'arte', 1, N'Sistema'),
(N'¿Qué pintor neerlandés realizó el cuadro La noche estrellada?', N'Vincent van Gogh', N'Rembrandt', N'Claude Monet', N'Johannes Vermeer', N'arte', 1, N'Sistema'),
(N'¿Cuál es el instrumento de fuelle más característico del tango rioplatense?', N'Bandoneón', N'Arpa', N'Trompeta', N'Flauta traversa', N'arte', 1, N'Sistema'),
(N'¿En qué ciudad argentina está ubicado el Teatro Colón?', N'Buenos Aires', N'Rosario', N'Córdoba', N'La Plata', N'arte', 1, N'Sistema'),
(N'¿Cuántas cuerdas tiene normalmente una guitarra criolla clásica?', N'6', N'4', N'5', N'8', N'arte', 1, N'Sistema'),
-- Dificultad 2
(N'¿Qué escritor argentino es autor de Ficciones y El Aleph?', N'Jorge Luis Borges', N'Julio Cortázar', N'Adolfo Bioy Casares', N'Roberto Arlt', N'arte', 2, N'Sistema'),
(N'¿Qué película argentina ganó el premio Óscar a mejor película internacional en 2010?', N'El secreto de sus ojos', N'La historia oficial', N'Relatos salvajes', N'Nueve reinas', N'arte', 2, N'Sistema'),
(N'¿Quién compuso la obra Adiós Nonino?', N'Astor Piazzolla', N'Aníbal Troilo', N'Osvaldo Pugliese', N'Carlos Gardel', N'arte', 2, N'Sistema'),
(N'¿A qué movimiento artístico pertenece la obra Guernica de Pablo Picasso?', N'Cubismo', N'Impresionismo', N'Barroco', N'Rococó', N'arte', 2, N'Sistema'),
(N'¿Qué pintor argentino inmortalizó el paisaje portuario del barrio de La Boca?', N'Benito Quinquela Martín', N'Antonio Berni', N'Xul Solar', N'Prilidiano Pueyrredón', N'arte', 2, N'Sistema'),
-- Dificultad 3
(N'¿Qué arquitecto español diseñó la Basílica de la Sagrada Familia en Barcelona?', N'Antoni Gaudí', N'Santiago Calatrava', N'Rafael Moneo', N'César Pelli', N'arte', 3, N'Sistema'),
(N'¿Qué pintor italiano decoró la bóveda de la Capilla Sixtina en el Vaticano?', N'Miguel Ángel', N'Rafael Sanzio', N'Sandro Botticelli', N'Caravaggio', N'arte', 3, N'Sistema'),
(N'¿En qué año se publicó la novela Rayuela de Julio Cortázar?', N'1963', N'1955', N'1971', N'1949', N'arte', 3, N'Sistema'),
(N'¿Cuál es la técnica pictórica que utiliza pigmentos diluidos sobre yeso húmedo?', N'Fresco', N'Temple', N'Acuarela', N'Grabado', N'arte', 3, N'Sistema'),
(N'¿Qué compositor italiano creó Las cuatro estaciones?', N'Antonio Vivaldi', N'Giuseppe Verdi', N'Giacomo Puccini', N'Gioachino Rossini', N'arte', 3, N'Sistema');

-- ============================================================================
-- 6. MATEMATICA (15 preguntas: 5 facil, 5 media, 5 dificil)
-- ============================================================================
INSERT INTO @Banco90 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1
(N'¿Cuánto es 7 x 8?', N'56', N'54', N'48', N'64', N'matematica', 1, N'Sistema'),
(N'¿Cuál es la raíz cuadrada exacta de 81?', N'9', N'8', N'7', N'11', N'matematica', 1, N'Sistema'),
(N'¿Cuántos grados suman los ángulos interiores de un triángulo?', N'180°', N'90°', N'270°', N'360°', N'matematica', 1, N'Sistema'),
(N'¿Cuál es el 25% de 200?', N'50', N'25', N'40', N'75', N'matematica', 1, N'Sistema'),
(N'¿Cuál es el único número primo que es par?', N'2', N'4', N'0', N'6', N'matematica', 1, N'Sistema'),
-- Dificultad 2
(N'Si 3x + 7 = 22, ¿cuánto vale x?', N'5', N'4', N'6', N'7', N'matematica', 2, N'Sistema'),
(N'¿Cuál es el área de un triángulo de base 10 cm y altura 6 cm?', N'30 cm²', N'60 cm²', N'16 cm²', N'20 cm²', N'matematica', 2, N'Sistema'),
(N'¿Cuánto es 2 elevado a la 6?', N'64', N'32', N'128', N'48', N'matematica', 2, N'Sistema'),
(N'¿Cuál es el máximo común divisor (MCD) de 24 y 36?', N'12', N'6', N'18', N'4', N'matematica', 2, N'Sistema'),
(N'¿Cuánto es 3/4 + 5/8 expresado como fracción irreducible?', N'11/8', N'8/12', N'9/8', N'7/4', N'matematica', 2, N'Sistema'),
-- Dificultad 3
(N'¿Cuál es el valor de logaritmo en base 2 de 32?', N'5', N'4', N'6', N'8', N'matematica', 3, N'Sistema'),
(N'En un triángulo rectángulo con catetos de 6 y 8, ¿cuánto mide la hipotenusa?', N'10', N'12', N'14', N'9', N'matematica', 3, N'Sistema'),
(N'¿Cuál es la derivada de f(x) = 3x² respecto de x?', N'6x', N'3x', N'6x²', N'9x', N'matematica', 3, N'Sistema'),
(N'¿Cuántas permutaciones distintas se pueden formar con 4 elementos sin repetición (4!)?', N'24', N'16', N'12', N'36', N'matematica', 3, N'Sistema'),
(N'¿Cuál es la suma de los primeros 10 números naturales positivos (1 + 2 + ... + 10)?', N'55', N'45', N'50', N'65', N'matematica', 3, N'Sistema');

INSERT INTO dbo.preguntas
    (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por)
SELECT s.enunciado, s.respuesta_correcta, s.inc1, s.inc2, s.inc3, s.categoria, s.dificultad, s.creada_por
FROM @Banco90 s
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.preguntas p WHERE p.enunciado = s.enunciado
);
GO

SELECT
    categoria,
    dificultad,
    COUNT(*) AS cantidad
FROM dbo.preguntas
GROUP BY categoria, dificultad
ORDER BY categoria, dificultad;
GO
