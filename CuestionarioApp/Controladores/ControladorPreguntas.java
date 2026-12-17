package Controladores;

import java.util.List;

import Contenedores.ContenedorPreguntas;
import Modelos.Pregunta;
import Parser.Mensaje;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorString;

public class ControladorPreguntas extends Controlador {

    private final ContenedorPreguntas contenedor;

    public ControladorPreguntas(ServiceLocator sl) {
        super(sl);
        this.contenedor = (ContenedorPreguntas) getServiceLocator().obtener("preguntas");
    }

    @Override
    public String ProcesarMensaje(Mensaje mensajee, Contexto contexto) {
        switch (mensajee.getAccion()) {
            case "alta": {
                String enunciado = ValidadorString.from(mensajee.getParametro("enunciado"))
                        .validarLongitud(3, 200).obtenerValor();
                String correcta = ValidadorString.from(mensajee.getParametro("correcta"))
                        .validarLongitud(1, 100).obtenerValor();

                String[] incorrectas = new String[3];
                incorrectas[0] = ValidadorString.from(mensajee.getParametro("inc1")).validarLongitud(1, 100).obtenerValor();
                incorrectas[1] = ValidadorString.from(mensajee.getParametro("inc2")).validarLongitud(1, 100).obtenerValor();
                incorrectas[2] = ValidadorString.from(mensajee.getParametro("inc3")).validarLongitud(1, 100).obtenerValor();

                String categoria = ValidadorString.from(mensajee.getParametro("categoria"))
                        .validarLongitud(2, 30).obtenerValor();
                boolean dificultad = Boolean.parseBoolean(mensajee.getParametro("dificultad"));
                String creadaPor = contexto.getNombreCliente();

                Pregunta creada = contenedor.agregarPregunta(
                        enunciado, correcta, creadaPor, incorrectas, categoria, dificultad
                );
                return "Pregunta #" + creada.getId() + " creada por " + creadaPor;
            }
            case "listar": {
                List<Pregunta> preguntasL = contenedor.listarPreguntas();
                if (preguntasL.isEmpty()) {
                    return "No hay preguntas en la lista.";
                }
                StringBuilder sb = new StringBuilder();
                for (Pregunta p : preguntasL) {
                    sb.append(p.toString()).append("\n");
                }
                return sb.toString();
            }
            default:
                return "Acción no reconocida. Opciones: alta, listar";
        }
    }
}