package Repositorios;

import Modelos.Rol;
import Modelos.Usuario;

public interface RepositorioUsuarios {

    Usuario crear(String username, String passwordHash, Rol rol);

    Usuario buscarPorUsername(String username);

    boolean existeUsername(String username);
}
