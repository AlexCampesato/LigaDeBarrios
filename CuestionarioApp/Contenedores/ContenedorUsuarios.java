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

    @Override
    public void asignarBarrio(int usuarioId, int barrioId) {
        if (barrioId < 1) {
            throw new IllegalArgumentException("El barrioId debe ser positivo.");
        }
        lock.writeLock().lock();
        try {
            for (Map.Entry<String, Usuario> entry : usuariosPorClave.entrySet()) {
                Usuario actual = entry.getValue();
                if (actual.getId() == usuarioId) {
                    if (actual.getBarrioId() != null) {
                        throw new IllegalStateException("Tu cuenta ya tiene un barrio asignado y no se puede cambiar.");
                    }
                    entry.setValue(actual.conBarrioId(barrioId));
                    return;
                }
            }
            throw new IllegalArgumentException("Usuario no encontrado: #" + usuarioId);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public void actualizarPerfil(int usuarioId, String nombreVisible, String avatar) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        String nv = Usuario.normalizarNombreVisible(nombreVisible);
        String av = (avatar == null || avatar.trim().isEmpty())
                ? Usuario.AVATAR_DEFECTO
                : avatar.trim().toLowerCase(Locale.ROOT);
        if (!Usuario.esAvatarValido(av)) {
            throw new IllegalArgumentException("Avatar invalido: " + avatar);
        }

        lock.writeLock().lock();
        try {
            for (Map.Entry<String, Usuario> entry : usuariosPorClave.entrySet()) {
                Usuario actual = entry.getValue();
                if (actual.getId() == usuarioId) {
                    entry.setValue(actual.conPerfil(nv, av));
                    return;
                }
            }
            throw new IllegalArgumentException("Usuario no encontrado: #" + usuarioId);
        } finally {
            lock.writeLock().unlock();
        }
    }
}
