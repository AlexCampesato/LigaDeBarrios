package Comunicadores;
import Interfaces.Comunicador;
import java.net.Socket;
import java.io.BufferedReader ;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.InputStreamReader;


public class ComunicadorSocket implements Comunicador{

	PrintWriter salida;
	BufferedReader entrada;
	Socket so;
	 
    public ComunicadorSocket(Socket so)throws IOException {
		this.so = so;
		entrada = new BufferedReader(new InputStreamReader(so.getInputStream()));
		salida= new PrintWriter(so.getOutputStream(), true);
	}
	
	@Override
	public void Envia(String mensaje) {
		salida.print(mensaje);
	}

	@Override
	public String Recibe() {
		
		try {
			return entrada.readLine();
		} catch (IOException e) {
			System.out.println("error");
			return null;
		}
	}

}
//alexis ver que queda 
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
            // Convertimos el texto a bytes crudos y agregamos salto de línea (\r\n)
            // Convertimos el texto a bytes crudos  	
            byte[] datos = (mensaje + "\r\n").getBytes(StandardCharsets.UTF_8);
            outputStream.write(datos);
            outputStream.flush();
@@ -40,27 +40,27 @@
            // Leemos byte por byte directamente del InputStream del socket
            while ((byteLeido = inputStream.read()) != -1) {
                if (byteLeido == '\n') {
                    break; // Fin del mensaje
                    break; 
                }
                if (byteLeido != '\r') {
                    buffer.write(byteLeido);
                }
            }

            // Si read() devolvió -1 sin haber leído ningún byte, el cliente cerró el socket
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

