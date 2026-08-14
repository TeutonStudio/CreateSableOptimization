package de.TeutonStudio.CreateSableOptimization.mixin;

import de.TeutonStudio.CreateSableOptimization.bridge.GearBridgeManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.docking_connector.DockingConnectorBlockEntity", priority = 700, remap = false)
public abstract class DockingConnectorMixin {
    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void cso$refreshCogBridges(CallbackInfo ci) {
        BlockEntity self = (BlockEntity) (Object) this;
        if (self.getLevel() == null || self.getLevel().isClientSide()) return;
        long phase = Math.floorMod(self.getBlockPos().asLong(), 10L);
        if (self.getLevel().getGameTime() % 10L != phase) return;
        GearBridgeManager.tickDock(self);
    }

    @Inject(method = "unDock", at = @At("HEAD"), remap = false)
    private void cso$removeCogBridges(CallbackInfo ci) {
        GearBridgeManager.removeForConnector((BlockEntity) (Object) this);
    }
}
