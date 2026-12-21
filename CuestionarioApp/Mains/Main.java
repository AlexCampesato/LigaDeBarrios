package Mains;

import App.OchurusApp;
import Builder.BuilderApp;
import Builder.BuilderServiceLocator;
import Contenedores.ContenedorHistorial;
import Contenedores.ContenedorPreguntas;
import Controladores.ControladorJuego;
import Controladores.ControladorPreguntas;
import Controladores.ControladorReportes;
import Parser.AutoDetectParser;
import Servicios.ServiceLocator;

public class Main {
    public static void main(String[] args) {

        // Servicios compartidos, se crean una sola vez
        ServiceLocator sl = new BuilderServiceLocator()
                .agregar("historial", new ContenedorHistorial())
                .agregar("preguntas", new ContenedorPreguntas())
                .build();

        // Preguntas iniciales de prueba
        ContenedorPreguntas preguntas = sl.obtener("preguntas", ContenedorPreguntas.class);
        preguntas.agregarPregunta("¿Qué año es?", "2026", "Natali", new String[]{"2022", "2020", "2019"}, "historia", false);
        preguntas.agregarPregunta("¿Cuál es el símbolo del agua?", "H2O", "Sistema", new String[]{"CO2", "O2", "NaCl"}, "ciencia", false);
        preguntas.agregarPregunta("¿Cuántos jugadores tiene un equipo de fútbol?", "11", "Sistema", new String[]{"9", "10", "12"}, "deporte", false);
        preguntas.agregarPregunta("¿Capital de Argentina?", "Buenos Aires", "Sistema", new String[]{"Córdoba", "Rosario", "Mendoza"}, "geografia", false);
        preguntas.agregarPregunta("¿Quién pintó la Mona Lisa?", "Leonardo da Vinci", "Sistema", new String[]{"Picasso", "Van Gogh", "Dalí"}, "arte", false);

        OchurusApp app = new BuilderApp()
                .controlador("pregunta", () -> new ControladorPreguntas(sl))
                .controlador("juego", () -> new ControladorJuego(sl))
                .controlador("reporte", () -> new ControladorReportes(sl))
                .setParser(new AutoDetectParser())
                .usarSockets()
                .setPuerto(8080)
                .setMaxClientes(50)
                .setColaEspera(20)
                .setTimeoutClienteMs(300_000)
                .build();

        Runtime.getRuntime().addShutdownHook(new Thread(app::detener, "ochurus-shutdown"));
        app.run();
    }
}
