package de.TeutonStudio.CreateSableOptimization.bridge;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Global-space geometry of a cogwheel living either in the world grid or a Sable sublevel. */
public record GearPose(
        KineticBlockEntity gear,
        Vec3 center,
        Vector3d axis,
        Vector3d localX,
        Vector3d localY,
        Vector3d localZ,
        boolean small,
        boolean large,
        Object subLevel
) {
    public static GearPose of(KineticBlockEntity gear) {
        var state = gear.getBlockState();
        if (!(state.getBlock() instanceof IRotate rotate)) {
            return null;
        }

        Vec3 localCenter = gear.getBlockPos().getCenter();
        Object containing = Sable.HELPER.getContaining(gear);
        Vec3 globalCenter = localCenter;
        Quaterniond orientation = new Quaterniond();

        var subLevel = Sable.HELPER.getContaining(gear.getLevel(), localCenter);
        if (subLevel != null) {
            var logicalPose = subLevel.logicalPose();
            globalCenter = logicalPose.transformPosition(localCenter);
            orientation = new Quaterniond(logicalPose.orientation());
        }

        Direction.Axis rotationAxis = rotate.getRotationAxis(state);
        Vector3d x = orientation.transform(new Vector3d(1, 0, 0)).normalize();
        Vector3d y = orientation.transform(new Vector3d(0, 1, 0)).normalize();
        Vector3d z = orientation.transform(new Vector3d(0, 0, 1)).normalize();
        Vector3d axis = switch (rotationAxis) {
            case X -> new Vector3d(x);
            case Y -> new Vector3d(y);
            case Z -> new Vector3d(z);
        };

        return new GearPose(
                gear,
                globalCenter,
                axis,
                x,
                y,
                z,
                ICogWheel.isSmallCog(state),
                ICogWheel.isLargeCog(state),
                containing
        );
    }

    public Vector3d basis(Direction.Axis axis) {
        return switch (axis) {
            case X -> localX;
            case Y -> localY;
            case Z -> localZ;
        };
    }
}
