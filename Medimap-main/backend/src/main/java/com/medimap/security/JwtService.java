package com.medimap.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Minimal HS256 JWT, byte-compatible with the tokens issued by the Node API. */
@Component
public class JwtService {
    public static final long DEFAULT_TTL_SECONDS = 60L * 60 * 24 * 7;

    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64D = Base64.getUrlDecoder();

    private final byte[] secret;
    private final ObjectMapper mapper = new ObjectMapper();

    public JwtService(@Value("${medimap.jwt-secret}") String secret, @Value("${medimap.env}") String env) {
        if ("production".equals(env) && (secret.length() < 16 || secret.startsWith("replace-me") || secret.startsWith("dev-only"))) {
            throw new IllegalStateException("JWT_SECRET is missing or still the placeholder. Set a long random value (openssl rand -hex 32).");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String sign(int userId, String role) {
        try {
            String head = B64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("id", userId);
            payload.put("role", role);
            payload.put("exp", System.currentTimeMillis() / 1000 + DEFAULT_TTL_SECONDS);
            String body = B64.encodeToString(mapper.writeValueAsBytes(payload));
            return head + "." + body + "." + B64.encodeToString(hmac(head + "." + body));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** @return the user id carried by a valid, unexpired token. */
    public Optional<Integer> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return Optional.empty();
            byte[] expected = hmac(parts[0] + "." + parts[1]);
            byte[] given = B64D.decode(parts[2]);
            if (!MessageDigest.isEqual(expected, given)) return Optional.empty();
            JsonNode payload = mapper.readTree(B64D.decode(parts[1]));
            if (payload.path("exp").asLong(0) < System.currentTimeMillis() / 1000) return Optional.empty();
            if (!payload.hasNonNull("id")) return Optional.empty();
            return Optional.of(payload.get("id").asInt());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private byte[] hmac(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }
}
