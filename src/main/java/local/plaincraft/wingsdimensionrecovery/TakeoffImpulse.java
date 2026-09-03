package local.plaincraft.wingsdimensionrecovery;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import official.qinglizuiyue.wingsac.WingsAc;
import official.qinglizuiyue.wingsac.config.ServerConfig;

public final class TakeoffImpulse {
    private static final double GROUNDED_LIFT_SPEED = 0.18;
    private static final double RECOVERY_VERTICAL_SPEED = 0.32;
    private static final double RECOVERY_SPEED_MARGIN = 0.05;
    private static final double MINIMUM_RECOVERY_SPEED = 0.90;
    private static final double GROUNDED_MAX_SPEED_SQUARED = 0.04;

    private TakeoffImpulse() {
    }

    public static Result plan(Player player, Vec3 velocity, boolean dimensionRecovery) {
        ServerConfig config = WingsAc.CONFIG.get(ServerConfig.class);
        if (dimensionRecovery && config.flightModel == ServerConfig.FlightModel.AERODYNAMIC) {
            double recoverySpeed = Math.max(
                    MINIMUM_RECOVERY_SPEED,
                    Math.max(config.stallSpeed + 0.01, config.stallRecoverySpeed)
                            + RECOVERY_SPEED_MARGIN);
            return aerodynamicRecovery(player, velocity, recoverySpeed);
        }

        if (player.onGround() && velocity.lengthSqr() < GROUNDED_MAX_SPEED_SQUARED) {
            Vec3 lifted = new Vec3(
                    velocity.x,
                    Math.max(velocity.y, GROUNDED_LIFT_SPEED),
                    velocity.z);
            return new Result(lifted, Mode.GROUNDED, GROUNDED_LIFT_SPEED);
        }

        return new Result(velocity, Mode.NONE, 0.0);
    }

    private static Result aerodynamicRecovery(Player player, Vec3 velocity, double recoverySpeed) {
        double verticalSpeed = Math.max(velocity.y, RECOVERY_VERTICAL_SPEED);
        Vec3 horizontal = new Vec3(velocity.x, 0.0, velocity.z);
        double requiredHorizontalSquared = Math.max(
                0.0,
                recoverySpeed * recoverySpeed - verticalSpeed * verticalSpeed);

        if (horizontal.lengthSqr() < requiredHorizontalSquared) {
            Vec3 lookHorizontal = new Vec3(
                    player.getLookAngle().x,
                    0.0,
                    player.getLookAngle().z);
            if (lookHorizontal.lengthSqr() < 1.0E-6) {
                double yaw = Math.toRadians(player.getYRot());
                lookHorizontal = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
            }
            horizontal = lookHorizontal.normalize().scale(Math.sqrt(requiredHorizontalSquared));
        }

        return new Result(
                new Vec3(horizontal.x, verticalSpeed, horizontal.z),
                Mode.DIMENSION_RECOVERY,
                recoverySpeed);
    }

    public enum Mode {
        NONE,
        GROUNDED,
        DIMENSION_RECOVERY
    }

    public record Result(Vec3 velocity, Mode mode, double targetSpeed) {
        public boolean changedFrom(Vec3 previous) {
            return !velocity.equals(previous);
        }
    }
}
