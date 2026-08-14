package de.TeutonStudio.CreateSableOptimization.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import de.TeutonStudio.CreateSableOptimization.bridge.ClientGearRegistry;
import de.TeutonStudio.CreateSableOptimization.bridge.GearRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KineticBlockEntity.class, priority = 700)
public abstract class KineticBlockEntityMixin {
    @Inject(method = "initialize", at = @At("TAIL"), remap = false)
    private void cso$registerCogwheel(CallbackInfo ci) {
        KineticBlockEntity self = (KineticBlockEntity) (Object) this;
        if (self.getLevel() != null && self.getLevel().isClientSide()) {
            ClientGearRegistry.register(self);
        } else {
            GearRegistry.register(self);
        }
    }

    @Inject(method = "remove", at = @At("HEAD"), remap = false)
    private void cso$unregisterCogwheel(CallbackInfo ci) {
        KineticBlockEntity self = (KineticBlockEntity) (Object) this;
        if (self.getLevel() != null && self.getLevel().isClientSide()) {
            ClientGearRegistry.unregister(self);
        } else {
            GearRegistry.unregister(self);
        }
    }
}
