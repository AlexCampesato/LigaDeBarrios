package Repositorios;

import java.util.List;

import Modelos.ProgresoCategoria;
import Modelos.ProgresoCategoria.ResultadoActualizacion;

public interface RepositorioProgresoCategorias {

    ProgresoCategoria obtenerProgreso(int usuarioId, String categoria);

    List<ProgresoCategoria> listarProgresoUsuario(int usuarioId);

    ResultadoActualizacion sumarAciertos(int usuarioId, String categoria, int aciertosNuevos);
}
