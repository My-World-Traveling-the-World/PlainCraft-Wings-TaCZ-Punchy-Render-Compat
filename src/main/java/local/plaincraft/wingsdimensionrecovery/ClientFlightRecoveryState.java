package local.plaincraft.wingsdimensionrecovery;

import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

public final class ClientFlightRecoveryState {
    private static WeakReference<LocalPlayer> observedPlayer = new WeakReference<>(null);
    private static WeakReference<ClientPacketListener> observedConnection = new WeakReference<>(null);
    private static ResourceLocation observedDimension;
    private static boolean takeoffRecoveryPending;

    private ClientFlightRecoveryState() {
    }

    public static void observe(LocalPlayer player) {
        ResourceLocation dimension = player.level().dimension().location();
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        LocalPlayer previousPlayer = observedPlayer.get();
        ClientPacketListener previousConnection = observedConnection.get();
        if (previousPlayer == player
                && previousConnection == connection
                && dimension.equals(observedDimension)) {
            return;
        }

        boolean sameConnection = connection != null && connection == previousConnection;
        boolean dimensionChanged = sameConnection
                && observedDimension != null
                && !dimension.equals(observedDimension);
        observedPlayer = new WeakReference<>(player);
        observedConnection = new WeakReference<>(connection);
        observedDimension = dimension;
        if (!sameConnection) {
            takeoffRecoveryPending = false;
        } else if (dimensionChanged) {
            takeoffRecoveryPending = true;
        }
    }

    public static boolean isTakeoffRecoveryPending(LocalPlayer player) {
        observe(player);
        return takeoffRecoveryPending;
    }

    public static void completeTakeoffRecovery(LocalPlayer player) {
        observe(player);
        takeoffRecoveryPending = false;
    }
}
