package com.github.catvod.utils;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

public final class Crypto {
    private Crypto() {}

    public static String md5(String text) {
        if (text == null) return "";
        return digest("MD5", text.getBytes(StandardCharsets.UTF_8));
    }

    public static String sha256(String text) {
        if (text == null) return "";
        return digest("SHA-256", text.getBytes(StandardCharsets.UTF_8));
    }

    private static String digest(String alg, byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance(alg);
            byte[] out = md.digest(data);
            StringBuilder sb = new StringBuilder(out.length * 2);
            for (byte b : out) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String AES(String src, String key, String iv, boolean encrypt) {
        try {
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            SecretKeySpec sk = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(iv.getBytes(StandardCharsets.UTF_8));
            cipher.init(encrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE, sk, ivSpec);
            if (encrypt) {
                return Base64.getEncoder().encodeToString(cipher.doFinal(src.getBytes(StandardCharsets.UTF_8)));
            }
            return new String(cipher.doFinal(Base64.getDecoder().decode(src)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
