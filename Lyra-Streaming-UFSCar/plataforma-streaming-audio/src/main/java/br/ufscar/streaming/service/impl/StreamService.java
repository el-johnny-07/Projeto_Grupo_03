package br.ufscar.streaming.service.impl;

import br.ufscar.streaming.service.spec.IStreamService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

@Service
public class StreamService implements IStreamService {

    private static final long TOKEN_TTL_SECONDS = 1800;

    @Value("${streaming.security.hmac-secret}")
    private String hmacSecret;

    @Override
    public String gerarToken(Long trackId, String quality) {
        long expiresAt = Instant.now().getEpochSecond() + TOKEN_TTL_SECONDS;
        return expiresAt + "." + hmac(trackId + ":" + quality + ":" + expiresAt);
    }

    @Override
    public boolean tokenValido(Long trackId, String quality, String token) {
        if (token == null) {
            return false;
        }
        String[] parts = token.split("\\.", 2);
        if (parts.length != 2) {
            return false;
        }
        try {
            long expiresAt = Long.parseLong(parts[0]);
            if (expiresAt <= Instant.now().getEpochSecond()) {
                return false;
            }
            String expected = hmac(trackId + ":" + quality + ":" + expiresAt);
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    parts[1].getBytes(StandardCharsets.UTF_8));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private String hmac(String data) {
        if (hmacSecret == null || hmacSecret.isBlank()) {
            throw new IllegalStateException("streaming.security.hmac-secret não configurado");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 indisponível", e);
        }
    }

    @Override
    public byte[] sintetizarWav(Long trackId, String quality) {
        long safeId = trackId != null ? trackId : 1L;
        int sampleRate = "low".equalsIgnoreCase(quality) ? 11025 : ("medium".equalsIgnoreCase(quality) ? 22050 : 44100);
        int numSamples = sampleRate * 36;
        int dataSize = numSamples * 2;
        ByteArrayOutputStream out = new ByteArrayOutputStream(44 + dataSize);

        out.writeBytes("RIFF".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(out, 36 + dataSize);
        out.writeBytes("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(out, 16);
        writeShortLE(out, (short) 1);
        writeShortLE(out, (short) 1);
        writeIntLE(out, sampleRate);
        writeIntLE(out, sampleRate * 2);
        writeShortLE(out, (short) 2);
        writeShortLE(out, (short) 16);
        out.writeBytes("data".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(out, dataSize);

        double[] chord = switch ((int) (safeId % 4)) {
            case 0 -> new double[]{261.63, 329.63, 392.00, 523.25};
            case 1 -> new double[]{220.00, 261.63, 329.63, 440.00};
            case 2 -> new double[]{196.00, 246.94, 293.66, 392.00};
            default -> new double[]{174.61, 220.00, 261.63, 349.23};
        };
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double freq = chord[((int) (t * 2)) % chord.length];
            double env = Math.exp(-((t * 2) % 1.0) * 2.2);
            double wave = (Math.sin(2 * Math.PI * freq * t) * 0.65 + Math.sin(2 * Math.PI * (freq * 0.5) * t) * 0.35) * env;
            writeShortLE(out, (short) (wave * 12000));
        }
        return out.toByteArray();
    }

    private static void writeIntLE(ByteArrayOutputStream out, int v) {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
        out.write((v >> 16) & 0xFF);
        out.write((v >> 24) & 0xFF);
    }

    private static void writeShortLE(ByteArrayOutputStream out, short v) {
        out.write(v & 0xFF);
        out.write((v >> 8) & 0xFF);
    }
}
