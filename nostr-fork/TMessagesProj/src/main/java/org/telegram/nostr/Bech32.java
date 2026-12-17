package org.telegram.nostr;

import java.io.ByteArrayOutputStream;
import java.util.Locale;

/** NIP-19 bech32 encoding for npub / nsec keys. */
public final class Bech32 {

    private static final String CHARSET = "qpzry9x8gf2tvdw0s3jn54khce6mua7l";
    private static final int[] GENERATOR = {0x3b6a57b2, 0x26508e6d, 0x1ea119fa, 0x3d4233dd, 0x2a1462b3};

    private Bech32() {
    }

    public static final class Decoded {
        public final String hrp;
        public final byte[] data;

        Decoded(String hrp, byte[] data) {
            this.hrp = hrp;
            this.data = data;
        }
    }

    private static int polymod(byte[] values) {
        int chk = 1;
        for (byte v : values) {
            int top = chk >>> 25;
            chk = ((chk & 0x1ffffff) << 5) ^ (v & 0xff);
            for (int i = 0; i < 5; i++) {
                if (((top >>> i) & 1) != 0) {
                    chk ^= GENERATOR[i];
                }
            }
        }
        return chk;
    }

    private static byte[] expandHrp(String hrp) {
        byte[] out = new byte[hrp.length() * 2 + 1];
        for (int i = 0; i < hrp.length(); i++) {
            out[i] = (byte) (hrp.charAt(i) >> 5);
            out[i + hrp.length() + 1] = (byte) (hrp.charAt(i) & 31);
        }
        return out;
    }

    private static byte[] convertBits(byte[] data, int from, int to, boolean pad) {
        int acc = 0;
        int bits = 0;
        int maxv = (1 << to) - 1;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte b : data) {
            int value = b & 0xff;
            if ((value >>> from) != 0) {
                return null;
            }
            acc = (acc << from) | value;
            bits += from;
            while (bits >= to) {
                bits -= to;
                out.write((acc >>> bits) & maxv);
            }
        }
        if (pad) {
            if (bits > 0) {
                out.write((acc << (to - bits)) & maxv);
            }
        } else if (bits >= from || ((acc << (to - bits)) & maxv) != 0) {
            return null;
        }
        return out.toByteArray();
    }

    public static String encode(String hrp, byte[] payload) {
        byte[] data = convertBits(payload, 8, 5, true);
        byte[] hrpExpanded = expandHrp(hrp);
        byte[] values = new byte[hrpExpanded.length + data.length + 6];
        System.arraycopy(hrpExpanded, 0, values, 0, hrpExpanded.length);
        System.arraycopy(data, 0, values, hrpExpanded.length, data.length);
        int mod = polymod(values) ^ 1;
        StringBuilder sb = new StringBuilder(hrp).append('1');
        for (byte b : data) {
            sb.append(CHARSET.charAt(b));
        }
        for (int i = 0; i < 6; i++) {
            sb.append(CHARSET.charAt((mod >>> (5 * (5 - i))) & 31));
        }
        return sb.toString();
    }

    public static Decoded decode(String text) {
        if (text == null) {
            return null;
        }
        String lower = text.trim().toLowerCase(Locale.US);
        if (lower.startsWith("nostr:")) {
            lower = lower.substring(6);
        }
        int separator = lower.lastIndexOf('1');
        if (separator < 1 || separator + 7 > lower.length() || lower.length() > 1000) {
            return null;
        }
        String hrp = lower.substring(0, separator);
        byte[] values = new byte[lower.length() - separator - 1];
        for (int i = 0; i < values.length; i++) {
            int index = CHARSET.indexOf(lower.charAt(separator + 1 + i));
            if (index < 0) {
                return null;
            }
            values[i] = (byte) index;
        }
        byte[] hrpExpanded = expandHrp(hrp);
        byte[] check = new byte[hrpExpanded.length + values.length];
        System.arraycopy(hrpExpanded, 0, check, 0, hrpExpanded.length);
        System.arraycopy(values, 0, check, hrpExpanded.length, values.length);
        if (polymod(check) != 1) {
            return null;
        }
        byte[] data = new byte[values.length - 6];
        System.arraycopy(values, 0, data, 0, data.length);
        byte[] payload = convertBits(data, 5, 8, false);
        return payload == null ? null : new Decoded(hrp, payload);
    }

    public static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    public static byte[] fromHex(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            return null;
        }
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(hex.charAt(i * 2), 16);
            int lo = Character.digit(hex.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) {
                return null;
            }
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    public static String npub(String publicHex) {
        byte[] bytes = fromHex(publicHex);
        return bytes == null ? null : encode("npub", bytes);
    }

    public static String nsec(String secretHex) {
        byte[] bytes = fromHex(secretHex);
        return bytes == null ? null : encode("nsec", bytes);
    }

    /** Accepts npub1..., nostr:npub1... or 64-char hex; returns lowercase hex or null. */
    public static String parsePublicKey(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (trimmed.matches("(?i)[0-9a-f]{64}")) {
            return trimmed.toLowerCase(Locale.US);
        }
        Decoded decoded = decode(trimmed);
        if (decoded != null && "npub".equals(decoded.hrp) && decoded.data.length == 32) {
            return toHex(decoded.data);
        }
        return null;
    }

    /** Accepts nsec1... or 64-char hex; returns lowercase hex or null. */
    public static String parseSecretKey(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (trimmed.matches("(?i)[0-9a-f]{64}")) {
            return trimmed.toLowerCase(Locale.US);
        }
        Decoded decoded = decode(trimmed);
        if (decoded != null && "nsec".equals(decoded.hrp) && decoded.data.length == 32) {
            return toHex(decoded.data);
        }
        return null;
    }
}
