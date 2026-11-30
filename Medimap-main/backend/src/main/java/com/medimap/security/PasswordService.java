package com.medimap.security;

import org.bouncycastle.crypto.generators.SCrypt;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * scrypt password hashing in the exact format the Node API used:
 *   scrypt$<salt-hex>$<hash-hex>   (N=16384, r=8, p=1, 32-byte key, salt = the hex string's UTF-8 bytes)
 * so existing data/db.json files keep working and users can still log in.
 */
@Component
public class PasswordService {
    private static final int N = 16384, R = 8, P = 1, KEY_LEN = 32;
    private final SecureRandom random = new SecureRandom();

    public String hash(String password) {
        byte[] saltBytes = new byte[16];
        random.nextBytes(saltBytes);
        String salt = HexFormat.of().formatHex(saltBytes);
        return "scrypt$" + salt + "$" + HexFormat.of().formatHex(derive(password, salt));
    }

    public boolean verify(String password, String stored) {
        try {
            String[] parts = stored.split("\\$");
            if (parts.length < 3) return false;
            byte[] expected = HexFormat.of().parseHex(parts[2]);
            return MessageDigest.isEqual(derive(password, parts[1]), expected);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static byte[] derive(String password, String salt) {
        return SCrypt.generate(password.getBytes(StandardCharsets.UTF_8), salt.getBytes(StandardCharsets.UTF_8), N, R, P, KEY_LEN);
    }
}
