package com.apm.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/**
 * Utility for generating application keys, trace IDs, span IDs, and fingerprints.
 */
public final class KeyGenerator {

    private KeyGenerator() {
        // utility class
    }

    /**
     * Generate an application key: "app_" + first 16 hex chars of a UUID (no hyphens).
     *
     * @return application key, e.g. "app_a1b2c3d4e5f6a7b8"
     */
    public static String generateAppKey() {
        return "app_" + uuidNoHyphens().substring(0, 16);
    }

    /**
     * Generate an application secret: "sk_" + full UUID (no hyphens, 32 hex chars).
     *
     * @return application secret, e.g. "sk_a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6"
     */
    public static String generateAppSecret() {
        return "sk_" + uuidNoHyphens();
    }

    /**
     * Generate a trace ID: full UUID without hyphens (32 hex chars).
     *
     * @return trace ID, e.g. "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6"
     */
    public static String generateTraceId() {
        return uuidNoHyphens();
    }

    /**
     * Generate a span ID: first 16 hex chars of a UUID (no hyphens).
     *
     * @return span ID, e.g. "a1b2c3d4e5f6a7b8"
     */
    public static String generateSpanId() {
        return uuidNoHyphens().substring(0, 16);
    }

    /**
     * Generate a SHA-1 fingerprint from a stack trace string.
     * <p>
     * Useful for deduplicating errors that share the same call stack.
     *
     * @param stackTrace the stack trace text
     * @return lower-case hex-encoded SHA-1 hash
     */
    public static String fingerprint(String stackTrace) {
        if (stackTrace == null || stackTrace.isEmpty()) {
            return "";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(stackTrace.getBytes(StandardCharsets.UTF_8));
            return HexUtil.toHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-1 algorithm not available", e);
        }
    }

    /**
     * Generate a UUID string with hyphens removed.
     */
    private static String uuidNoHyphens() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
