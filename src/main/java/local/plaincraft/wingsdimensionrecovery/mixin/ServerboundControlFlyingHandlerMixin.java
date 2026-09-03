package local.plaincraft.wingsdimensionrecovery.mixin;

import com.mojang.logging.LogUtils;
import fuzs.puzzleslib.api.network.v3.PlayerSet;
import local.plaincraft.wingsdimensionrecovery.ServerFlightRecoveryState;
import local.plaincraft.wingsdimensionrecovery.TakeoffImpulse;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import official.qinglizuiyue.wingsac.flight.FlightCapability;
import official.qinglizuiyue.wingsac.flight.WingEnchantments;
import official.qinglizuiyue.wingsac.compat.WingEquipment;
import official.qinglizuiyue.wingsac.flight.apparatus.FlightApparatusImpl;
import official.qinglizuiyue.wingsac.init.ModRegistry;
import official.qinglizuiyue.wingsac.network.ServerboundControlFlyingMessage;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "official.qinglizuiyue.wingsac.network.ServerboundControlFlyingMessage$1", remap = false)
abstract class ServerboundControlFlyingHandlerMixin {
    @Unique
    private static final Logger PLAINCRAFT_LOGGER = LogUtils.getLogger();

    @Inject(method = "handle", at = @At("HEAD"), cancellable = true, remap = false)
    private void plaincraft$recoverTakeoffAfterDimensionTransfer(
            ServerboundControlFlyingMessage message,
            MinecraftServer server,
            ServerGamePacketListenerImpl handler,
            ServerPlayer player,
            ServerLevel level,
            CallbackInfo callbackInfo) {
        if (!message.isFlying()) {
            return;
        }

        FlightCapability flight = ModRegistry.FLIGHT_CAPABILITY.get(player);
        FlightApparatusImpl equippedWings = WingEquipment.findEquippedWings(player);
        if (equippedWings != null && !flight.getWings().is(equippedWings)) {
            flight.setWings(equippedWings.holder());
        }
        boolean inheritedVanillaFlight = player.getAbilities().flying;

        // A dimension or cinematic transfer may leave creative flight enabled. Wings: AC
        // treats that flag as an obstruction, so evaluate this explicit Wings takeoff
        // request with vanilla flight temporarily released.
        if (inheritedVanillaFlight) {
            player.getAbilities().flying = false;
        }

        boolean accepted = flight.canFly();
        if (accepted) {
            boolean dimensionRecovery = ServerFlightRecoveryState.consumeDimensionTransfer(player);
            boolean rearmed = flight.isFlying();
            if (rearmed || dimensionRecovery) {
                flight.setIsFlying(false, PlayerSet.ofNone());
            }
            if (inheritedVanillaFlight) {
                player.onUpdateAbilities();
            }
            flight.setIsFlying(true, PlayerSet.nearPlayer(player));
            Vec3 velocityBeforePulse = player.getDeltaMovement();
            TakeoffImpulse.Result impulse = TakeoffImpulse.plan(
                    player,
                    velocityBeforePulse,
                    dimensionRecovery);
            if (impulse.changedFrom(velocityBeforePulse)) {
                player.setOnGround(false);
                player.setDeltaMovement(impulse.velocity());
                player.hasImpulse = true;
            }
            PLAINCRAFT_LOGGER.info(
                    "PlainCraft Wings takeoff accepted: player={}, dimension={}, dimensionRecovery={}, recoveredVanillaFlight={}, rearmed={}, impulse={}, targetSpeed={}, onGround={}, velocityBefore={}, velocityAfter={}, food={}, instabuild={}, wingsEmpty={}, equipped={}, limitBreak={}",
                    player.getGameProfile().getName(),
                    level.dimension().location(),
                    dimensionRecovery,
                    inheritedVanillaFlight,
                    rearmed,
                    impulse.mode(),
                    impulse.targetSpeed(),
                    player.onGround(),
                    velocityBeforePulse,
                    player.getDeltaMovement(),
                    player.getFoodData().getFoodLevel(),
                    player.getAbilities().instabuild,
                    flight.getWings().isEmpty(),
                    player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem(),
                    WingEnchantments.hasLimitBreak(player));
        } else {
            if (inheritedVanillaFlight) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }

            flight.setIsFlying(false, PlayerSet.ofNone());
            flight.setChanged(PlayerSet.ofPlayer(player));
            PLAINCRAFT_LOGGER.warn(
                    "PlainCraft Wings takeoff rejected and client corrected: player={}, dimension={}, vanillaFlying={}, mayfly={}, food={}, instabuild={}, canUseWings={}, wingsEmpty={}, chest={}",
                    player.getGameProfile().getName(),
                    level.dimension().location(),
                    inheritedVanillaFlight,
                    player.getAbilities().mayfly,
                    player.getFoodData().getFoodLevel(),
                    player.getAbilities().instabuild,
                    flight.canUseWings(),
                    flight.getWings().isEmpty(),
                    player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem());
        }

        callbackInfo.cancel();
    }
}
