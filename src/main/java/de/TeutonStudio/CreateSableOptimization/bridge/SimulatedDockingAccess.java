package de.TeutonStudio.CreateSableOptimization.bridge;

import de.TeutonStudio.CreateSableOptimization.CreateSableOptimization;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reflection isolates CSO from Simulated's implementation classes at compile time.
 * The runtime dependency is still mandatory; this only reduces binary coupling and mixin conflicts.
 */
final class SimulatedDockingAccess {
    private static final Map<Class<?>, Accessors> CACHE = new ConcurrentHashMap<>();

    private SimulatedDockingAccess() {}

    static BlockEntity other(BlockEntity connector) {
        try {
            Object value = accessors(connector).getOtherConnector.invoke(connector);
            return value instanceof BlockEntity be ? be : null;
        } catch (ReflectiveOperationException | IllegalStateException ex) {
            CreateSableOptimization.LOGGER.error("Failed to query Simulated docking peer", ex);
            return null;
        }
    }

    static boolean locked(BlockEntity connector) {
        try {
            return Boolean.TRUE.equals(accessors(connector).isLocked.invoke(connector));
        } catch (ReflectiveOperationException | IllegalStateException ex) {
            CreateSableOptimization.LOGGER.error("Failed to query Simulated docking lock state", ex);
            return false;
        }
    }

    private static Accessors accessors(BlockEntity connector) {
        return CACHE.computeIfAbsent(connector.getClass(), type -> {
            try {
                Method getOther = type.getMethod("getOtherConnector");
                Method isLocked = type.getMethod("isLocked");
                getOther.setAccessible(true);
                isLocked.setAccessible(true);
                return new Accessors(getOther, isLocked);
            } catch (ReflectiveOperationException | IllegalStateException ex) {
                throw new IllegalStateException("Unsupported Simulated DockingConnectorBlockEntity API: " + type.getName(), ex);
            }
        });
    }

    private record Accessors(Method getOtherConnector, Method isLocked) {}
}
