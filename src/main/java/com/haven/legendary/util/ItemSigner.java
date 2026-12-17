package com.haven.legendary.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.logging.Logger;

/**
 * HMAC-SHA256 signer. A signature can only be produced by this server (secret.key), so players cannot
 * forge legendary items/spawners by renaming items or hand-editing NBT.
 */
public final class ItemSigner {
    private final byte[] secret;

    /** Pure-Java constructor used by the plugin: loads or creates {@code secret.key} in the data folder. */
    public ItemSigner(File dataFolder, Logger log) throws IOException {
        if (!dataFolder.exists() && !dataFolder.mkdirs()) {
            throw new IOException("Cannot create data folder " + dataFolder);
        }
        File f = new File(dataFolder, "secret.key");
        String hex;
        if (f.exists()) {
            hex = Files.readString(f.toPath(), StandardCharsets.UTF_8).trim();
            if (hex.length() < 32) throw new IOException("secret.key is corrupted (too short)");
        } else {
            byte[] raw = new byte[32];
            new SecureRandom().nextBytes(raw);
            hex = toHex(raw);
            Files.writeString(f.toPath(), hex, StandardCharsets.UTF_8);
            log.info("Generated a new signing key (secret.key). Back it up - deleting it invalidates all items.");
        }
        this.secret = hex.getBytes(StandardCharsets.UTF_8);
    }

    /** Test constructor. */
    public ItemSigner(byte[] secret) {
        this.secret = secret.clone();
    }

    public String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] out = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return toHex(out).substring(0, 32);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }

    public boolean verify(String payload, String signature) {
        if (signature == null) return false;
        return MessageDigest.isEqual(
                sign(payload).getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }

    private static String toHex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}
