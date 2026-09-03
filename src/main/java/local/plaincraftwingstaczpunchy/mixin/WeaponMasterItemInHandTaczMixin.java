package local.plaincraftwingstaczpunchy.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * WeaponMaster reuses the vanilla held-item layer for its third-person display.
 * That layer must not run for local TACZ workbench items while the camera is first person.
 */
@Mixin(ItemInHandLayer.class)
abstract class WeaponMasterItemInHandTaczMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void plaincraft$hideExtraWeaponMasterTaczLayer(
            LivingEntity entity,
            ItemStack stack,
            ItemDisplayContext context,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight,
            CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != entity
                || !minecraft.options.getCameraType().isFirstPerson()
                || !isTaczWorkbench(stack)) {
            return;
        }
        ci.cancel();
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
}
