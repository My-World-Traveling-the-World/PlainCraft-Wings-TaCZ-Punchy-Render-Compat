package local.plaincraft.wingsdimensionrecovery;

import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import fuzs.puzzleslib.api.network.v3.PlayerSet;
import net.minecraft.server.level.ServerPlayer;

public final class ServerFlightRecoveryState {
    private static final Map<UUID, String> PENDING_DIMENSIONS = new ConcurrentHashMap<>();

    private ServerFlightRecoveryState() {
    }

    public static void markDimensionTransfer(ServerPlayer player) {
        PENDING_DIMENSIONS.put(player.getUUID(), player.level().dimension().location().toString());
    }

    public static boolean consumeDimensionTransfer(ServerPlayer player) {
        String expectedDimension = PENDING_DIMENSIONS.remove(player.getUUID());
        return expectedDimension != null
                && expectedDimension.equals(player.level().dimension().location().toString());
    }

    public static PlayerSet ownerAndObservers(ServerPlayer owner) {
        return consumer -> {
            Set<ServerPlayer> recipients = new LinkedHashSet<>();
            PlayerSet.nearPlayer(owner).apply(recipients::add);
            recipients.add(owner);
            recipients.forEach(consumer);
        };
    }
}
