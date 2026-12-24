package Repositorios;

import Modelos.Rol;
import Modelos.Usuario;

public interface RepositorioUsuarios {

    Usuario crear(String username, String passwordHash, Rol rol);

    Usuario buscarPorUsername(String username);

    boolean existeUsername(String username);

    void asignarBarrio(int usuarioId, int barrioId);

    void actualizarPerfil(int usuarioId, String nombreVisible, String avatar);
}
