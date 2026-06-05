package com.apm.sdk.util;

/**
 * 网络工具类
 */
public final class NetworkUtil {

    private NetworkUtil() {
        // utility class
    }

    /**
     * 获取主机名
     */
    public static String getHostName() {
        try {
            return java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }

    /**
     * 获取本机 IP
     */
    public static String getLocalIp() {
        try {
            return java.net.InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }
}
