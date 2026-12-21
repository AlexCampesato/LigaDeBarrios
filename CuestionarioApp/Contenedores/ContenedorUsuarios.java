package Contenedores;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import Modelos.Rol;
import Modelos.Usuario;
import Repositorios.RepositorioUsuarios;

public class ContenedorUsuarios implements RepositorioUsuarios {

    private final Map<String, Usuario> usuariosPorClave = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private int siguienteId = 1;

    @Override
    public Usuario crear(String username, String passwordHash, Rol rol) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("El username no puede estar vacio.");
        }
        String limpio = username.trim();
        String clave = limpio.toLowerCase(Locale.ROOT);

        lock.writeLock().lock();
        try {
            if (usuariosPorClave.containsKey(clave)) {
                throw new IllegalArgumentException("El nombre de usuario ya existe: " + limpio);
            }
            Usuario nuevo = new Usuario(siguienteId, limpio, passwordHash, rol);
            usuariosPorClave.put(clave, nuevo);
            siguienteId++;
            return nuevo;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Usuario buscarPorUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        String clave = username.trim().toLowerCase(Locale.ROOT);
        lock.readLock().lock();
        try {
            return usuariosPorClave.get(clave);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public boolean existeUsername(String username) {
        return buscarPorUsername(username) != null;
    }
}
