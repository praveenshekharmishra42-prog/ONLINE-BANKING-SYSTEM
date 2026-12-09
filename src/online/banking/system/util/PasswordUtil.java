package online.banking.system.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Password hashing using PBKDF2-HMAC-SHA256.
 * Format: PBKDF2$iterations$hex-encoded-hash. Each account has a random salt
 * stored separately in the users.salt column.
 */
public final class PasswordUtil {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 310_000;
    private static final int KEY_BITS = 256;

    private PasswordUtil() {}

    public static String generateSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return HexFormat.of().formatHex(salt);
    }

    public static String hash(String password, String salt) {
        return "PBKDF2$" + ITERATIONS + "$" + derive(password, salt, ITERATIONS);
    }

    public static boolean verify(String password, String salt, String expectedHash) {
        if (password == null || salt == null || expectedHash == null) return false;
        try {
            if (expectedHash.startsWith("PBKDF2$")) {
                String[] parts = expectedHash.split("\\$", 3);
                if (parts.length != 3) return false;
                int rounds = Integer.parseInt(parts[1]);
                if (rounds < 100_000 || rounds > 2_000_000) return false;
                byte[] actual = HexFormat.of().parseHex(derive(password, salt, rounds));
                byte[] expected = HexFormat.of().parseHex(parts[2]);
                return MessageDigest.isEqual(actual, expected);
            }
            // Legacy SHA-256 verification only, so existing accounts can log in
            // once and be upgraded to PBKDF2 immediately by UserDAO.
            byte[] legacy = MessageDigest.getInstance("SHA-256")
                    .digest((salt + password).getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(HexFormat.of().formatHex(legacy).getBytes(StandardCharsets.UTF_8),
                    expectedHash.toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            return false;
        }
    }

    public static boolean needsUpgrade(String storedHash) {
        return storedHash == null || !storedHash.startsWith("PBKDF2$");
    }

    private static String derive(String password, String saltHex, int rounds) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                HexFormat.of().parseHex(saltHex), rounds, KEY_BITS);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            return HexFormat.of().formatHex(key);
        } catch (Exception ex) {
            throw new IllegalStateException("PBKDF2-HMAC-SHA256 is unavailable", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
