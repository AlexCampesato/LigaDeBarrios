package Seguridad;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 120_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final String SEPARADOR = "$";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    public static String hash(String passwordPlano) {
        if (passwordPlano == null || passwordPlano.isEmpty()) {
            throw new IllegalArgumentException("La contrasena no puede estar vacia.");
        }

        byte[] salt = new byte[SALT_BYTES];
        SECURE_RANDOM.nextBytes(salt);

        char[] chars = passwordPlano.toCharArray();
        try {
            byte[] derived = derivarClave(chars, salt);
            String saltB64 = Base64.getEncoder().encodeToString(salt);
            String hashB64 = Base64.getEncoder().encodeToString(derived);
            return saltB64 + SEPARADOR + hashB64;
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    public static boolean verificar(String passwordPlano, String storedHash) {
        if (passwordPlano == null || passwordPlano.isEmpty() || storedHash == null || storedHash.isEmpty()) {
            return false;
        }

        int idx = storedHash.indexOf(SEPARADOR);
        if (idx <= 0 || idx >= storedHash.length() - 1 || storedHash.indexOf(SEPARADOR, idx + 1) != -1) {
            return false;
        }

        byte[] salt;
        byte[] hashEsperado;
        try {
            salt = Base64.getDecoder().decode(storedHash.substring(0, idx));
            hashEsperado = Base64.getDecoder().decode(storedHash.substring(idx + 1));
        } catch (IllegalArgumentException e) {
            return false;
        }

        if (salt.length != SALT_BYTES || hashEsperado.length != (HASH_BITS / 8)) {
            return false;
        }

        char[] chars = passwordPlano.toCharArray();
        try {
            byte[] hashCalculado = derivarClave(chars, salt);
            return MessageDigest.isEqual(hashCalculado, hashEsperado);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    private static byte[] derivarClave(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERACIONES, HASH_BITS);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITMO);
            return skf.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Error criptografico al procesar contrasena.", e);
        } finally {
            spec.clearPassword();
        }
    }
}
