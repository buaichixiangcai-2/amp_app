package com.apm.common.util;

/**
 * 十六进制编解码工具
 */
public final class HexUtil {

    private HexUtil() {
        // utility class
    }

    /**
     * 字节数组转小写十六进制字符串
     */
    public static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b & 0xFF));
        }
        return sb.toString();
    }
}
