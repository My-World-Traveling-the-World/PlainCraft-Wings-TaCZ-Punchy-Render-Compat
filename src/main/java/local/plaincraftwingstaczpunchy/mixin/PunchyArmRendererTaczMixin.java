package local.plaincraftwingstaczpunchy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;

/**
 * During Wings flight, TACZ owns first-person rendering for its own items.
 * Punchy rendering the same arm/item path creates the visible duplicate layer.
 */
@Pseudo
@Mixin(targets = "punchy/client/render/PunchyArmRenderer", remap = false, priority = 2000)
abstract class PunchyArmRendererTaczMixin {
    private static volatile Method plaincraft$isLocalPlayerFlying;
    private static volatile Method plaincraft$getGunOrNull;

    /**
     * Punchy's flight branch can emit the offhand before either lower-level
     * renderArm hook is reached. At this entry point TaCZ must be the sole
     * first-person renderer for its own gun while Wings flight is active.
     */
    @Inject(method = "renderFirstPerson", at = @At("HEAD"), cancellable = true, remap = false)
    private static void plaincraft$skipPunchyFirstPersonDuringWingTaczFlight(
            ItemInHandRenderer renderer,
            LocalPlayer player,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight,
            CallbackInfo ci) {
        if (shouldLetTaczRenderAlone(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderArm", at = @At("HEAD"), cancellable = true, remap = false)
    private static void plaincraft$skipDuplicateArmDuringWingTaczFlight(
            PlayerModel<?> model,
            AbstractClientPlayer player,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight,
            ResourceLocation texture,
            boolean slim,
            float partialTick,
            CallbackInfo ci) {
        if (shouldLetTaczRenderAlone(player)) {
            ci.cancel();
        }
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true, remap = false)
    private static void plaincraft$skipDuplicateItemDuringWingTaczFlight(
            ItemInHandRenderer renderer,
            PlayerModel<?> model,
            LocalPlayer player,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight,
            Matrix4f armWorld,
            ModelPart armPart,
            ModelPart sleevePart,
            ModelPart itemPart,
            float partialTick,
            CallbackInfo ci) {
        if (shouldLetTaczRenderAlone(player)) {
            ci.cancel();
        }
    }

    private static boolean shouldLetTaczRenderAlone(AbstractClientPlayer player) {
        return player != null
                && player.isLocalPlayer()
                && isWingFlightActive()
                && (isTaczGunOrWorkbench(player.getMainHandItem())
                || isTaczGunOrWorkbench(player.getOffhandItem()));
    }

    private static boolean isTaczGunOrWorkbench(ItemStack stack) {
        return isTaczGun(stack) || isTaczWorkbench(stack);
    }

    private static boolean isTaczGun(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        try {
            Method method = plaincraft$getGunOrNull;
            if (method == null) {
                Class<?> gunApi = Class.forName("com.tacz.guns.api.item.IGun");
                method = gunApi.getMethod("getIGunOrNull", ItemStack.class);
                plaincraft$getGunOrNull = method;
            }
            return method.invoke(null, stack) != null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    private static boolean isTaczWorkbench(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !"tacz".equals(id.getNamespace())) {
            return false;
        }
        return switch (id.getPath()) {
            case "gun_smith_table", "workbench_a", "workbench_b", "workbench_c" -> true;
            default -> false;
        };
    }

    private static boolean isWingFlightActive() {
        try {
            Method method = plaincraft$isLocalPlayerFlying;
            if (method == null) {
                Class<?> handler = Class.forName("official.qinglizuiyue.wingsac.client.handler.ClientEventHandler");
                method = handler.getMethod("isLocalPlayerFlying");
                plaincraft$isLocalPlayerFlying = method;
            }
            return Boolean.TRUE.equals(method.invoke(null));
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }
}
