package Controladores;

import java.util.List;
import java.util.Locale;

import Infraestructura.AppLogger;
import Modelos.Pregunta;
import Modelos.SesionUsuario;
import Parser.Mensaje;
import Repositorios.RepositorioPreguntas;
import Seguridad.Autorizador;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorException;
import validador.ValidadorInt;
import validador.ValidadorString;

public class ControladorPreguntas extends Controlador {

    private final RepositorioPreguntas contenedor;

    public ControladorPreguntas(ServiceLocator sl) {
        super(sl);
        this.contenedor = getServiceLocator().obtener("preguntas", RepositorioPreguntas.class);
    }

    @Override
    public String ProcesarMensaje(Mensaje mensajee, Contexto contexto) {
        // Toda administracion del banco de preguntas requiere rol ADMIN verificado en servidor
        SesionUsuario admin = Autorizador.requerirAdmin(contexto);

        switch (mensajee.getAccion()) {
            case "alta": {
                String enunciado = validarEnunciado(mensajee);
                String correcta = validarOpcion(mensajee, "correcta");
                String[] incorrectas = validarIncorrectas(mensajee);
                String categoria = validarCategoria(mensajee);
                int dificultad = parsearDificultad(mensajee.getParametro("dificultad"));
                String creadaPor = admin.getUsername();

                Pregunta creada = contenedor.agregarPregunta(
                        enunciado, correcta, creadaPor, incorrectas, categoria, dificultad);
                AppLogger.info("ControladorPreguntas.alta", creadaPor, contexto.getIpCliente(),
                        "Pregunta #" + creada.getId() + " creada (categoria=" + creada.getCategoria()
                                + ", dif=" + creada.getDificultad() + ")");
                return "Pregunta #" + creada.getId() + " creada por " + creadaPor;
            }
            case "editar": {
                int id = ValidadorInt.from(mensajee.getParametro("id"))
                        .validarFormato()
                        .validarRango(1, Integer.MAX_VALUE)
                        .obtenerValor();
                String enunciado = validarEnunciado(mensajee);
                String correcta = validarOpcion(mensajee, "correcta");
                String[] incorrectas = validarIncorrectas(mensajee);
                String categoria = validarCategoria(mensajee);
                int dificultad = parsearDificultad(mensajee.getParametro("dificultad"));

                Pregunta editada = contenedor.editarPregunta(
                        id, enunciado, correcta, incorrectas, categoria, dificultad);
                AppLogger.info("ControladorPreguntas.editar", admin.getUsername(), contexto.getIpCliente(),
                        "Pregunta #" + editada.getId() + " actualizada (categoria=" + editada.getCategoria()
                                + ", dif=" + editada.getDificultad() + ")");
                return "Pregunta #" + editada.getId() + " actualizada por " + admin.getUsername();
            }
            case "borrar":
            case "eliminar": {
                int id = ValidadorInt.from(mensajee.getParametro("id"))
                        .validarFormato()
                        .validarRango(1, Integer.MAX_VALUE)
                        .obtenerValor();
                boolean eliminada = contenedor.eliminarPregunta(id);
                if (!eliminada) {
                    throw new ValidadorException("No existe la pregunta #" + id + ".");
                }
                AppLogger.info("ControladorPreguntas.borrar", admin.getUsername(), contexto.getIpCliente(),
                        "Pregunta #" + id + " eliminada");
                return "Pregunta #" + id + " eliminada por " + admin.getUsername();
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
                return "Acción no reconocida. Opciones: alta, editar, borrar, listar";
        }
    }

    private String validarEnunciado(Mensaje mensajee) {
        return ValidadorString.from(mensajee.getParametro("enunciado"))
                .validarLongitud(3, 200)
                .obtenerValor();
    }

    private String validarOpcion(Mensaje mensajee, String clave) {
        return ValidadorString.from(mensajee.getParametro(clave))
                .validarLongitud(1, 100)
                .obtenerValor();
    }

    private String[] validarIncorrectas(Mensaje mensajee) {
        return new String[] {
                validarOpcion(mensajee, "inc1"),
                validarOpcion(mensajee, "inc2"),
                validarOpcion(mensajee, "inc3")
        };
    }

    private String validarCategoria(Mensaje mensajee) {
        return ValidadorString.from(mensajee.getParametro("categoria"))
                .validarLongitud(2, 30)
                .validar(
                        c -> Pregunta.getCategorias().contains(c.toLowerCase(Locale.ROOT)),
                        "Categoria invalida. Use: " + Pregunta.getCategorias())
                .obtenerValor();
    }

    private int parsearDificultad(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return Pregunta.DIFICULTAD_DEFECTO;
        }
        String limpio = valor.trim().toLowerCase(Locale.ROOT);
        if ("false".equals(limpio) || "1".equals(limpio)) {
            return 1;
        }
        if ("2".equals(limpio)) {
            return 2;
        }
        if ("true".equals(limpio) || "3".equals(limpio)) {
            return 3;
        }
        throw new ValidadorException("El parametro 'dificultad' debe ser '1', '2', '3', 'true' o 'false'.");
    }
}
