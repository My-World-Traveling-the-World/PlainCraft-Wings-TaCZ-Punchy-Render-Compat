package local.plaincraft.wingsdimensionrecovery.mixin;

import fuzs.puzzleslib.api.event.v1.core.EventResult;
import local.plaincraft.wingsdimensionrecovery.ClientFlightRecoveryState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import official.qinglizuiyue.wingsac.client.handler.ClientEventHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientEventHandler.class, remap = false)
abstract class ClientEventHandlerTransferMixin {
    @Inject(method = "onEntityLoad", at = @At("TAIL"), remap = false)
    private static void plaincraft$observeLocalPlayerDimension(
            Entity entity,
            ClientLevel level,
            CallbackInfoReturnable<EventResult> callbackInfo) {
        if (entity instanceof LocalPlayer localPlayer) {
            ClientFlightRecoveryState.observe(localPlayer);
        }
    }
}
