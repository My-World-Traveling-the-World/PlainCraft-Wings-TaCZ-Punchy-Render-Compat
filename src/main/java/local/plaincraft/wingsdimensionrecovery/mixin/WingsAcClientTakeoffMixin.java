package local.plaincraft.wingsdimensionrecovery.mixin;

import com.mojang.logging.LogUtils;
import fuzs.puzzleslib.api.network.v3.PlayerSet;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import local.plaincraft.wingsdimensionrecovery.ClientFlightRecoveryState;
import local.plaincraft.wingsdimensionrecovery.TakeoffImpulse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import official.qinglizuiyue.wingsac.WingsAc;
import official.qinglizuiyue.wingsac.client.WingsAcClient;
import official.qinglizuiyue.wingsac.compat.WingEquipment;
import official.qinglizuiyue.wingsac.flight.FlightCapability;
import official.qinglizuiyue.wingsac.flight.apparatus.FlightApparatusImpl;
import official.qinglizuiyue.wingsac.init.ModRegistry;
import official.qinglizuiyue.wingsac.network.ServerboundControlFlyingMessage;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WingsAcClient.class, remap = false)
abstract class WingsAcClientTakeoffMixin {
    @Unique
    private static final Logger PLAINCRAFT_LOGGER = LogUtils.getLogger();
    @Unique
    private static Method plaincraft$isTeleportRunning;
    @Unique
    private static Method plaincraft$cancelTeleport;
    @Unique
    private static boolean plaincraft$teleportReflectionResolved;

    @Inject(method = "lambda$onRegisterKeyMappings$0", at = @At("HEAD"), cancellable = true, remap = false)
    private static void plaincraft$releaseTeleportInputBeforeTakeoff(
            Minecraft minecraft,
            CallbackInfo callbackInfo) {
        if (minecraft.player == null) {
            return;
        }

        LocalPlayer player = minecraft.player;
        FlightCapability flight = ModRegistry.FLIGHT_CAPABILITY.get(player);
        boolean teleportReleased = plaincraft$isTeleportCameraRunning();
        if (teleportReleased) {
            plaincraft$cancelTeleportCamera();
            PLAINCRAFT_LOGGER.info(
                    "PlainCraft Wings takeoff released a pending TwilightTeleport input lock in dimension={}",
                    player.level().dimension().location());
        }

        boolean dimensionRecovery = ClientFlightRecoveryState.isTakeoffRecoveryPending(player);
        boolean flyingBefore = flight.isFlying();
        if (flyingBefore && !dimensionRecovery && !teleportReleased) {
            flight.setIsFlying(false, PlayerSet.ofNone());
            WingsAc.NETWORK.sendMessage(new ServerboundControlFlyingMessage(false));
            callbackInfo.cancel();
            return;
        }

        FlightApparatusImpl equippedWings = WingEquipment.findEquippedWings(player);
        if (equippedWings != null && !flight.getWings().is(equippedWings)) {
            FlightCapabilityAccessor accessor = (FlightCapabilityAccessor) (Object) flight;
            accessor.plaincraft$setEquipmentManaged(true);
            accessor.plaincraft$synchronizeEquippedWings(player);
        }

        boolean inheritedVanillaFlight = player.getAbilities().flying;
        if (inheritedVanillaFlight) {
            player.getAbilities().flying = false;
        }
        if (!flight.canFly()) {
            if (inheritedVanillaFlight) {
                player.getAbilities().flying = true;
            }
            callbackInfo.cancel();
            return;
        }

        Vec3 velocityBeforePulse = player.getDeltaMovement();
        if (flyingBefore) {
            flight.setIsFlying(false, PlayerSet.ofNone());
        }
        flight.setIsFlying(true, PlayerSet.ofNone());
        TakeoffImpulse.Result impulse = TakeoffImpulse.plan(
                player,
                velocityBeforePulse,
                dimensionRecovery);
        if (impulse.changedFrom(velocityBeforePulse)) {
            player.setOnGround(false);
            player.setDeltaMovement(impulse.velocity());
        }
        WingsAc.NETWORK.sendMessage(new ServerboundControlFlyingMessage(true));
        if (dimensionRecovery) {
            ClientFlightRecoveryState.completeTakeoffRecovery(player);
        }
        PLAINCRAFT_LOGGER.info(
                "PlainCraft Wings client takeoff accepted: dimension={}, dimensionRecovery={}, recoveredVanillaFlight={}, flyingBefore={}, flyingAfter={}, impulse={}, targetSpeed={}, velocityBefore={}, velocityAfter={}, equipped={}",
                player.level().dimension().location(),
                dimensionRecovery,
                inheritedVanillaFlight,
                flyingBefore,
                flight.isFlying(),
                impulse.mode(),
                impulse.targetSpeed(),
                velocityBeforePulse,
                player.getDeltaMovement(),
                equippedWings);
        callbackInfo.cancel();
    }

    @Unique
    private static boolean plaincraft$isTeleportCameraRunning() {
        plaincraft$resolveTeleportReflection();
        if (plaincraft$isTeleportRunning == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(plaincraft$isTeleportRunning.invoke(null));
        } catch (IllegalAccessException | InvocationTargetException exception) {
            PLAINCRAFT_LOGGER.warn("Unable to read TwilightTeleport camera state", exception);
            return false;
        }
    }

    @Unique
    private static void plaincraft$cancelTeleportCamera() {
        if (plaincraft$cancelTeleport == null) {
            return;
        }
        try {
            plaincraft$cancelTeleport.invoke(null);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            PLAINCRAFT_LOGGER.warn("Unable to release TwilightTeleport camera state", exception);
        }
    }

    @Unique
    private static void plaincraft$resolveTeleportReflection() {
        if (plaincraft$teleportReflectionResolved) {
            return;
        }
        plaincraft$teleportReflectionResolved = true;
        try {
            Class<?> controller = Class.forName("net.ochibo.twilightteleport.TeleportCameraController");
            plaincraft$isTeleportRunning = controller.getMethod("isRunning");
            plaincraft$cancelTeleport = controller.getMethod("cancel");
        } catch (ClassNotFoundException | NoSuchMethodException exception) {
            plaincraft$isTeleportRunning = null;
            plaincraft$cancelTeleport = null;
        }
    }
}
