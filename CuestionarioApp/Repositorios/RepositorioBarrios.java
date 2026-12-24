package Repositorios;

import java.util.List;

import Modelos.Barrio;

public interface RepositorioBarrios {

    List<Barrio> listarTodos();

    List<Barrio> buscarPorNombre(String consulta);

    Barrio buscarPorId(int id);
}
