package de.TeutonStudio.CreateSableOptimization.bridge;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reconstructs the server's active virtual cog edges from synced docking state on the client.
 * Create derives a cog's visual tooth phase from its local BlockPos. A virtual edge joins two
 * independent coordinate grids, so the phase must instead be derived from Sable global space.
 */
public final class ClientGearBridgeManager {
    private static final Map<DockKey, List<Edge>> BY_DOCK = new HashMap<>();
    private static final Map<DockKey, Long> LAST_REFRESH_EPOCH = new HashMap<>();
    private static Map<BlockPos, Float> PHASE_CORRECTIONS = Map.of();

    private ClientGearBridgeManager() {}

    public static void tickDock(BlockEntity connector) {
        if (connector.getLevel() == null || !connector.getLevel().isClientSide()) {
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
            rebuildPhaseCorrections();
        }
    }

    public static void onGearRemoved(KineticBlockEntity gear) {
        boolean changed = false;
        for (Map.Entry<DockKey, List<Edge>> entry : BY_DOCK.entrySet()) {
            List<Edge> filtered = entry.getValue().stream()
                    .filter(edge -> edge.from().gear() != gear && edge.to().gear() != gear)
                    .toList();
            if (filtered.size() != entry.getValue().size()) {
                entry.setValue(filtered);
                changed = true;
            }
        }
        if (changed) {
            rebuildPhaseCorrections();
        }
    }

    /** Called by the Create visual mixin; absent entries keep Create's ordinary local phase. */
    public static float phaseCorrection(Vec3i localPosition) {
        return PHASE_CORRECTIONS.getOrDefault(
                new BlockPos(localPosition.getX(), localPosition.getY(), localPosition.getZ()),
                0.0f
        );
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

        Object sideA = Sable.HELPER.getContainingClient(a);
        Object sideB = Sable.HELPER.getContainingClient(b);
        if (sideA == sideB) {
            LAST_REFRESH_EPOCH.remove(key);
            if (BY_DOCK.remove(key) != null) {
                rebuildPhaseCorrections();
            }
            return;
        }

        List<GearPose> gearsA = new ArrayList<>();
        List<GearPose> gearsB = new ArrayList<>();
        for (KineticBlockEntity gear : ClientGearRegistry.snapshot(a.getLevel())) {
            GearPose pose = GearPose.ofClient(gear);
            if (pose == null) continue;
            if (pose.subLevel() == sideA) gearsA.add(pose);
            else if (pose.subLevel() == sideB) gearsB.add(pose);
        }

        Map<SpatialKey, List<GearPose>> rightBuckets = new HashMap<>();
        for (GearPose right : gearsB) {
            rightBuckets.computeIfAbsent(SpatialKey.of(right), ignored -> new ArrayList<>()).add(right);
        }

        List<Edge> edges = new ArrayList<>();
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
                            if (GearGeometry.modifier(left, right) != 0 && GearGeometry.modifier(right, left) != 0) {
                                edges.add(new Edge(left, right));
                                edges.add(new Edge(right, left));
                            }
                        }
                    }
                }
            }
        }

        List<Edge> previous = BY_DOCK.put(key, edges);
        if (!sameEdges(previous, edges)) {
            rebuildPhaseCorrections();
        }
    }

    private static boolean sameEdges(List<Edge> a, List<Edge> b) {
        return a != null && a.size() == b.size() && new HashSet<>(a).equals(new HashSet<>(b));
    }

    private static void rebuildPhaseCorrections() {
        Map<BlockPos, Float> next = new HashMap<>();
        Set<Edge> edges = new HashSet<>();
        for (List<Edge> group : BY_DOCK.values()) {
            edges.addAll(group);
        }
        for (Edge edge : edges) {
            addCorrection(next, edge.from());
        }
        PHASE_CORRECTIONS = Map.copyOf(next);
    }

    private static void addCorrection(Map<BlockPos, Float> corrections, GearPose pose) {
        Direction.Axis globalAxis = cardinalAxis(pose.axis());
        if (globalAxis == null) {
            return;
        }
        KineticBlockEntity gear = pose.gear();
        BlockPos globalPosition = BlockPos.containing(pose.center());
        float desiredGlobalOffset = KineticBlockEntityVisual.rotationOffset(
                gear.getBlockState(), globalAxis, globalPosition
        );
        Direction.Axis localAxis = ((com.simibubi.create.content.kinetics.base.IRotate) gear.getBlockState().getBlock())
                .getRotationAxis(gear.getBlockState());
        float localOffset = KineticBlockEntityVisual.rotationOffset(
                gear.getBlockState(), localAxis, gear.getBlockPos()
        );
        corrections.put(gear.getBlockPos().immutable(), desiredGlobalOffset - localOffset);
    }

    private static Direction.Axis cardinalAxis(org.joml.Vector3d vector) {
        double x = Math.abs(vector.x);
        double y = Math.abs(vector.y);
        double z = Math.abs(vector.z);
        if (x >= y && x >= z && x >= 0.9925) return Direction.Axis.X;
        if (y >= z && y >= 0.9925) return Direction.Axis.Y;
        if (z >= 0.9925) return Direction.Axis.Z;
        return null;
    }

    private record Edge(GearPose from, GearPose to) {}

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
