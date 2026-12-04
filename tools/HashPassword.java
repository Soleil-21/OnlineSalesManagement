import java.io.Console;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Run: java tools/HashPassword.java (in a real terminal). */
class HashPassword {
    public static void main(String[] args) throws Exception {
        Console console = System.console();
        if (console == null) throw new IllegalStateException("Run in a terminal with password input support");
        char[] password = console.readPassword("New password (minimum 12 characters): ");
        if (password == null) return;
        PBEKeySpec spec = null;
        byte[] hash = null;
        try {
            if (password.length < 12 || password.length > 1024) throw new IllegalArgumentException("Invalid length");
            byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
            spec = new PBEKeySpec(password, salt, 600000, 256);
            hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            System.out.println("pbkdf2_sha256$600000$" + Base64.getEncoder().encodeToString(salt) + "$" + Base64.getEncoder().encodeToString(hash));
        } finally { Arrays.fill(password, '\0'); if (spec != null) spec.clearPassword(); if (hash != null) Arrays.fill(hash, (byte) 0); }
    }
}
