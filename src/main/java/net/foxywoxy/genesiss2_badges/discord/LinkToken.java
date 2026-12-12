package net.foxywoxy.genesiss2_badges.discord;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.HexFormat;

import net.minecraft.server.level.ServerPlayer;

public final class LinkToken {
    private LinkToken() {}

    /** Format: uuidHex.timestampBase36.signature */
    public static String create(ServerPlayer player) {
        String uuid = player.getUUID().toString().replace("-", "");
        String ts = Long.toString(Instant.now().getEpochSecond(), 36);
        String signed = uuid + "." + ts;
        return signed + "." + sign(signed);
    }

    private static String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(DiscordConfig.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash).substring(0, 16);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}