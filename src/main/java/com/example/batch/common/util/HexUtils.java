package com.example.batch.common.util;

public final class HexUtils {

    private static final char[] HEX_ARRAY = "0123456789abcdef".toCharArray();

    private HexUtils() {
    }

    public static String toHex(byte[] bytes) {
        char[] chars = new char[bytes.length * 2];
        for (int index = 0; index < bytes.length; index++) {
            int value = bytes[index] & 0xFF;
            chars[index * 2] = HEX_ARRAY[value >>> 4];
            chars[index * 2 + 1] = HEX_ARRAY[value & 0x0F];
        }
        return new String(chars);
    }
}
