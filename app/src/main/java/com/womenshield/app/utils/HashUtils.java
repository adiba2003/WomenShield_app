package com.womenshield.app.utils;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class HashUtils {
    public static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return toHex(bytes);
        } catch (Exception e) {
            return Integer.toHexString(input.hashCode());
        }
    }

    public static String sha256File(File file) {
        if (file == null || !file.exists()) {
            return sha256(String.valueOf(System.currentTimeMillis()));
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return toHex(digest.digest());
        } catch (Exception e) {
            return sha256(file.getAbsolutePath() + "-" + file.length());
        }
    }

    public static String shortHash(String fullHash) {
        if (fullHash == null || fullHash.length() <= 16) return fullHash;
        return fullHash.substring(0, 8) + "…" + fullHash.substring(fullHash.length() - 6);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
