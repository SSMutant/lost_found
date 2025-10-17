package app.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class SecurityUtil {
    private static final SecureRandom RNG = new SecureRandom();

    public static byte[] generateSalt(int len) {
        byte[] b = new byte[len];
        RNG.nextBytes(b);
        return b;
    }

    public static byte[] sha256(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public static byte[] hashPassword(String password, byte[] salt) {
        // Simple: hash(salt || password)
        byte[] pwd = password.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] buf = new byte[salt.length + pwd.length];
        System.arraycopy(salt, 0, buf, 0, salt.length);
        System.arraycopy(pwd, 0, buf, salt.length, pwd.length);
        return sha256(buf);
    }

    public static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit((b & 0xF), 16));
        }
        return sb.toString();
    }

    public static byte[] fromHex(String hex) {
        if (hex == null) return new byte[0];
        int len = hex.length();
        byte[] out = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            int hi = Character.digit(hex.charAt(i), 16);
            int lo = Character.digit(hex.charAt(i + 1), 16);
            out[i / 2] = (byte) ((hi << 4) + lo);
        }
        return out;
    }
}
