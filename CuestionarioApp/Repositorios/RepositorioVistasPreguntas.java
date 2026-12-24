package Repositorios;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import Modelos.VistaPregunta;
import Modelos.VistaPregunta.ResultadoPregunta;

public interface RepositorioVistasPreguntas {

    /**
     * Devuelve en un solo round-trip el mapa (preguntaId -> VistaPregunta) del usuario.
     * Si categoriaOpcional es null o vacia, devuelve todas las vistas del usuario.
     */
    Map<Integer, VistaPregunta> obtenerVistasUsuario(int usuarioId, String categoriaOpcional);

    /**
     * Registra en lote (una sola transaccion / conexion del pool) las preguntas vistas en una partida.
     */
    void registrarVistasLote(int usuarioId, List<ResultadoPregunta> resultados, Instant momento);
}
