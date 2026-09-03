package local.plaincraft.wingsdimensionrecovery.mixin;

import com.mojang.logging.LogUtils;
import fuzs.puzzleslib.api.capability.v3.data.CapabilityComponent;
import fuzs.puzzleslib.api.network.v3.PlayerSet;
import local.plaincraft.wingsdimensionrecovery.ServerFlightRecoveryState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import official.qinglizuiyue.wingsac.flight.FlightCapability;
import official.qinglizuiyue.wingsac.flight.apparatus.FlightApparatus;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FlightCapability.class, remap = false)
abstract class FlightCapabilityWingSyncMixin extends CapabilityComponent<Player> {
    @Unique
    private static final Logger PLAINCRAFT_LOGGER = LogUtils.getLogger();

    @Inject(method = "resetAfterPlayerTransfer", at = @At("TAIL"), remap = false)
    private void plaincraft$markServerDimensionTransfer(
            PlayerSet playerSet,
            CallbackInfo callbackInfo) {
        Player owner = this.getHolder();
        if (!(owner instanceof ServerPlayer serverPlayer)) {
            return;
        }

        ServerFlightRecoveryState.markDimensionTransfer(serverPlayer);
        PLAINCRAFT_LOGGER.info(
                "PlainCraft Wings dimension transfer armed: player={}, dimension={}",
                serverPlayer.getGameProfile().getName(),
                serverPlayer.level().dimension().location());
    }

    @Inject(
            method = "setWingsInternal",
            at = @At(
                    value = "INVOKE",
                    target = "Lofficial/qinglizuiyue/wingsac/flight/FlightCapability;setChanged()V",
                    shift = At.Shift.AFTER),
            remap = false)
    private void plaincraft$syncChangedWingType(
            FlightApparatus.FlightApparatusHolder newWings,
            CallbackInfo callbackInfo) {
        Player owner = this.getHolder();
        if (!(owner instanceof ServerPlayer serverPlayer)) {
            return;
        }

        ((FlightCapability) (Object) this).setChanged(
                ServerFlightRecoveryState.ownerAndObservers(serverPlayer));
        PLAINCRAFT_LOGGER.info(
                "PlainCraft Wings equipment type synchronized: player={}, dimension={}, wingsEmpty={}, apparatus={}",
                serverPlayer.getGameProfile().getName(),
                serverPlayer.level().dimension().location(),
                newWings.isEmpty(),
                newWings.flightApparatus());
    }
}
