package messenger;

import rsaCryptography.SimpleRsa;

import java.nio.charset.StandardCharsets;

public class MessengerService {

    private SimpleRsa rsa;

    private long[] encrypted;

    private boolean delivered;

    private final StringBuilder trace = new StringBuilder();

    public String generate(long p, long q, long e) {

        SimpleRsa newRsa = new SimpleRsa();

        newRsa.generateKeys(p, q, e);

        if (newRsa.getN() <= 255) {
            throw new IllegalArgumentException(
                    "p × q must exceed 255 for text messages."
            );
        }

        rsa = newRsa;

        encrypted = null;
        delivered = false;

        trace.setLength(0);

        log("newRsa.generateKeys(p, q, e);");

        log("p = " + p + ", q = " + q);

        log("n = p * q = " + rsa.getN());

        log(
                "phi = (p - 1) * (q - 1) = " + rsa.getPhi()
        );

        log("e = " + rsa.getE());

        log(
                "d = modInverse(e, phi) = " + rsa.getD()
        );

        log("Alice receives the public key (e, n).");

        return p + " " + q + " " + rsa.getN()
                + " " + rsa.getPhi() + " " + rsa.getE()
                + " " + rsa.getD();
    }

    public String encrypt(String message) {

        requireKeys();

        byte[] bytes = message.getBytes(
                StandardCharsets.UTF_8
        );

        if (message.isBlank() || bytes.length > 512) {
            throw new IllegalArgumentException(
                    "Write a message of 1–512 UTF-8 bytes."
            );
        }

        encrypted = new long[bytes.length];

        delivered = false;

        trace.setLength(0);

        log("byte[] bytes = message.getBytes(UTF_8);");

        for (int i = 0; i < bytes.length; i++) {

            int value = Byte.toUnsignedInt(bytes[i]);

            encrypted[i] = rsa.encrypt(value);

            if (i < 8) {

                log("rsa.encrypt(" + value + ");");

                log(
                        value + "^" + rsa.getE()
                                + " mod " + rsa.getN()
                                + " = " + encrypted[i]
                );
            }
        }

        log(
                "All " + bytes.length + " bytes encrypted."
        );

        return cipherText();
    }

    public String send() {

        requireMessage();

        delivered = true;

        trace.setLength(0);

        log("delivered = true;");

        log("Eva intercepts the ciphertext.");

        log("Bob receives the same encrypted numbers.");

        return cipherText();
    }

    public String decrypt() {

        requireMessage();

        if (!delivered) {
            throw new IllegalStateException(
                    "Send the message first."
            );
        }

        byte[] bytes = new byte[encrypted.length];

        trace.setLength(0);

        for (int i = 0; i < encrypted.length; i++) {

            long value = rsa.decrypt(encrypted[i]);

            bytes[i] = (byte) value;

            if (i < 8) {

                log(
                        "rsa.decrypt(" + encrypted[i] + ");"
                );

                log(
                        encrypted[i] + "^" + rsa.getD()
                                + " mod " + rsa.getN()
                                + " = " + value
                );
            }
        }

        String message = new String(
                bytes,
                StandardCharsets.UTF_8
        );

        log("String message = new String(bytes, UTF_8);");

        log(
                "All " + bytes.length + " bytes decrypted."
        );

        return message;
    }

    public String getTrace() {
        return trace.toString();
    }

    private void log(String line) {
        trace.append(line).append("\n");
    }

    private String cipherText() {

        StringBuilder text = new StringBuilder();

        for (long number : encrypted) {
            text.append(number).append(" ");
        }

        return text.toString().trim();
    }

    private void requireKeys() {

        if (rsa == null) {
            throw new IllegalStateException(
                    "Generate keys first."
            );
        }
    }

    private void requireMessage() {

        requireKeys();

        if (encrypted == null) {
            throw new IllegalStateException(
                    "Encrypt a message first."
            );
        }
    }
}