-- ============================================================================
-- CuestionarioApp - Rebalanceo y ampliacion del banco de preguntas - Tanda 1
-- Categorias cubiertas: historia, ciencia, geografia
-- Objetivo por categoria: 50 preguntas (20 dif. 1, 18 dif. 2, 12 dif. 3)
-- Compatible con SQL Server / SSMS 22 (100% idempotente: ejecutable con F5)
-- Prerrequisito: scripts 01 a 08 ejecutados sobre CuestionarioDB
-- ============================================================================

USE [CuestionarioDB];
GO

-- ============================================================================
-- 1. REBALANCEO DE PREGUNTAS EXISTENTES DE DIFICULTAD 1
-- ============================================================================
-- Revision de las 21 preguntas actuales con dificultad = 1 en estas 3 categorias:
--   * historia (7 actuales): se suben a dificultad 2 las 2 preguntas que piden
--     anios exactos con distractores cercanos (llegada a la Luna 1969 y caida
--     del Muro de Berlin 1989). Quedan 5 en dificultad 1 y 7 en dificultad 2.
--   * ciencia (7 actuales): se sube a dificultad 2 la pregunta sobre el gas
--     absorbido en la fotosintesis (concepto escolar que suele confundirse con
--     el oxigeno liberado). Quedan 6 en dificultad 1 y 6 en dificultad 2.
--   * geografia (7 actuales): todas corresponden a cultura general basica
--     (capitales de Argentina/Uruguay, Amazonas, Andes, Pacifico, Iguazu,
--     Sahara), por lo que se mantienen en dificultad 1.

UPDATE dbo.preguntas
SET dificultad = 2
WHERE categoria = N'historia'
  AND dificultad = 1
  AND enunciado IN (
      N'¿En qué año llegó el ser humano a la Luna por primera vez?',
      N'¿En qué año cayó el Muro de Berlín?'
  );

UPDATE dbo.preguntas
SET dificultad = 2
WHERE categoria = N'ciencia'
  AND dificultad = 1
  AND enunciado IN (
      N'¿Qué gas absorben principalmente las plantas durante la fotosíntesis?'
  );
GO

-- ============================================================================
-- 2. AMPLIACION IDEMPOTENTE DEL BANCO (99 preguntas nuevas: 33 por categoria)
-- ============================================================================
DECLARE @Tanda1 TABLE (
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
-- 2.1 HISTORIA (+33 nuevas: +15 dif. 1, +11 dif. 2, +7 dif. 3 -> 20 / 18 / 12)
-- ============================================================================
INSERT INTO @Tanda1 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1 (15 nuevas; con 5 existentes = 20)
(N'¿Quién cruzó la cordillera de los Andes para liberar a Chile y Perú?', N'José de San Martín', N'Manuel Belgrano', N'Domingo Faustino Sarmiento', N'Bernardino Rivadavia', N'historia', 1, N'Sistema'),
(N'¿Qué navegante europeo llegó a América en 1492?', N'Cristóbal Colón', N'Fernando de Magallanes', N'Vasco da Gama', N'Marco Polo', N'historia', 1, N'Sistema'),
(N'¿Qué famoso barco de pasajeros se hundió en 1912 tras chocar contra un iceberg?', N'Titanic', N'Lusitania', N'Britannic', N'Santa María', N'historia', 1, N'Sistema'),
(N'¿Cómo se llamaban los antiguos gobernantes de Egipto?', N'Faraones', N'Césares', N'Zares', N'Sultanes', N'historia', 1, N'Sistema'),
(N'¿Qué país regaló la Estatua de la Libertad a Estados Unidos?', N'Francia', N'España', N'Reino Unido', N'Italia', N'historia', 1, N'Sistema'),
(N'¿Qué gran muro defensivo histórico recorre miles de kilómetros en China?', N'Gran Muralla China', N'Muro de Adriano', N'Muro de Berlín', N'Muralla de Ávila', N'historia', 1, N'Sistema'),
(N'¿Qué civilización precolombina construyó la ciudadela de Machu Picchu?', N'Imperio Inca', N'Imperio Azteca', N'Civilización Maya', N'Cultura Olmeca', N'historia', 1, N'Sistema'),
(N'¿Qué líder militar y emperador francés fue derrotado finalmente en Waterloo?', N'Napoleón Bonaparte', N'Luis XIV', N'Julio César', N'Carlos V', N'historia', 1, N'Sistema'),
(N'¿Cuál era el nombre del primer presidente de Estados Unidos?', N'George Washington', N'Abraham Lincoln', N'Thomas Jefferson', N'John F. Kennedy', N'historia', 1, N'Sistema'),
(N'¿Qué famoso invento de Johannes Gutenberg revolucionó la difusión de los libros en Europa?', N'La imprenta de tipos móviles', N'La máquina de vapor', N'El telégrafo', N'La brújula', N'historia', 1, N'Sistema'),
(N'¿En qué país nacieron los Juegos Olímpicos de la Antigüedad?', N'Grecia', N'Italia', N'Egipto', N'Turquía', N'historia', 1, N'Sistema'),
(N'¿Qué famoso caballo de madera usaron los griegos según la leyenda para entrar en una ciudad sitiada?', N'Caballo de Troya', N'Caballo de Esparta', N'Caballo de Atenas', N'Caballo de Tebas', N'historia', 1, N'Sistema'),
(N'¿Qué presidente argentino es recordado en el Día del Maestro por su impulso a la educación pública?', N'Domingo Faustino Sarmiento', N'Julio Argentino Roca', N'Hipólito Yrigoyen', N'Nicolás Avellaneda', N'historia', 1, N'Sistema'),
(N'¿Qué guerreros medievales de Japón eran conocidos por usar la espada katana?', N'Samuráis', N'Vikingos', N'Espartanos', N'Gladiadores', N'historia', 1, N'Sistema'),
(N'¿Qué reina del Antiguo Egipto es una de las gobernantes más famosas de la historia?', N'Cleopatra', N'Isabel la Católica', N'Victoria I', N'Catalina la Grande', N'historia', 1, N'Sistema'),
-- Dificultad 2 (11 nuevas; con 7 existentes tras rebalanceo = 18)
(N'¿En qué año terminó la Segunda Guerra Mundial?', N'1945', N'1939', N'1942', N'1950', N'historia', 2, N'Sistema'),
(N'¿Qué ciudad italiana quedó sepultada por la erupción del volcán Vesubio en el año 79 d. C.?', N'Pompeya', N'Venecia', N'Florencia', N'Nápoles', N'historia', 2, N'Sistema'),
(N'¿Qué líder sudafricano luchó contra el apartheid y fue presidente de su país en 1994?', N'Nelson Mandela', N'Desmond Tutu', N'Mahatma Gandhi', N'Martin Luther King', N'historia', 2, N'Sistema'),
(N'¿Quién fue el primer ser humano en viajar al espacio exterior en 1961?', N'Yuri Gagarin', N'Neil Armstrong', N'Buzz Aldrin', N'John Glenn', N'historia', 2, N'Sistema'),
(N'¿Qué líder pacifista impulsó la independencia de la India mediante la no violencia?', N'Mahatma Gandhi', N'Jawaharlal Nehru', N'Dalái Lama', N'Confucio', N'historia', 2, N'Sistema'),
(N'¿Qué imperio precolombino tuvo como capital la ciudad de Tenochtitlán?', N'Imperio Azteca', N'Imperio Inca', N'Civilización Maya', N'Cultura Chavín', N'historia', 2, N'Sistema'),
(N'¿En qué ciudad se sancionó la Constitución Nacional Argentina de 1853?', N'Santa Fe', N'Buenos Aires', N'Córdoba', N'Tucumán', N'historia', 2, N'Sistema'),
(N'¿Qué expedición europea completó por primera vez la vuelta al mundo en 1522?', N'Expedición de Magallanes y Elcano', N'Expedición de Colón', N'Expedición de Vasco da Gama', N'Expedición de Américo Vespucio', N'historia', 2, N'Sistema'),
(N'¿Qué revolución del siglo XVIII transformó la producción con máquinas de vapor y fábricas en Gran Bretaña?', N'Revolución Industrial', N'Revolución Gloriosa', N'Revolución Francesa', N'Revolución Rusa', N'historia', 2, N'Sistema'),
(N'¿Qué conflicto bélico de 1982 enfrentó a Argentina y el Reino Unido en el Atlántico Sur?', N'Guerra de Malvinas', N'Guerra de la Triple Alianza', N'Guerra del Pacífico', N'Guerra del Chaco', N'historia', 2, N'Sistema'),
(N'¿Qué rey macedonio construyó uno de los mayores imperios de la Antigüedad hasta la India?', N'Alejandro Magno', N'Julio César', N'Darío III', N'Leónidas I', N'historia', 2, N'Sistema'),
-- Dificultad 3 (7 nuevas; con 5 existentes = 12)
(N'¿Qué código legal babilónico del siglo XVIII a. C. es uno de los conjuntos de leyes escritas más antiguos conservados?', N'Código de Hammurabi', N'Ley de las Doce Tablas', N'Código de Justiniano', N'Edicto de Milán', N'historia', 3, N'Sistema'),
(N'¿Qué tratado de 1648 puso fin a la Guerra de los Treinta Años en Europa?', N'Paz de Westfalia', N'Tratado de Utrecht', N'Paz de Augsburgo', N'Tratado de Versalles', N'historia', 3, N'Sistema'),
(N'¿Qué batalla de 1852 puso fin al gobierno de Juan Manuel de Rosas en Argentina?', N'Batalla de Caseros', N'Batalla de Pavón', N'Batalla de Cepeda', N'Batalla de Vuelta de Obligado', N'historia', 3, N'Sistema'),
(N'¿En qué año se produjo la caída de Constantinopla ante el Imperio Otomano?', N'1453', N'1492', N'1389', N'1517', N'historia', 3, N'Sistema'),
(N'¿Qué lingüista francés logró descifrar los jeroglíficos egipcios en 1822 gracias a la Piedra de Rosetta?', N'Jean-François Champollion', N'Howard Carter', N'Heinrich Schliemann', N'Thomas Young', N'historia', 3, N'Sistema'),
(N'¿Qué pacto firmado en 1831 entre Buenos Aires, Santa Fe y Entre Ríos sentó las bases de la Confederación Argentina?', N'Pacto Federal', N'Tratado del Pilar', N'Tratado del Cuadrilátero', N'Acuerdo de San Nicolás', N'historia', 3, N'Sistema'),
(N'¿Qué emperador romano legalizó el cristianismo mediante el Edicto de Milán en el año 313?', N'Constantino I', N'Teodosio I', N'Augusto', N'Diocleciano', N'historia', 3, N'Sistema');

-- ============================================================================
-- 2.2 CIENCIA (+33 nuevas: +14 dif. 1, +12 dif. 2, +7 dif. 3 -> 20 / 18 / 12)
-- ============================================================================
INSERT INTO @Tanda1 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1 (14 nuevas; con 6 existentes = 20)
(N'¿Cuál es la estrella más cercana a la Tierra?', N'El Sol', N'Próxima Centauri', N'Sirio', N'Estrella Polar', N'ciencia', 1, N'Sistema'),
(N'¿Cuál es el planeta más grande del sistema solar?', N'Júpiter', N'Saturno', N'Neptuno', N'Tierra', N'ciencia', 1, N'Sistema'),
(N'¿Qué planeta del sistema solar es famoso por sus grandes anillos visibles?', N'Saturno', N'Marte', N'Mercurio', N'Venus', N'ciencia', 1, N'Sistema'),
(N'¿A qué temperatura se congela el agua pura a nivel del mar en grados Celsius?', N'0 °C', N'10 °C', N'-10 °C', N'32 °C', N'ciencia', 1, N'Sistema'),
(N'¿Qué órganos del cuerpo humano permiten absorber el oxígeno del aire al respirar?', N'Los pulmones', N'Los riñones', N'El estómago', N'El hígado', N'ciencia', 1, N'Sistema'),
(N'¿Cuál es el mamífero más grande del planeta Tierra?', N'Ballena azul', N'Elefante africano', N'Jirafa', N'Tiburón ballena', N'ciencia', 1, N'Sistema'),
(N'¿Qué instrumento se utiliza para medir la temperatura corporal?', N'Termómetro', N'Barómetro', N'Anemómetro', N'Voltímetro', N'ciencia', 1, N'Sistema'),
(N'¿Qué gas necesitamos respirar los seres humanos para vivir?', N'Oxígeno', N'Helio', N'Argón', N'Metano', N'ciencia', 1, N'Sistema'),
(N'¿Qué fuerza natural hace que los objetos caigan hacia el suelo?', N'Gravedad', N'Magnetismo', N'Fricción', N'Electricidad', N'ciencia', 1, N'Sistema'),
(N'¿En qué estado de la materia se encuentra el hielo?', N'Sólido', N'Líquido', N'Gaseoso', N'Plasma', N'ciencia', 1, N'Sistema'),
(N'¿Qué sentido del cuerpo humano se asocia principalmente con los oídos?', N'Audición', N'Olfato', N'Gusto', N'Tacto', N'ciencia', 1, N'Sistema'),
(N'¿Qué tipo de animal es una rana?', N'Anfibio', N'Reptil', N'Mamífero', N'Ave', N'ciencia', 1, N'Sistema'),
(N'¿Qué parte de la planta absorbe principalmente el agua y los minerales del suelo?', N'La raíz', N'La flor', N'El pétalo', N'El fruto', N'ciencia', 1, N'Sistema'),
(N'¿Qué instrumento óptico permite observar objetos muy pequeños que no se ven a simple vista?', N'Microscopio', N'Telescopio', N'Periscopio', N'Estetoscopio', N'ciencia', 1, N'Sistema'),
-- Dificultad 2 (12 nuevas; con 6 existentes tras rebalanceo = 18)
(N'¿Cuál es el gas más abundante en la atmósfera terrestre?', N'Nitrógeno', N'Oxígeno', N'Dióxido de carbono', N'Hidrógeno', N'ciencia', 2, N'Sistema'),
(N'¿Cuál es el hueso más largo del cuerpo humano?', N'Fémur', N'Húmero', N'Tibia', N'Peroné', N'ciencia', 2, N'Sistema'),
(N'¿Qué científico formuló la teoría de la evolución por selección natural?', N'Charles Darwin', N'Gregor Mendel', N'Louis Pasteur', N'Alexander Fleming', N'ciencia', 2, N'Sistema'),
(N'¿Qué científico descubrió la penicilina en 1928?', N'Alexander Fleming', N'Louis Pasteur', N'Robert Koch', N'Edward Jenner', N'ciencia', 2, N'Sistema'),
(N'¿Cuál es el símbolo químico del sodio en la tabla periódica?', N'Na', N'So', N'S', N'Sd', N'ciencia', 2, N'Sistema'),
(N'¿Qué planeta del sistema solar es el más cercano al Sol?', N'Mercurio', N'Venus', N'Marte', N'Tierra', N'ciencia', 2, N'Sistema'),
(N'¿Cómo se llama el paso directo del estado sólido al estado gaseoso sin pasar por líquido?', N'Sublimación', N'Condensación', N'Evaporación', N'Fusión', N'ciencia', 2, N'Sistema'),
(N'¿Qué vitamina produce principalmente la piel humana al exponerse a la luz solar?', N'Vitamina D', N'Vitamina C', N'Vitamina K', N'Vitamina B12', N'ciencia', 2, N'Sistema'),
(N'¿Cuántos cromosomas tiene normalmente una célula somática humana?', N'46', N'23', N'48', N'32', N'ciencia', 2, N'Sistema'),
(N'¿Qué escala se utiliza habitualmente para medir la acidez o alcalinidad de una solución?', N'Escala de pH', N'Escala de Richter', N'Escala de Mohs', N'Escala Kelvin', N'ciencia', 2, N'Sistema'),
(N'¿Qué físico formuló la teoría de la relatividad?', N'Albert Einstein', N'Isaac Newton', N'Nikola Tesla', N'Galileo Galilei', N'ciencia', 2, N'Sistema'),
(N'¿Qué órgano del cuerpo humano produce la insulina?', N'Páncreas', N'Hígado', N'Bazo', N'Tiroides', N'ciencia', 2, N'Sistema'),
-- Dificultad 3 (7 nuevas; con 5 existentes = 12)
(N'¿Qué médico argentino ganó el Premio Nobel de Medicina en 1947 por descubrir el rol de la hipófisis en el metabolismo del azúcar?', N'Bernardo Houssay', N'César Milstein', N'René Favaloro', N'Salvador Mazza', N'ciencia', 3, N'Sistema'),
(N'¿Qué nombre recibe el punto de temperatura y presión en el que coexisten los estados sólido, líquido y gaseoso de una sustancia?', N'Punto triple', N'Punto crítico', N'Cero absoluto', N'Punto de rocío', N'ciencia', 3, N'Sistema'),
(N'¿Cuál es el único elemento no metálico que es líquido a 25 °C y presión atmosférica normal?', N'Bromo', N'Yodo', N'Cloro', N'Flúor', N'ciencia', 3, N'Sistema'),
(N'¿Cómo se denomina el proceso de división celular que reduce a la mitad el número de cromosomas para formar gametos?', N'Meiosis', N'Mitosis', N'Fisión binaria', N'Gemación', N'ciencia', 3, N'Sistema'),
(N'¿En qué unidad del Sistema Internacional se mide la capacitancia eléctrica?', N'Faradio', N'Henrio', N'Ohmio', N'Tesla', N'ciencia', 3, N'Sistema'),
(N'¿Qué astrónomo formuló las tres leyes que describen el movimiento elíptico de los planetas alrededor del Sol?', N'Johannes Kepler', N'Nicolás Copérnico', N'Tycho Brahe', N'Edwin Hubble', N'ciencia', 3, N'Sistema'),
(N'¿Qué constante física fundamental relaciona la energía de un fotón con su frecuencia?', N'Constante de Planck', N'Constante de Avogadro', N'Constante de Boltzmann', N'Constante de Coulomb', N'ciencia', 3, N'Sistema');

-- ============================================================================
-- 2.3 GEOGRAFIA (+33 nuevas: +13 dif. 1, +13 dif. 2, +7 dif. 3 -> 20 / 18 / 12)
-- ============================================================================
INSERT INTO @Tanda1 (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por) VALUES
-- Dificultad 1 (13 nuevas; con 7 existentes = 20)
(N'¿Cuál es la capital de Brasil?', N'Brasilia', N'Río de Janeiro', N'San Pablo', N'Salvador', N'geografia', 1, N'Sistema'),
(N'¿Cuál es la capital de Chile?', N'Santiago', N'Valparaíso', N'Concepción', N'Viña del Mar', N'geografia', 1, N'Sistema'),
(N'¿Cuál es la capital de España?', N'Madrid', N'Barcelona', N'Sevilla', N'Valencia', N'geografia', 1, N'Sistema'),
(N'¿Cuál es la capital de Francia?', N'París', N'Marsella', N'Lyon', N'Niza', N'geografia', 1, N'Sistema'),
(N'¿Cuál es la capital de Italia?', N'Roma', N'Milán', N'Venecia', N'Nápoles', N'geografia', 1, N'Sistema'),
(N'¿Qué país europeo tiene forma parecida a una bota en el mapa?', N'Italia', N'Grecia', N'Portugal', N'Croacia', N'geografia', 1, N'Sistema'),
(N'¿En qué continente se encuentra Japón?', N'Asia', N'Oceanía', N'Europa', N'América', N'geografia', 1, N'Sistema'),
(N'¿Qué océano baña las costas del este de Argentina?', N'Océano Atlántico', N'Océano Pacífico', N'Océano Índico', N'Océano Ártico', N'geografia', 1, N'Sistema'),
(N'¿Qué país limita con Argentina al oeste a lo largo de la cordillera de los Andes?', N'Chile', N'Brasil', N'Uruguay', N'Paraguay', N'geografia', 1, N'Sistema'),
(N'¿Cuál es la capital de Paraguay?', N'Asunción', N'Ciudad del Este', N'Encarnación', N'Luque', N'geografia', 1, N'Sistema'),
(N'¿En qué provincia argentina se encuentra la ciudad de Mar del Plata?', N'Buenos Aires', N'Santa Fe', N'Entre Ríos', N'Chubut', N'geografia', 1, N'Sistema'),
(N'¿Cuál es el continente más frío del planeta, ubicado en el extremo sur?', N'Antártida', N'Europa', N'Oceanía', N'Asia', N'geografia', 1, N'Sistema'),
(N'¿Cuál es la capital de México?', N'Ciudad de México', N'Guadalajara', N'Monterrey', N'Cancún', N'geografia', 1, N'Sistema'),
-- Dificultad 2 (13 nuevas; con 5 existentes = 18)
(N'¿Cuál es la capital de Canadá?', N'Ottawa', N'Toronto', N'Montreal', N'Vancouver', N'geografia', 2, N'Sistema'),
(N'¿Cuál es la capital de la provincia argentina de Santa Cruz?', N'Río Gallegos', N'El Calafate', N'Caleta Olivia', N'Puerto Deseado', N'geografia', 2, N'Sistema'),
(N'¿Qué país africano es recorrido de sur a norte por el río Nilo antes de desembocar en el Mediterráneo?', N'Egipto', N'Marruecos', N'Sudáfrica', N'Argelia', N'geografia', 2, N'Sistema'),
(N'¿En qué cordillera de Asia se encuentra el monte Everest?', N'Himalaya', N'Cáucaso', N'Urales', N'Karakórum', N'geografia', 2, N'Sistema'),
(N'¿Qué canal artificial conecta el océano Atlántico con el océano Pacífico en América Central?', N'Canal de Panamá', N'Canal de Suez', N'Canal de Kiel', N'Canal de Corinto', N'geografia', 2, N'Sistema'),
(N'¿Qué línea imaginaria divide a la Tierra en hemisferio norte y hemisferio sur?', N'Línea del ecuador', N'Meridiano de Greenwich', N'Trópico de Capricornio', N'Trópico de Cáncer', N'geografia', 2, N'Sistema'),
(N'¿Cuál es la provincia más austral de la República Argentina?', N'Tierra del Fuego, Antártida e Islas del Atlántico Sur', N'Santa Cruz', N'Chubut', N'Río Negro', N'geografia', 2, N'Sistema'),
(N'¿En qué país se encuentra el desierto de Atacama, uno de los más áridos del mundo?', N'Chile', N'Colombia', N'Paraguay', N'Ecuador', N'geografia', 2, N'Sistema'),
(N'¿Cuál es la capital de Turquía?', N'Ankara', N'Estambul', N'Esmirna', N'Antalya', N'geografia', 2, N'Sistema'),
(N'¿Qué isla de gran tamaño ubicada en el Atlántico Norte pertenece políticamente al Reino de Dinamarca?', N'Groenlandia', N'Islandia', N'Irlanda', N'Madagascar', N'geografia', 2, N'Sistema'),
(N'¿En qué provincia argentina se encuentra el Glaciar Perito Moreno?', N'Santa Cruz', N'Chubut', N'Neuquén', N'Tierra del Fuego', N'geografia', 2, N'Sistema'),
(N'¿Qué mar interior separa a Europa del norte de África?', N'Mar Mediterráneo', N'Mar Báltico', N'Mar Rojo', N'Mar Negro', N'geografia', 2, N'Sistema'),
(N'¿Cuál es la capital de la provincia argentina de Misiones?', N'Posadas', N'Puerto Iguazú', N'Oberá', N'Eldorado', N'geografia', 2, N'Sistema'),
-- Dificultad 3 (7 nuevas; con 5 existentes = 12)
(N'¿Qué dos países de América del Sur no tienen salida directa al mar?', N'Bolivia y Paraguay', N'Bolivia y Ecuador', N'Paraguay y Uruguay', N'Colombia y Paraguay', N'geografia', 3, N'Sistema'),
(N'¿Cuál es el lago de agua dulce más profundo del mundo, ubicado en Siberia?', N'Lago Baikal', N'Lago Tanganica', N'Lago Superior', N'Lago Victoria', N'geografia', 3, N'Sistema'),
(N'¿Qué estrecho conecta el golfo Pérsico con el golfo de Omán?', N'Estrecho de Ormuz', N'Estrecho de Malaca', N'Estrecho de Bab el-Mandeb', N'Estrecho del Bósforo', N'geografia', 3, N'Sistema'),
(N'¿Cuál es la capital de Nueva Zelanda?', N'Wellington', N'Auckland', N'Christchurch', N'Queenstown', N'geografia', 3, N'Sistema'),
(N'¿Cuál es la capital de la provincia argentina de Chubut?', N'Rawson', N'Trelew', N'Comodoro Rivadavia', N'Puerto Madryn', N'geografia', 3, N'Sistema'),
(N'¿Cuál es el río más largo de Europa?', N'Volga', N'Danubio', N'Rin', N'Dniéper', N'geografia', 3, N'Sistema'),
(N'¿Cuál es la capital de Marruecos?', N'Rabat', N'Casablanca', N'Marrakech', N'Fez', N'geografia', 3, N'Sistema');

-- Insercion idempotente verificando por enunciado
INSERT INTO dbo.preguntas
    (enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por)
SELECT s.enunciado, s.respuesta_correcta, s.inc1, s.inc2, s.inc3, s.categoria, s.dificultad, s.creada_por
FROM @Tanda1 s
WHERE NOT EXISTS (
    SELECT 1
    FROM dbo.preguntas p
    WHERE p.enunciado = s.enunciado
);
GO

-- ============================================================================
-- 3. VERIFICACION DE DISTRIBUCION REAL EN SSMS
-- ============================================================================
SELECT
    categoria,
    dificultad,
    COUNT(*) AS cantidad
FROM dbo.preguntas
GROUP BY categoria, dificultad
ORDER BY categoria, dificultad;
GO
