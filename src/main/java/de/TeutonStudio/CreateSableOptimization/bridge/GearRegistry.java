package de.TeutonStudio.CreateSableOptimization.bridge;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Tracks loaded Create cogwheel block entities without scanning chunks or sublevels.
 * Server-thread only by design.
 */
public final class GearRegistry {
    private static final Map<Level, Set<KineticBlockEntity>> GEARS = new WeakHashMap<>();

    private GearRegistry() {}

    public static void register(KineticBlockEntity be) {
        if (be.getLevel() == null || be.getLevel().isClientSide()) {
            return;
        }
        if (!isCog(be)) {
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
        GearBridgeManager.onGearRemoved(be);
    }

    public static List<KineticBlockEntity> snapshot(Level level) {
        Set<KineticBlockEntity> gears = GEARS.get(level);
        if (gears == null || gears.isEmpty()) {
            return List.of();
        }

        gears.removeIf(be -> be == null || be.isRemoved() || be.getLevel() != level || !isCog(be));
        return new ArrayList<>(gears);
    }

    public static boolean isCog(KineticBlockEntity be) {
        var state = be.getBlockState();
        return ICogWheel.isSmallCog(state) || ICogWheel.isLargeCog(state);
    }
}
