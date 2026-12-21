package Seguridad;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.Arrays;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

import Configuracion.ConfiguracionServidor;

public final class TlsConfigFactory {

    private TlsConfigFactory() {
    }

    public static SSLContext crearSSLContext(ConfiguracionServidor config) {
        if (config == null || !config.isTlsEnabled()) {
            throw new IllegalArgumentException("Se requiere una ConfiguracionServidor con TLS habilitado.");
        }
        return crearSSLContext(Path.of(config.getTlsKeystorePath()), config.getTlsKeystorePassword());
    }

    public static SSLContext crearSSLContext(Path keystorePath, String keystorePassword) {
        if (keystorePath == null || !Files.isRegularFile(keystorePath)) {
            throw new IllegalStateException(
                    "No se encontro el archivo KeyStore PKCS12 en: "
                            + (keystorePath != null ? keystorePath.toAbsolutePath() : "null")
                            + ". Genere uno con CuestionarioApp/scripts/generar_certificado_dev.ps1.");
        }
        if (keystorePassword == null || keystorePassword.isEmpty()) {
            throw new IllegalArgumentException("La contrasena del KeyStore PKCS12 no puede estar vacia.");
        }

        char[] passwordChars = keystorePassword.toCharArray();
        try (InputStream in = Files.newInputStream(keystorePath)) {
            KeyStore ks = KeyStore.getInstance("PKCS12");
            ks.load(in, passwordChars);

            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, passwordChars);

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(kmf.getKeyManagers(), null, null);
            return sslContext;
        } catch (IOException | GeneralSecurityException e) {
            throw new IllegalStateException(
                    "No se pudo inicializar el contexto TLS con el KeyStore " + keystorePath + ": " + e.getMessage(), e);
        } finally {
            Arrays.fill(passwordChars, '\0');
        }
    }
}
