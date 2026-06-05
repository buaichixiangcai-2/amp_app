package com.apm.common.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

/**
 * HMAC-SHA256 signature utility for SDK request verification.
 * <p>
 * Canonical string to sign: METHOD\nURI\nTIMESTAMP\nBODY
 */
public final class HmacUtil {

    private static final String ALGORITHM = "HmacSHA256";
    private static final String SEPARATOR = "\n";

    private HmacUtil() {
        // utility class
    }

    /**
     * Generate an HMAC-SHA256 signature (lower-case hex).
     *
     * @param secret    application secret key
     * @param method    HTTP method (GET, POST, ...)
     * @param uri       request URI path
     * @param timestamp request timestamp (epoch millis as string)
     * @param body      request body (empty string for GET)
     * @return hex-encoded signature
     */
    public static String sign(String secret, String method, String uri, String timestamp, String body) {
        String canonical = buildCanonicalString(method, uri, timestamp, body);
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
            mac.init(keySpec);
            byte[] hash = mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8));
            return HexUtil.toHex(hash);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("HMAC-SHA256 signing failed", e);
        }
    }

    /**
     * Verify an HMAC-SHA256 signature using constant-time comparison.
     *
     * @param secret    application secret key
     * @param method    HTTP method
     * @param uri       request URI path
     * @param timestamp request timestamp
     * @param body      request body
     * @param signature expected signature (hex)
     * @return true if the signature is valid
     */
    public static boolean verify(String secret, String method, String uri, String timestamp, String body, String signature) {
        String expected = sign(secret, method, uri, timestamp, body);
        return constantTimeEquals(expected, signature);
    }

    /**
     * Build the canonical string: METHOD\nURI\nTIMESTAMP\nBODY
     */
    private static String buildCanonicalString(String method, String uri, String timestamp, String body) {
        StringBuilder sb = new StringBuilder();
        sb.append(method == null ? "" : method.toUpperCase())
          .append(SEPARATOR)
          .append(uri == null ? "" : uri)
          .append(SEPARATOR)
          .append(timestamp == null ? "" : timestamp)
          .append(SEPARATOR)
          .append(body == null ? "" : body);
        return sb.toString();
    }

    /**
     * Constant-time string comparison to prevent timing attacks.
     */
    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        if (a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
