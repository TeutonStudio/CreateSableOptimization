package de.TeutonStudio.CreateSableOptimization.bridge;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Read by the RotationPropagator mixin. Mutated only on the logical server thread. */
public final class BridgeRegistry {
    private static final Map<KineticBlockEntity, Map<KineticBlockEntity, Float>> MODIFIERS = new IdentityHashMap<>();

    private BridgeRegistry() {}

    static void replace(List<GearBridgeManager.DirectedEdge> edges) {
        MODIFIERS.clear();
        for (GearBridgeManager.DirectedEdge edge : edges) {
            MODIFIERS.computeIfAbsent(edge.from(), ignored -> new IdentityHashMap<>())
                    .put(edge.to(), edge.modifier());
        }
    }

    public static Float modifier(KineticBlockEntity from, KineticBlockEntity to) {
        Map<KineticBlockEntity, Float> targets = MODIFIERS.get(from);
        return targets == null ? null : targets.get(to);
    }

    public static List<KineticBlockEntity> neighbours(KineticBlockEntity from) {
        Map<KineticBlockEntity, Float> targets = MODIFIERS.get(from);
        if (targets == null || targets.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(targets.keySet());
    }
}
