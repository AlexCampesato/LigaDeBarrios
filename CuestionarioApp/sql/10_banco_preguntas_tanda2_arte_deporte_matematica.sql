-- ============================================================================
-- CuestionarioApp - Rebalanceo y ampliacion del banco de preguntas - Tanda 2
-- Categorias cubiertas: arte, deporte, matematica
-- Objetivo por categoria: 50 preguntas (20 dif. 1, 18 dif. 2, 12 dif. 3)
-- No modifica historia, ciencia ni geografia (ya completadas en Tanda 1)
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable con F5)
-- Prerrequisito: scripts 01 a 09 ejecutados sobre CuestionarioDB
-- ============================================================================

USE [CuestionarioDB];
GO

-- ============================================================================
-- 1. REBALANCEO DE PREGUNTAS EXISTENTES DE DIFICULTAD 1
-- ============================================================================
-- Revision de las 18 preguntas actuales con dificultad = 1 en estas 3 categorias:
--   * arte (6 actuales): todas son cultura general basica (Mona Lisa, Don
--     Quijote, La noche estrellada, bandoneon, Teatro Colon, 6 cuerdas de
--     guitarra), por lo que se mantienen en dificultad 1.
--   * deporte (7 actuales): se suben a dificultad 2 las preguntas sobre la
--     superficie de Roland Garros (dato especifico de Grand Slams) y los 5
--     colores exactos de los aros olimpicos (combinaciones distractoras
--     parecidas). Quedan 5 en dificultad 1 y 7 en dificultad 2.
--   * matematica (5 actuales): se sube a dificultad 2 la pregunta sobre el
--     unico numero primo par (concepto teorico escolar, mas alla de cuentas
--     cotidianas). Quedan 4 en dificultad 1 y 6 en dificultad 2.

UPDATE dbo.preguntas
SET dificultad = 2
WHERE categoria = N'deporte'
  AND dificultad = 1
  AND enunciado IN (
      N'¿En qué superficie se juega el torneo de tenis Roland Garros?',
      N'¿Qué colores tienen los cinco aros olímpicos sobre fondo blanco?'
  );

UPDATE dbo.preguntas
SET dificultad = 2
WHERE categoria = N'matematica'
  AND dificultad = 1
  AND enunciado IN (
      N'¿Cuál es el único número primo que es par?'
  );
GO

-- ============================================================================
-- 2. AMPLIACION IDEMPOTENTE DEL BANCO (101 preguntas nuevas: 33 + 33 + 35)
-- ============================================================================
DECLARE @Tanda2 TABLE (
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
-- 2.1 ARTE (+33 nuevas: +14 dif. 1, +13 dif. 2, +6 dif. 3 -> 20 / 18 / 12)
-- ============================================================================
INSERT INTO @Tanda2 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1 (14 nuevas; con 6 existentes = 20)
(N'¿Qué escritor inglés creó la obra teatral Romeo y Julieta?', N'William Shakespeare', N'Charles Dickens', N'Oscar Wilde', N'Edgar Allan Poe', N'arte', 1, N'Sistema'),
(N'¿Qué famoso personaje de historietas argentino creó Quino?', N'Mafalda', N'Patoruzú', N'Clemente', N'Inodoro Pereyra', N'arte', 1, N'Sistema'),
(N'¿Cuántas notas musicales componen la escala diatónica básica (do, re, mi...)?', N'7', N'5', N'6', N'9', N'arte', 1, N'Sistema'),
(N'¿Qué color se obtiene al mezclar pintura azul y pintura amarilla?', N'Verde', N'Violeta', N'Naranja', N'Marrón', N'arte', 1, N'Sistema'),
(N'¿Qué famoso museo de París alberga la pintura de la Mona Lisa?', N'Museo del Louvre', N'Museo del Prado', N'Museo Británico', N'Galería Uffizi', N'arte', 1, N'Sistema'),
(N'¿Qué género musical y danza típica del Río de la Plata tiene a Carlos Gardel como máximo ícono histórico?', N'Tango', N'Samba', N'Flamenco', N'Bolero', N'arte', 1, N'Sistema'),
(N'¿Qué instrumento musical de teclas blancas y negras es uno de los más populares en la música clásica y moderna?', N'Piano', N'Violín', N'Arpa', N'Saxofón', N'arte', 1, N'Sistema'),
(N'¿Qué famoso niño de madera al que le crecía la nariz al mentir protagoniza el cuento de Carlo Collodi?', N'Pinocho', N'Peter Pan', N'Pulgarcito', N'El Principito', N'arte', 1, N'Sistema'),
(N'¿Qué banda británica de rock integrada por Lennon, McCartney, Harrison y Starr revolucionó la música en los años sesenta?', N'The Beatles', N'The Rolling Stones', N'Queen', N'Pink Floyd', N'arte', 1, N'Sistema'),
(N'¿Qué arte consiste en moldear o tallar materiales como piedra, madera o arcilla para crear figuras en tres dimensiones?', N'Escultura', N'Fotografía', N'Grabado', N'Acuarela', N'arte', 1, N'Sistema'),
(N'¿Qué famoso premio entrega anualmente la Academia de Hollywood a lo mejor del cine?', N'Premio Óscar', N'Premio Grammy', N'Premio Pulitzer', N'Premio Nobel', N'arte', 1, N'Sistema'),
(N'¿Qué escritor francés creó el famoso libro El Principito?', N'Antoine de Saint-Exupéry', N'Julio Verne', N'Victor Hugo', N'Alejandro Dumas', N'arte', 1, N'Sistema'),
(N'¿Qué famoso cantante y compositor argentino lideró la banda Soda Stereo?', N'Gustavo Cerati', N'Charly García', N'Luis Alberto Spinetta', N'Fito Páez', N'arte', 1, N'Sistema'),
(N'¿Qué arte escénico combina música, canto lírico y actuación teatral sobre un escenario?', N'Ópera', N'Mimo', N'Stand-up', N'Origami', N'arte', 1, N'Sistema'),
-- Dificultad 2 (13 nuevas; con 5 existentes = 18)
(N'¿Qué escritor colombiano ganó el Premio Nobel de Literatura y escribió Cien años de soledad?', N'Gabriel García Márquez', N'Mario Vargas Llosa', N'Pablo Neruda', N'Octavio Paz', N'arte', 2, N'Sistema'),
(N'¿Qué poeta argentino escribió el poema gauchesco Martín Fierro?', N'José Hernández', N'Esteban Echeverría', N'Leopoldo Lugones', N'Domingo Faustino Sarmiento', N'arte', 2, N'Sistema'),
(N'¿Qué pintor español surrealista es famoso por los relojes blandos en La persistencia de la memoria?', N'Salvador Dalí', N'Joan Miró', N'Pablo Picasso', N'Francisco de Goya', N'arte', 2, N'Sistema'),
(N'¿Qué pintora mexicana es reconocida mundialmente por sus autorretratos y su estilo ligado a la cultura popular de su país?', N'Frida Kahlo', N'Remedios Varo', N'Leonora Carrington', N'Tarsila do Amaral', N'arte', 2, N'Sistema'),
(N'¿Qué famoso museo de arte se encuentra en Madrid y alberga Las Meninas de Velázquez?', N'Museo del Prado', N'Museo Reina Sofía', N'Museo Guggenheim', N'Museo del Louvre', N'arte', 2, N'Sistema'),
(N'¿Qué pintor noruego realizó la famosa obra expresionista El grito?', N'Edvard Munch', N'Gustav Klimt', N'Wassily Kandinsky', N'Henri Matisse', N'arte', 2, N'Sistema'),
(N'¿Qué compositor austríaco, niño prodigio del clasicismo, escribió La flauta mágica y Don Giovanni?', N'Wolfgang Amadeus Mozart', N'Franz Schubert', N'Joseph Haydn', N'Johannes Brahms', N'arte', 2, N'Sistema'),
(N'¿Qué película argentina de 1985 dirigida por Luis Puenzo ganó el primer Óscar a mejor película extranjera del país?', N'La historia oficial', N'El secreto de sus ojos', N'La tregua', N'Camila', N'arte', 2, N'Sistema'),
(N'¿Qué estilo arquitectónico medieval se caracteriza por sus arcos apuntados, bóvedas de crucería y grandes vitrales?', N'Arte gótico', N'Arte barroco', N'Arte neoclásico', N'Art déco', N'arte', 2, N'Sistema'),
(N'¿Qué compositor alemán del período barroco escribió los Conciertos de Brandeburgo y El clave bien temperado?', N'Johann Sebastian Bach', N'Georg Friedrich Händel', N'Richard Wagner', N'Robert Schumann', N'arte', 2, N'Sistema'),
(N'¿Qué poeta chileno ganó el Premio Nobel de Literatura en 1971 y escribió Veinte poemas de amor y una canción desesperada?', N'Pablo Neruda', N'Vicente Huidobro', N'Nicanor Parra', N'Rubén Darío', N'arte', 2, N'Sistema'),
(N'¿Qué movimiento pictórico francés del siglo XIX, con referentes como Claude Monet, buscaba captar la luz y el instante al aire libre?', N'Impresionismo', N'Cubismo', N'Surrealismo', N'Futurismo', N'arte', 2, N'Sistema'),
(N'¿Qué célebre cantante argentina de folclore fue apodada La Negra y popularizó Gracias a la vida y Alfonsina y el mar?', N'Mercedes Sosa', N'Soledad Pastorutti', N'Gilda', N'Tita Merello', N'arte', 2, N'Sistema'),
-- Dificultad 3 (6 nuevas; con 6 existentes = 12)
(N'¿Qué pintor neerlandés del siglo XVII realizó la obra La joven de la perla?', N'Johannes Vermeer', N'Rembrandt', N'Frans Hals', N'Pieter Bruegel', N'arte', 3, N'Sistema'),
(N'¿Qué arquitecto argentino diseñó las Torres Petronas en Kuala Lumpur, Malasia?', N'César Pelli', N'Clorindo Testa', N'Amancio Williams', N'Mario Roberto Álvarez', N'arte', 3, N'Sistema'),
(N'¿Qué pintor argentino creó los famosos personajes Juanito Laguna y Ramona Montiel utilizando técnica de collage?', N'Antonio Berni', N'Xul Solar', N'Emilio Pettoruti', N'León Ferrari', N'arte', 3, N'Sistema'),
(N'¿Qué movimiento de arquitectura y diseño fundó Walter Gropius en Alemania en 1919?', N'Bauhaus', N'De Stijl', N'Art Nouveau', N'Brutalismo', N'arte', 3, N'Sistema'),
(N'¿Qué compositor ruso revolucionó la música del siglo XX con el estreno del ballet La consagración de la primavera en 1913?', N'Ígor Stravinski', N'Piotr Ilich Chaikovski', N'Serguéi Prokófiev', N'Dmitri Shostakóvich', N'arte', 3, N'Sistema'),
(N'¿Qué pintor del Renacimiento italiano realizó El nacimiento de Venus, conservado en la Galería Uffizi de Florencia?', N'Sandro Botticelli', N'Rafael Sanzio', N'Tiziano', N'Tintoretto', N'arte', 3, N'Sistema');

-- ============================================================================
-- 2.2 DEPORTE (+33 nuevas: +15 dif. 1, +11 dif. 2, +7 dif. 3 -> 20 / 18 / 12)
-- ============================================================================
INSERT INTO @Tanda2 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1 (15 nuevas; con 5 existentes tras rebalanceo = 20)
(N'¿Qué tarjeta muestra el árbitro en el fútbol para expulsar a un jugador del partido?', N'Tarjeta roja', N'Tarjeta amarilla', N'Tarjeta azul', N'Tarjeta verde', N'deporte', 1, N'Sistema'),
(N'¿Con qué parte del cuerpo NO pueden tocar la pelota los jugadores de campo en el fútbol?', N'Con las manos y los brazos', N'Con la cabeza', N'Con el pecho', N'Con los pies', N'deporte', 1, N'Sistema'),
(N'¿Qué implemento utilizan los jugadores para golpear la pelota en el hockey sobre césped?', N'Palo de hockey', N'Raqueta', N'Bate', N'Remo', N'deporte', 1, N'Sistema'),
(N'¿Cuántos jugadores de un mismo equipo están en cancha al mismo tiempo en un partido de vóley?', N'6', N'5', N'7', N'9', N'deporte', 1, N'Sistema'),
(N'¿Qué medalla recibe el deportista que obtiene el primer puesto en los Juegos Olímpicos?', N'Medalla de oro', N'Medalla de plata', N'Medalla de bronce', N'Medalla de platino', N'deporte', 1, N'Sistema'),
(N'¿Qué deporte consiste en desplazarse en el agua utilizando distintos estilos como crol, espalda, pecho y mariposa?', N'Natación', N'Remo', N'Waterpolo', N'Vela', N'deporte', 1, N'Sistema'),
(N'¿Qué selección de fútbol ganó el Mundial de 1986 en México con Diego Maradona como capitán?', N'Argentina', N'Brasil', N'Alemania', N'Italia', N'deporte', 1, N'Sistema'),
(N'¿En qué deporte se encesta la pelota en un aro con red ubicado a 3,05 metros de altura?', N'Básquet', N'Handball', N'Vóley', N'Rugby', N'deporte', 1, N'Sistema'),
(N'¿Qué deporte de combate se practica dentro de un ring usando guantes acolchados y solo golpes de puño?', N'Boxeo', N'Judo', N'Taekwondo', N'Esgrima', N'deporte', 1, N'Sistema'),
(N'¿Cuál es la forma característica de la pelota que se utiliza en el rugby?', N'Ovalada', N'Esférica', N'Cúbica', N'Cilíndrica', N'deporte', 1, N'Sistema'),
(N'¿Qué deporte utiliza una pelota pequeña y palos para embocarla en hoyos con la menor cantidad de golpes posible?', N'Golf', N'Polo', N'Críquet', N'Béisbol', N'deporte', 1, N'Sistema'),
(N'¿Qué apodo histórico recibe la selección argentina masculina de rugby?', N'Los Pumas', N'Los Leones', N'Los Gladiadores', N'Los Murciélagos', N'deporte', 1, N'Sistema'),
(N'¿Qué apodo histórico recibe la selección argentina femenina de hockey sobre césped?', N'Las Leonas', N'Las Panteras', N'Las Yaguaretés', N'Las Garzas', N'deporte', 1, N'Sistema'),
(N'¿Cómo se llama en el fútbol el tiro directo desde el punto ubicado a 11 metros del arco tras una falta dentro del área?', N'Penal', N'Tiro de esquina', N'Saque lateral', N'Saque de arco', N'deporte', 1, N'Sistema'),
(N'¿En qué deporte se compite corriendo sobre bicicletas en ruta o en pista?', N'Ciclismo', N'Atletismo', N'Patinaje', N'Triatlón', N'deporte', 1, N'Sistema'),
-- Dificultad 2 (11 nuevas; con 7 existentes tras rebalanceo = 18)
(N'¿En qué superficie se disputa tradicionalmente el torneo de tenis de Wimbledon?', N'Césped', N'Polvo de ladrillo', N'Cemento', N'Carpeta sintética', N'deporte', 2, N'Sistema'),
(N'¿Cuántos jugadores de un mismo equipo están en cancha al inicio de un partido de rugby tradicional (rugby union)?', N'15', N'11', N'13', N'12', N'deporte', 2, N'Sistema'),
(N'¿En qué año ganó Argentina su primera Copa Mundial de Fútbol?', N'1978', N'1974', N'1982', N'1986', N'deporte', 2, N'Sistema'),
(N'¿Qué país fue sede y campeón de la primera Copa Mundial de Fútbol de la historia en 1930?', N'Uruguay', N'Argentina', N'Brasil', N'Italia', N'deporte', 2, N'Sistema'),
(N'¿Cuántos puntos vale un lanzamiento encestado desde detrás de la línea de larga distancia en el básquet?', N'3 puntos', N'2 puntos', N'4 puntos', N'1 punto', N'deporte', 2, N'Sistema'),
(N'¿Qué tres disciplinas deportivas componen un triatlón en orden oficial?', N'Natación, ciclismo y carrera a pie', N'Remo, ciclismo y natación', N'Carrera a pie, natación y escalada', N'Ciclismo, patinaje y carrera a pie', N'deporte', 2, N'Sistema'),
(N'¿Qué tenista argentino ganó cuatro títulos de Grand Slam individuales en la década de 1970?', N'Guillermo Vilas', N'José Luis Clerc', N'Gastón Gaudio', N'David Nalbandian', N'deporte', 2, N'Sistema'),
(N'¿Cuántos sets necesita ganar un jugador para vencer en un partido individual masculino de Grand Slam en tenis?', N'3 sets', N'2 sets', N'4 sets', N'5 sets', N'deporte', 2, N'Sistema'),
(N'¿Qué boxeador argentino fue campeón mundial de peso mediano durante siete años consecutivos entre 1970 y 1977?', N'Carlos Monzón', N'Nicolino Locche', N'Pascual Pérez', N'Víctor Galíndez', N'deporte', 2, N'Sistema'),
(N'¿Qué pieza del ajedrez es la única capaz de saltar por encima de otras piezas en el tablero?', N'Caballo', N'Alfil', N'Torre', N'Dama', N'deporte', 2, N'Sistema'),
(N'¿Qué país es el único que participó en todas las ediciones de la Copa Mundial de Fútbol masculina disputadas entre 1930 y 2022?', N'Brasil', N'Alemania', N'Argentina', N'Italia', N'deporte', 2, N'Sistema'),
-- Dificultad 3 (7 nuevas; con 5 existentes = 12)
(N'¿Qué nadadora fue la primera mujer argentina en participar en los Juegos Olímpicos y ganó plata en 100 metros libre en Berlín 1936?', N'Jeannette Campbell', N'Georgina Bardach', N'Alicia Boscatto', N'Cecilia Biagioli', N'deporte', 3, N'Sistema'),
(N'¿Qué judoca argentina ganó la medalla de oro olímpica en Río de Janeiro 2016 en la categoría hasta 48 kg?', N'Paula Pareto', N'Gabriela Sabatini', N'Georgina Bardach', N'Cecilia Carranza', N'deporte', 3, N'Sistema'),
(N'¿En qué año se disputó el primer Tour de Francia de ciclismo?', N'1903', N'1896', N'1912', N'1920', N'deporte', 3, N'Sistema'),
(N'¿Cuál es la altura oficial de la red en el centro de una cancha de vóley masculino profesional?', N'2,43 metros', N'2,24 metros', N'2,35 metros', N'2,50 metros', N'deporte', 3, N'Sistema'),
(N'¿Qué atleta estadounidense ganó cuatro medallas de oro en los Juegos Olímpicos de Berlín 1936?', N'Jesse Owens', N'Carl Lewis', N'Paavo Nurmi', N'Bob Beamon', N'deporte', 3, N'Sistema'),
(N'¿Qué piloto argentino logró la primera victoria de Ferrari en el Campeonato Mundial de Fórmula 1 en Silverstone 1951?', N'José Froilán González', N'Juan Manuel Fangio', N'Carlos Reutemann', N'Onofre Marimón', N'deporte', 3, N'Sistema'),
(N'¿Qué selección ganó la primera Copa Mundial de Rugby de la historia en 1987?', N'Nueva Zelanda', N'Sudáfrica', N'Australia', N'Inglaterra', N'deporte', 3, N'Sistema');

-- ============================================================================
-- 2.3 MATEMATICA (+35 nuevas: +16 dif. 1, +12 dif. 2, +7 dif. 3 -> 20 / 18 / 12)
-- ============================================================================
INSERT INTO @Tanda2 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1 (16 nuevas; con 4 existentes tras rebalanceo = 20)
(N'¿Cuánto es 25 + 37?', N'62', N'52', N'64', N'72', N'matematica', 1, N'Sistema'),
(N'¿Cuánto es 100 - 36?', N'64', N'66', N'74', N'54', N'matematica', 1, N'Sistema'),
(N'¿Cuánto es 9 x 6?', N'54', N'45', N'56', N'63', N'matematica', 1, N'Sistema'),
(N'¿Cuánto es 72 dividido por 8?', N'9', N'7', N'8', N'12', N'matematica', 1, N'Sistema'),
(N'¿Cuál es el 10% de 350?', N'35', N'30', N'70', N'15', N'matematica', 1, N'Sistema'),
(N'¿Cuál es el 50% de 84?', N'42', N'40', N'44', N'21', N'matematica', 1, N'Sistema'),
(N'¿Cuántos lados tiene un hexágono?', N'6', N'5', N'7', N'8', N'matematica', 1, N'Sistema'),
(N'¿Cuántos grados mide un ángulo recto?', N'90°', N'45°', N'180°', N'60°', N'matematica', 1, N'Sistema'),
(N'¿Cuál es el perímetro de un cuadrado cuyos lados miden 5 cm?', N'20 cm', N'25 cm', N'15 cm', N'10 cm', N'matematica', 1, N'Sistema'),
(N'¿Cuál es el área de un rectángulo de 8 cm de base y 3 cm de altura?', N'24 cm²', N'11 cm²', N'22 cm²', N'12 cm²', N'matematica', 1, N'Sistema'),
(N'¿Cuántos minutos hay en 2 horas y media?', N'150 minutos', N'120 minutos', N'130 minutos', N'180 minutos', N'matematica', 1, N'Sistema'),
(N'¿Cuánto es 12 x 10?', N'120', N'102', N'112', N'1200', N'matematica', 1, N'Sistema'),
(N'¿Cuál es la mitad de 150?', N'75', N'65', N'70', N'85', N'matematica', 1, N'Sistema'),
(N'¿Cuál es el doble de 45?', N'90', N'80', N'85', N'95', N'matematica', 1, N'Sistema'),
(N'Si comprás 3 cuadernos a $400 cada uno, ¿cuánto pagás en total?', N'$1.200', N'$1.000', N'$1.400', N'$800', N'matematica', 1, N'Sistema'),
(N'¿Cuánto es 5 elevado al cuadrado (5²)?', N'25', N'10', N'15', N'30', N'matematica', 1, N'Sistema'),
-- Dificultad 2 (12 nuevas; con 6 existentes tras rebalanceo = 18)
(N'Si 5x - 10 = 25, ¿cuánto vale x?', N'7', N'3', N'5', N'9', N'matematica', 2, N'Sistema'),
(N'¿Cuál es el mínimo común múltiplo (MCM) de 12 y 18?', N'36', N'6', N'24', N'72', N'matematica', 2, N'Sistema'),
(N'¿Cuál es el valor de la raíz cúbica exacta de 27?', N'3', N'9', N'6', N'4', N'matematica', 2, N'Sistema'),
(N'Si un artículo de $2.000 tiene un 15% de descuento, ¿cuál es su precio final?', N'$1.700', N'$1.850', N'$1.600', N'$1.750', N'matematica', 2, N'Sistema'),
(N'¿Cuánto es 3 elevado a la 4?', N'81', N'12', N'27', N'64', N'matematica', 2, N'Sistema'),
(N'¿Cuántos grados suman los ángulos interiores de un cuadrilátero?', N'360°', N'180°', N'270°', N'540°', N'matematica', 2, N'Sistema'),
(N'¿Cuál es el resultado de 2 + 3 x 4 respetando la jerarquía de operaciones?', N'14', N'20', N'18', N'24', N'matematica', 2, N'Sistema'),
(N'¿Cuál es el promedio (media aritmética) de los números 10, 14, 18 y 22?', N'16', N'14', N'15', N'18', N'matematica', 2, N'Sistema'),
(N'¿Cuánto es 2/3 multiplicado por 9/4 expresado como fracción irreducible?', N'3/2', N'11/7', N'6/7', N'9/8', N'matematica', 2, N'Sistema'),
(N'¿Cuál es el volumen de un cubo cuya arista mide 4 cm?', N'64 cm³', N'16 cm³', N'48 cm³', N'32 cm³', N'matematica', 2, N'Sistema'),
(N'¿Qué número continúa en la sucesión aritmética 7, 13, 19, 25, ...?', N'31', N'29', N'30', N'33', N'matematica', 2, N'Sistema'),
(N'Al lanzar un dado equilibrado de 6 caras numeradas del 1 al 6, ¿cuál es la probabilidad de obtener un número par?', N'1/2', N'1/3', N'1/6', N'2/3', N'matematica', 2, N'Sistema'),
-- Dificultad 3 (7 nuevas; con 5 existentes = 12)
(N'¿Cuáles son las dos soluciones reales de la ecuación cuadrática x² - 5x + 6 = 0?', N'x = 2 y x = 3', N'x = -2 y x = -3', N'x = 1 y x = 6', N'x = 2 y x = -3', N'matematica', 3, N'Sistema'),
(N'¿Cuál es el valor exacto de sen(30°) + cos(60°)?', N'1', N'0', N'1/2', N'2', N'matematica', 3, N'Sistema'),
(N'¿Cuál es el valor del determinante de la matriz 2x2 [[3, 2], [1, 4]]?', N'10', N'14', N'6', N'8', N'matematica', 3, N'Sistema'),
(N'¿Cuántas combinaciones distintas de 2 elementos se pueden elegir de un conjunto de 5 elementos sin importar el orden?', N'10', N'20', N'15', N'25', N'matematica', 3, N'Sistema'),
(N'¿Cuál es la integral definida de f(x) = 2x entre x = 0 y x = 3?', N'9', N'6', N'12', N'18', N'matematica', 3, N'Sistema'),
(N'¿Cuál es el séptimo término de la sucesión de Fibonacci si comienza en 1, 1, 2, 3, 5, ...?', N'13', N'8', N'21', N'11', N'matematica', 3, N'Sistema'),
(N'En el conjunto de los números complejos, ¿a qué es igual i elevado a la 4 (siendo i² = -1)?', N'1', N'-1', N'i', N'-i', N'matematica', 3, N'Sistema');

-- Insercion idempotente verificando por enunciado
INSERT INTO dbo.preguntas
    (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por)
SELECT s.enunciado, s.respuesta_correcta, s.inc1, s.inc2, s.inc3, s.categoria, s.dificultad, s.creada_por
FROM @Tanda2 s
WHERE NOT EXISTS (
    SELECT 1
    FROM dbo.preguntas p
    WHERE p.enunciado = s.enunciado
);
GO

-- ============================================================================
-- 3. VERIFICACION FINAL CON ROLLUP POR CATEGORIA Y DIFICULTAD
-- ============================================================================
SELECT
    CASE WHEN GROUPING(p.categoria) = 1 THEN N'TOTAL GENERAL' ELSE p.categoria END AS categoria,
    CASE
        WHEN GROUPING(p.categoria) = 1 THEN N'TOTAL'
        WHEN GROUPING(p.dificultad) = 1 THEN N'Subtotal'
        ELSE CAST(p.dificultad AS NVARCHAR(20))
    END AS dificultad,
    COUNT(*) AS cantidad
FROM dbo.preguntas p
GROUP BY ROLLUP (p.categoria, p.dificultad)
ORDER BY
    GROUPING(p.categoria),
    p.categoria,
    GROUPING(p.dificultad),
    p.dificultad;
GO
