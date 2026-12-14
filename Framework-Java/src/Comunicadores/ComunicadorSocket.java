package Comunicadores;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import Interfaces.Comunicador;

public class ComunicadorSocket implements Comunicador, AutoCloseable {
    private final Socket socket;
    private final InputStream inputStream;
    private final OutputStream outputStream;

    public ComunicadorSocket(Socket socket) throws IOException {
        this.socket = socket;
        this.inputStream = socket.getInputStream();
        this.outputStream = socket.getOutputStream();
    }

    @Override
    public void Envia(String mensaje) {
        try {
            // Convertimos el texto a bytes crudos y agregamos salto de linea (\r\n)
            byte[] datos = (mensaje + "\r\n").getBytes(StandardCharsets.UTF_8);
            outputStream.write(datos);
            outputStream.flush();
        } catch (IOException e) {
            System.out.println("Error al enviar: " + e.getMessage());
        }
    }

    @Override
    public String Recibe() {
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            int byteLeido;

            // Leemos byte por byte directamente del InputStream del socket
            while ((byteLeido = inputStream.read()) != -1) {
                if (byteLeido == '\n') {
                    break; // Fin del mensaje
                }
                if (byteLeido != '\r') {
                    buffer.write(byteLeido);
                }
            }

            // Si read() devolvio -1 sin haber leido ningun byte, el cliente cerro el socket
            if (byteLeido == -1 && buffer.size() == 0) {
                return null;
            }

            return buffer.toString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    @Override
    public void close() throws IOException {
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }
}
