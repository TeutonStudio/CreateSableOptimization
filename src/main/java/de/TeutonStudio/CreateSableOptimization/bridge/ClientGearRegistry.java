package de.TeutonStudio.CreateSableOptimization.bridge;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Client-side counterpart of {@link GearRegistry}, used only to correct rendered tooth phase. */
public final class ClientGearRegistry {
    private static final Map<Level, Set<KineticBlockEntity>> GEARS = new WeakHashMap<>();

    private ClientGearRegistry() {}

    public static void register(KineticBlockEntity be) {
        if (be.getLevel() == null || !be.getLevel().isClientSide() || !GearRegistry.isCog(be)) {
            return;
        }
        GEARS.computeIfAbsent(be.getLevel(), ignored -> Collections.newSetFromMap(new IdentityHashMap<>()))
                .add(be);
    }

    public static void unregister(KineticBlockEntity be) {
        Level level = be.getLevel();
        if (level == null) {
            return;
        }
        Set<KineticBlockEntity> gears = GEARS.get(level);
        if (gears != null) {
            gears.remove(be);
            if (gears.isEmpty()) {
                GEARS.remove(level);
            }
        }
        ClientGearBridgeManager.onGearRemoved(be);
    }

    public static List<KineticBlockEntity> snapshot(Level level) {
        Set<KineticBlockEntity> gears = GEARS.get(level);
        if (gears == null || gears.isEmpty()) {
            return List.of();
        }
        gears.removeIf(be -> be == null || be.isRemoved() || be.getLevel() != level || !GearRegistry.isCog(be));
        return new ArrayList<>(gears);
    }
}
