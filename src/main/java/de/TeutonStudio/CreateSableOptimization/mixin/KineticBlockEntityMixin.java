package de.TeutonStudio.CreateSableOptimization.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.TeutonStudio.CreateSableOptimization.bridge.GearRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KineticBlockEntity.class, priority = 700)
public abstract class KineticBlockEntityMixin {
    @Inject(method = "initialize", at = @At("TAIL"), remap = false)
    private void cso$registerCogwheel(CallbackInfo ci) {
        GearRegistry.register((KineticBlockEntity) (Object) this);
    }

    @Inject(method = "remove", at = @At("HEAD"), remap = false)
    private void cso$unregisterCogwheel(CallbackInfo ci) {
        GearRegistry.unregister((KineticBlockEntity) (Object) this);
    }
}
