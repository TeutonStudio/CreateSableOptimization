package de.TeutonStudio.CreateSableOptimization.mixin.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import de.TeutonStudio.CreateSableOptimization.bridge.ClientGearBridgeManager;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces Create's local-grid tooth offset only for active CSO cross-sublevel cog edges. */
@Mixin(value = KineticBlockEntityVisual.class, remap = false)
public abstract class KineticBlockEntityVisualMixin {
    @Inject(method = "rotationOffset", at = @At("RETURN"), cancellable = true, remap = false)
    private static void cso$useGlobalCogPhase(
            BlockState state,
            Direction.Axis axis,
            Vec3i position,
            CallbackInfoReturnable<Float> cir
    ) {
        float correction = ClientGearBridgeManager.phaseCorrection(position);
        if (correction != 0.0f) {
            cir.setReturnValue(cir.getReturnValue() + correction);
        }
    }
}
