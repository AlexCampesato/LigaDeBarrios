package Controladores;

import java.util.List;
import java.util.Locale;

import Modelos.Pregunta;
import Parser.Mensaje;
import Repositorios.RepositorioPreguntas;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorException;
import validador.ValidadorString;

public class ControladorPreguntas extends Controlador {

    private final RepositorioPreguntas contenedor;

    public ControladorPreguntas(ServiceLocator sl) {
        super(sl);
        this.contenedor = getServiceLocator().obtener("preguntas", RepositorioPreguntas.class);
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
                incorrectas[0] = ValidadorString.from(mensajee.getParametro("inc1"))
                        .validarLongitud(1, 100).obtenerValor();
                incorrectas[1] = ValidadorString.from(mensajee.getParametro("inc2"))
                        .validarLongitud(1, 100).obtenerValor();
                incorrectas[2] = ValidadorString.from(mensajee.getParametro("inc3"))
                        .validarLongitud(1, 100).obtenerValor();

                String categoria = ValidadorString.from(mensajee.getParametro("categoria"))
                        .validarLongitud(2, 30)
                        .validar(
                                c -> Pregunta.getCategorias().contains(c.toLowerCase(Locale.ROOT)),
                                "Categoria invalida. Use: " + Pregunta.getCategorias())
                        .obtenerValor();

                boolean dificultad = parsearDificultad(mensajee.getParametro("dificultad"));
                String creadaPor = ValidadorString.from(contexto.getNombreCliente())
                        .validarLongitud(2, 40).obtenerValor();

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

    private boolean parsearDificultad(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return false;
        }
        String limpio = valor.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(limpio)) {
            return true;
        }
        if ("false".equals(limpio)) {
            return false;
        }
        throw new ValidadorException("El parametro 'dificultad' debe ser 'true' o 'false'.");
    }
}
