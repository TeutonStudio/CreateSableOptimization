package de.TeutonStudio.CreateSableOptimization.mixin;

import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.TeutonStudio.CreateSableOptimization.bridge.BridgeRegistry;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = RotationPropagator.class, priority = 700)
public abstract class RotationPropagatorMixin {
    @Inject(method = "getRotationSpeedModifier", at = @At("HEAD"), cancellable = true, remap = false)
    private static void cso$virtualCogRatio(
            KineticBlockEntity from,
            KineticBlockEntity to,
            CallbackInfoReturnable<Float> cir
    ) {
        Float modifier = BridgeRegistry.modifier(from, to);
        if (modifier != null) {
            cir.setReturnValue(modifier);
        }
    }

    @Inject(method = "getConnectedNeighbours", at = @At("RETURN"), cancellable = true, remap = false)
    private static void cso$appendVirtualCogNeighbours(
            KineticBlockEntity be,
            CallbackInfoReturnable<List<KineticBlockEntity>> cir
    ) {
        List<KineticBlockEntity> result = new ArrayList<>(cir.getReturnValue());
        for (KineticBlockEntity neighbour : BridgeRegistry.neighbours(be)) {
            if (!result.contains(neighbour) && !neighbour.isRemoved()) {
                result.add(neighbour);
            }
        }
        cir.setReturnValue(result);
    }

    @Inject(method = "getPotentialNeighbourLocations", at = @At("RETURN"), cancellable = true, remap = false)
    private static void cso$appendVirtualCogPositions(
            KineticBlockEntity be,
            CallbackInfoReturnable<List<BlockPos>> cir
    ) {
        List<BlockPos> result = new ArrayList<>(cir.getReturnValue());
        for (KineticBlockEntity neighbour : BridgeRegistry.neighbours(be)) {
            BlockPos pos = neighbour.getBlockPos();
            if (!result.contains(pos)) {
                result.add(pos);
            }
        }
        cir.setReturnValue(result);
    }
}
