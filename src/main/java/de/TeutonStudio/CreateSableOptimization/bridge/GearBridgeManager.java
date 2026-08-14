package de.TeutonStudio.CreateSableOptimization.bridge;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Maintains virtual Create kinetic edges for every currently locked docking pair. */
public final class GearBridgeManager {
    private static final Map<DockKey, List<DirectedEdge>> BY_DOCK = new HashMap<>();
    private static final Map<DockKey, Long> LAST_REFRESH_EPOCH = new HashMap<>();
    private static List<DirectedEdge> ACTIVE = List.of();

    private GearBridgeManager() {}

    public static void tickDock(BlockEntity connector) {
        if (connector.getLevel() == null || connector.getLevel().isClientSide()) {
            return;
        }

        BlockEntity other = SimulatedDockingAccess.other(connector);
        if (other == null || !SimulatedDockingAccess.locked(connector) || !SimulatedDockingAccess.locked(other)) {
            removeForConnector(connector);
            return;
        }

        refresh(connector, other);
    }

    public static void removeForConnector(BlockEntity connector) {
        boolean changed = BY_DOCK.keySet().removeIf(key -> key.contains(connector));
        LAST_REFRESH_EPOCH.keySet().removeIf(key -> key.contains(connector));
        if (changed) {
            rebuildActive();
        }
    }

    public static void onGearRemoved(KineticBlockEntity gear) {
        boolean changed = false;
        for (Map.Entry<DockKey, List<DirectedEdge>> entry : BY_DOCK.entrySet()) {
            List<DirectedEdge> filtered = entry.getValue().stream()
                    .filter(edge -> edge.from() != gear && edge.to() != gear)
                    .toList();
            if (filtered.size() != entry.getValue().size()) {
                entry.setValue(filtered);
                changed = true;
            }
        }
        if (changed) {
            rebuildActive();
        }
    }

    private static void refresh(BlockEntity a, BlockEntity b) {
        if (a.getLevel() != b.getLevel()) {
            removeForConnector(a);
            return;
        }

        DockKey key = new DockKey(a, b);
        long refreshEpoch = a.getLevel().getGameTime() / 10L;
        Long previousEpoch = LAST_REFRESH_EPOCH.put(key, refreshEpoch);
        if (previousEpoch != null && previousEpoch == refreshEpoch) {
            return;
        }

        Object sideA = Sable.HELPER.getContaining(a);
        Object sideB = Sable.HELPER.getContaining(b);
        if (sideA == sideB) {
            LAST_REFRESH_EPOCH.remove(key);
            if (BY_DOCK.remove(key) != null) {
                rebuildActive();
            }
            return;
        }

        List<GearPose> gearsA = new ArrayList<>();
        List<GearPose> gearsB = new ArrayList<>();
        for (KineticBlockEntity gear : GearRegistry.snapshot(a.getLevel())) {
            GearPose pose = GearPose.of(gear);
            if (pose == null) continue;
            if (pose.subLevel() == sideA) gearsA.add(pose);
            else if (pose.subLevel() == sideB) gearsB.add(pose);
        }

        // Spatially bucket the opposite side. Valid Create cog contacts are at most sqrt(2) blocks
        // apart, so 2-block cells plus the 26 neighbouring cells cover every candidate while
        // avoiding O(n*m) scans on large TerrArchitecture vehicles.
        Map<SpatialKey, List<GearPose>> rightBuckets = new HashMap<>();
        for (GearPose right : gearsB) {
            rightBuckets.computeIfAbsent(SpatialKey.of(right), ignored -> new ArrayList<>()).add(right);
        }

        List<DirectedEdge> edges = new ArrayList<>();
        for (GearPose left : gearsA) {
            SpatialKey origin = SpatialKey.of(left);
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        List<GearPose> candidates = rightBuckets.get(origin.offset(x, y, z));
                        if (candidates == null) continue;
                        for (GearPose right : candidates) {
                            double dx = right.center().x() - left.center().x();
                            double dy = right.center().y() - left.center().y();
                            double dz = right.center().z() - left.center().z();
                            double distanceSq = dx * dx + dy * dy + dz * dz;
                            if (distanceSq < 0.60 || distanceSq > 2.55) continue;

                            float lr = GearGeometry.modifier(left, right);
                            float rl = GearGeometry.modifier(right, left);
                            if (lr != 0 && rl != 0) {
                                edges.add(new DirectedEdge(left.gear(), right.gear(), lr));
                                edges.add(new DirectedEdge(right.gear(), left.gear(), rl));
                            }
                        }
                    }
                }
            }
        }

        List<DirectedEdge> previous = BY_DOCK.put(key, edges);
        if (!sameEdges(previous, edges)) {
            rebuildActive();
        }
    }

    private static boolean sameEdges(List<DirectedEdge> a, List<DirectedEdge> b) {
        if (a == null || a.size() != b.size()) return false;
        return new HashSet<>(a).equals(new HashSet<>(b));
    }

    private static void rebuildActive() {
        List<DirectedEdge> next = deduplicate(BY_DOCK.values());
        Set<DirectedEdge> oldSet = new HashSet<>(ACTIVE);
        Set<DirectedEdge> newSet = new HashSet<>(next);
        if (oldSet.equals(newSet)) return;

        Set<KineticBlockEntity> changed = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (DirectedEdge edge : oldSet) {
            if (!newSet.contains(edge)) {
                changed.add(edge.from());
                changed.add(edge.to());
            }
        }
        for (DirectedEdge edge : newSet) {
            if (!oldSet.contains(edge)) {
                changed.add(edge.from());
                changed.add(edge.to());
            }
        }

        // Detach while the old virtual edges still exist so Create can propagate missing sources correctly.
        for (KineticBlockEntity gear : changed) {
            if (valid(gear)) {
                gear.detachKinetics();
            }
        }

        BridgeRegistry.replace(next);
        ACTIVE = List.copyOf(next);

        // If a removed virtual edge was the direct source, invalidate it before re-attaching.
        for (KineticBlockEntity gear : changed) {
            if (!valid(gear)) continue;
            if (gear.hasSource()) {
                BlockPos source = gear.source;
                boolean stillVirtual = BridgeRegistry.neighbours(gear).stream()
                        .anyMatch(neighbour -> neighbour.getBlockPos().equals(source));
                boolean wasRemovedVirtual = oldSet.stream()
                        .anyMatch(edge -> edge.from() == gear && edge.to().getBlockPos().equals(source) && !newSet.contains(edge));
                if (wasRemovedVirtual && !stillVirtual) {
                    gear.removeSource();
                }
            }
        }

        for (KineticBlockEntity gear : changed) {
            if (valid(gear)) {
                gear.attachKinetics();
            }
        }
    }

    private static boolean valid(KineticBlockEntity gear) {
        return gear != null && !gear.isRemoved() && gear.getLevel() != null && !gear.getLevel().isClientSide();
    }

    private static List<DirectedEdge> deduplicate(Iterable<List<DirectedEdge>> groups) {
        List<DirectedEdge> result = new ArrayList<>();
        Set<DirectedEdge> seen = new HashSet<>();
        for (List<DirectedEdge> group : groups) {
            for (DirectedEdge edge : group) {
                if (seen.add(edge)) result.add(edge);
            }
        }
        return result;
    }

    private record SpatialKey(int x, int y, int z) {
        private static final double CELL_SIZE = 2.0;

        static SpatialKey of(GearPose pose) {
            return new SpatialKey(
                    (int) Math.floor(pose.center().x() / CELL_SIZE),
                    (int) Math.floor(pose.center().y() / CELL_SIZE),
                    (int) Math.floor(pose.center().z() / CELL_SIZE)
            );
        }

        SpatialKey offset(int dx, int dy, int dz) {
            return new SpatialKey(x + dx, y + dy, z + dz);
        }
    }

    public record DirectedEdge(KineticBlockEntity from, KineticBlockEntity to, float modifier) {}

    private static final class DockKey {
        private final BlockEntity a;
        private final BlockEntity b;

        private DockKey(BlockEntity a, BlockEntity b) {
            this.a = a;
            this.b = b;
        }

        boolean contains(BlockEntity value) {
            return a == value || b == value;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof DockKey other)) return false;
            return (a == other.a && b == other.b) || (a == other.b && b == other.a);
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(a) ^ System.identityHashCode(b);
        }
    }
}
