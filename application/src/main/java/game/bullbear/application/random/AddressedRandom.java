package game.bullbear.application.random;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/** Stable seed derivation shared by separately namespaced simulation capabilities. */
public final class AddressedRandom {
    private final byte[] prefix;

    public AddressedRandom(String namespace, long rootSeed, String fingerprintHex) {
        byte[] schema = namespace.getBytes(StandardCharsets.UTF_8);
        byte[] fingerprint = HexFormat.of().parseHex(fingerprintHex);
        if (schema.length == 0 || fingerprint.length != 32) {
            throw new IllegalArgumentException(
                    "Draw namespace and SHA-256 fingerprint are required");
        }
        prefix =
                ByteBuffer.allocate(Integer.BYTES + schema.length + Long.BYTES + fingerprint.length)
                        .putInt(schema.length)
                        .put(schema)
                        .putLong(rootSeed)
                        .put(fingerprint)
                        .array();
    }

    public int draw(long ordinal, Enum<?> channel, String subject, int drawIndex, int bound) {
        if (ordinal <= 0 || drawIndex < 0 || bound <= 0) {
            throw new IllegalArgumentException("Invalid draw address or bound");
        }
        byte[] channelBytes = channel.name().getBytes(StandardCharsets.UTF_8);
        byte[] subjectBytes = Objects.requireNonNull(subject).getBytes(StandardCharsets.UTF_8);
        byte[] address =
                ByteBuffer.allocate(
                                Long.BYTES
                                        + 3 * Integer.BYTES
                                        + channelBytes.length
                                        + subjectBytes.length)
                        .putLong(ordinal)
                        .putInt(channelBytes.length)
                        .put(channelBytes)
                        .putInt(subjectBytes.length)
                        .put(subjectBytes)
                        .putInt(drawIndex)
                        .array();
        MessageDigest digest = sha256();
        digest.update(prefix);
        long seed = ByteBuffer.wrap(digest.digest(address)).getLong();
        return SimulationRandom.seeded(seed).nextInt(bound);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JDK is missing SHA-256", e);
        }
    }
}
