package de.TeutonStudio.CreateSableOptimization.bridge;

import com.simibubi.create.content.kinetics.base.IRotate;
import net.minecraft.core.Direction;
import org.joml.Vector3d;

/**
 * Reproduces Create 6.0.10 cog-to-cog ratios, but evaluates placement in global Sable space.
 * No shafts, belts, chain drives or gearboxes are bridged.
 */
public final class GearGeometry {
    // Docked physics should be nearly exact; the tolerance only absorbs constraint/render jitter.
    static final double POSITION_TOLERANCE = 0.14;
    static final double AXIS_PARALLEL_DOT = 0.9925;
    static final double AXIS_PERP_DOT = 0.12;

    private GearGeometry() {}

    public static float modifier(GearPose from, GearPose to) {
        if (from == null || to == null || from.gear() == to.gear()) {
            return 0;
        }
        if (from.subLevel() == to.subLevel()) {
            return 0; // Create already handles same-grid gears.
        }

        Vector3d delta = new Vector3d(
                to.center().x() - from.center().x(),
                to.center().y() - from.center().y(),
                to.center().z() - from.center().z()
        );

        double distanceSq = delta.lengthSquared();
        if (distanceSq > 2.55 || distanceSq < 0.60) {
            return 0;
        }

        double axesDot = Math.abs(from.axis().dot(to.axis()));

        // Small cog <-> small cog: adjacent centers, parallel axes, offset perpendicular to axis.
        if (from.small() && to.small() && !from.large() && !to.large()) {
            if (Math.abs(Math.sqrt(distanceSq) - 1.0) > POSITION_TOLERANCE) {
                return 0;
            }
            if (axesDot < AXIS_PARALLEL_DOT) {
                return 0;
            }
            if (Math.abs(delta.dot(from.axis())) > POSITION_TOLERANCE) {
                return 0;
            }
            return -1.0f;
        }

        // Large <-> large: Create requires perpendicular axes and one-block projection along each axis.
        if (from.large() && to.large()) {
            if (Math.abs(from.axis().dot(to.axis())) > AXIS_PERP_DOT) {
                return 0;
            }
            double a = delta.dot(from.axis());
            double b = delta.dot(to.axis());
            Vector3d residual = new Vector3d(delta)
                    .fma(-a, from.axis())
                    .fma(-b, to.axis());
            if (Math.abs(Math.abs(a) - 1.0) > POSITION_TOLERANCE
                    || Math.abs(Math.abs(b) - 1.0) > POSITION_TOLERANCE
                    || residual.length() > POSITION_TOLERANCE) {
                return 0;
            }
            return (a > 0) ^ (b > 0) ? -1.0f : 1.0f;
        }

        if (from.large() && isStrictSmall(to)) {
            return largeToSmall(from, to) ? -2.0f : 0.0f;
        }
        if (isStrictSmall(from) && to.large()) {
            return largeToSmall(to, from) ? -0.5f : 0.0f;
        }

        return 0;
    }

    private static boolean isStrictSmall(GearPose pose) {
        return pose.small() && !pose.large();
    }

    private static boolean largeToSmall(GearPose large, GearPose small) {
        if (Math.abs(large.axis().dot(small.axis())) < AXIS_PARALLEL_DOT) {
            return false;
        }

        Vector3d delta = new Vector3d(
                small.center().x() - large.center().x(),
                small.center().y() - large.center().y(),
                small.center().z() - large.center().z()
        );
        if (Math.abs(delta.dot(large.axis())) > POSITION_TOLERANCE) {
            return false;
        }

        Direction.Axis rotationAxis = rotationAxis(large);
        if (rotationAxis == null) {
            return false;
        }

        Direction.Axis first = null;
        Direction.Axis second = null;
        for (Direction.Axis axis : Direction.Axis.values()) {
            if (axis == rotationAxis) continue;
            if (first == null) first = axis; else second = axis;
        }
        if (first == null || second == null) {
            return false;
        }

        double firstProjection = Math.abs(delta.dot(large.basis(first)));
        double secondProjection = Math.abs(delta.dot(large.basis(second)));
        return Math.abs(firstProjection - 1.0) <= POSITION_TOLERANCE
                && Math.abs(secondProjection - 1.0) <= POSITION_TOLERANCE;
    }

    private static Direction.Axis rotationAxis(GearPose pose) {
        var state = pose.gear().getBlockState();
        if (!(state.getBlock() instanceof IRotate rotate)) {
            return null;
        }
        return rotate.getRotationAxis(state);
    }
}
