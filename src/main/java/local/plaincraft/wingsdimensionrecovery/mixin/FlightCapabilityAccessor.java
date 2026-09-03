package local.plaincraft.wingsdimensionrecovery.mixin;

import net.minecraft.world.entity.player.Player;
import official.qinglizuiyue.wingsac.flight.FlightCapability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = FlightCapability.class, remap = false)
public interface FlightCapabilityAccessor {
    @Accessor("equipmentManaged")
    boolean plaincraft$isEquipmentManaged();

    @Accessor("equipmentManaged")
    void plaincraft$setEquipmentManaged(boolean equipmentManaged);

    @Invoker("synchronizeEquippedWings")
    void plaincraft$synchronizeEquippedWings(Player player);
}
