package Comunicadores;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

import Interfaces.Comunicador;

public class ComunicadorSocket implements Comunicador, AutoCloseable {

    public static final int MAX_BYTES_MENSAJE = 16 * 1024;

    public static class TimeoutException extends RuntimeException {
        public TimeoutException(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }

    public static class MensajeMuyLargoException extends RuntimeException {
        public MensajeMuyLargoException(String mensaje) {
            super(mensaje);
        }
    }

    public static class ConexionCerradaException extends RuntimeException {
        public ConexionCerradaException(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }

    private final Socket socket;
    private final InputStream inputStream;
    private final OutputStream outputStream;

    public ComunicadorSocket(Socket socket) throws IOException {
        if (socket == null) {
            throw new IllegalArgumentException("El socket no puede ser null.");
        }
        this.socket = socket;
        this.inputStream = new BufferedInputStream(socket.getInputStream());
        this.outputStream = socket.getOutputStream();
    }

    @Override
    public void Envia(String mensaje) {
        try {
            String seguro = mensaje != null ? mensaje : "";
            byte[] datos = (seguro + "\r\n").getBytes(StandardCharsets.UTF_8);
            outputStream.write(datos);
            outputStream.flush();
        } catch (IOException e) {
            throw new ConexionCerradaException("Error al enviar al cliente: " + e.getMessage(), e);
        }
    }

    @Override
    public String Recibe() {
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            int byteLeido;

            while ((byteLeido = inputStream.read()) != -1) {
                if (byteLeido == '\n') {
                    break;
                }
                if (byteLeido != '\r') {
                    if (buffer.size() >= MAX_BYTES_MENSAJE) {
                        throw new MensajeMuyLargoException(
                                "El mensaje supera el limite maximo de " + MAX_BYTES_MENSAJE + " bytes.");
                    }
                    buffer.write(byteLeido);
                }
            }

            if (byteLeido == -1 && buffer.size() == 0) {
                return null;
            }

            return buffer.toString(StandardCharsets.UTF_8);
        } catch (SocketTimeoutException e) {
            throw new TimeoutException("Tiempo de inactividad excedido.", e);
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public String obtenerIpRemota() {
        if (socket.getInetAddress() == null) {
            return "desconocida";
        }
        return socket.getInetAddress().getHostAddress();
    }

    @Override
    public void close() throws IOException {
        if (!socket.isClosed()) {
            socket.close();
        }
    }
}
