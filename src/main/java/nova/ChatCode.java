package nova;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Friend chat messages, scrambled with the group code so the relay only shows noise. */
final class ChatCode {
    static final class Line {
        final String from;
        final String to;
        final String text;

        Line(String from, String to, String text) {
            this.from = from;
            this.to = to;
            this.text = text;
        }
    }

    private static Cipher cipher(int mode, String code, byte[] iv) throws GeneralSecurityException, java.io.IOException {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(("SEclient|" + code).getBytes("UTF-8"));
        byte[] key = new byte[16];
        System.arraycopy(hash, 0, key, 0, 16);
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return c;
    }

    static String encode(String code, Line line) {
        try {
            JsonObject inner = new JsonObject();
            inner.addProperty("from", line.from);
            inner.addProperty("to", line.to);
            inner.addProperty("text", line.text);
            byte[] iv = new byte[16];
            new SecureRandom().nextBytes(iv);
            byte[] secret = cipher(Cipher.ENCRYPT_MODE, code, iv).doFinal(inner.toString().getBytes("UTF-8"));
            JsonObject outer = new JsonObject();
            outer.addProperty("se", 2);
            outer.addProperty("iv", Base64.getEncoder().encodeToString(iv));
            outer.addProperty("data", Base64.getEncoder().encodeToString(secret));
            return outer.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Null for anything that is not a chat message made with the same code. */
    static Line decode(String code, String message) {
        try {
            JsonObject outer = new JsonParser().parse(message).getAsJsonObject();
            if (outer.get("se").getAsInt() != 2) return null;
            byte[] iv = Base64.getDecoder().decode(outer.get("iv").getAsString());
            byte[] plain = cipher(Cipher.DECRYPT_MODE, code, iv)
                    .doFinal(Base64.getDecoder().decode(outer.get("data").getAsString()));
            JsonObject inner = new JsonParser().parse(new String(plain, "UTF-8")).getAsJsonObject();
            String from = inner.get("from").getAsString();
            String text = clean(inner.get("text").getAsString());
            if (!from.matches("[A-Za-z0-9_]{1,16}") || text.isEmpty()) return null;
            return new Line(from, inner.get("to").getAsString(), text);
        } catch (Exception e) {
            return null;
        }
    }

    /** Scrambles a file: 16 random bytes followed by the encrypted data. */
    static byte[] lock(String code, byte[] data) {
        try {
            byte[] iv = new byte[16];
            new SecureRandom().nextBytes(iv);
            byte[] secret = cipher(Cipher.ENCRYPT_MODE, code, iv).doFinal(data);
            byte[] out = new byte[16 + secret.length];
            System.arraycopy(iv, 0, out, 0, 16);
            System.arraycopy(secret, 0, out, 16, secret.length);
            return out;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Null if it was not scrambled with this code. */
    static byte[] unlock(String code, byte[] data) {
        if (data == null || data.length < 32) return null;
        try {
            byte[] iv = java.util.Arrays.copyOfRange(data, 0, 16);
            return cipher(Cipher.DECRYPT_MODE, code, iv).doFinal(data, 16, data.length - 16);
        } catch (Exception e) {
            return null;
        }
    }

    /** Drops colour codes and control characters. */
    static String clean(String text) {
        String s = text.replaceAll("[\\u00a7\\p{Cntrl}]", "").trim();
        return s.length() > 200 ? s.substring(0, 200) : s;
    }
}
