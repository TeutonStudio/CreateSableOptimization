package de.TeutonStudio.CreateSableOptimization;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** These targets use reflection or Mixin strings, so Kotlin compilation cannot check them. */
class DependencyCompatibilityTest {
    private static final String DOCK = "dev/simulated_team/simulated/content/blocks/docking_connector/DockingConnectorBlockEntity";
    private static final String KINETIC = "Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;";

    @Test
    void simulatedDockingApiRemainsPublicAndCompatible() throws IOException {
        Map<String, Integer> methods = methods(DOCK);
        for (String signature : new String[]{"getOtherConnector()L" + DOCK + ";", "isLocked()Z", "tick()V", "unDock()V"}) {
            assertTrue(methods.containsKey(signature), "Missing Simulated docking method: " + signature);
            assertTrue((methods.get(signature) & Opcodes.ACC_PUBLIC) != 0, signature + " must be public");
            assertEquals(0, methods.get(signature) & Opcodes.ACC_STATIC, signature + " must be an instance method");
        }
    }

    @Test
    void createKineticMixinTargetsKeepTheirSignatures() throws IOException {
        Map<String, Integer> methods = methods("com/simibubi/create/content/kinetics/RotationPropagator");
        for (String signature : new String[]{
                "getRotationSpeedModifier(" + KINETIC + KINETIC + ")F",
                "getConnectedNeighbours(" + KINETIC + ")Ljava/util/List;",
                "getPotentialNeighbourLocations(" + KINETIC + ")Ljava/util/List;"}) {
            assertTrue(methods.containsKey(signature), "Missing Create kinetic method: " + signature);
            assertTrue((methods.get(signature) & Opcodes.ACC_STATIC) != 0, signature + " must be static");
        }
    }

    @Test
    void createClientPhaseMixinTargetKeepsItsSignature() throws IOException {
        Map<String, Integer> methods = methods("com/simibubi/create/content/kinetics/base/KineticBlockEntityVisual");
        String signature = "rotationOffset(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction$Axis;Lnet/minecraft/core/Vec3i;)F";
        assertTrue(methods.containsKey(signature), "Missing Create rendering method: " + signature);
        assertTrue((methods.get(signature) & Opcodes.ACC_STATIC) != 0);
    }

    private static Map<String, Integer> methods(String className) throws IOException {
        Map<String, Integer> result = new HashMap<>();
        int matches = 0;
        for (String file : System.getProperty("cso.compatibilityJars").split(Pattern.quote(File.pathSeparator))) {
            try (JarFile jar = new JarFile(Path.of(file).toFile())) {
                var entry = jar.getJarEntry(className + ".class");
                if (entry == null) continue;
                matches++;
                try (var stream = jar.getInputStream(entry)) {
                    new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override
                        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                            result.put(name + descriptor, access);
                            return null;
                        }
                    }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                }
            }
        }
        assertEquals(1, matches, "Expected exactly one compile dependency containing " + className);
        return result;
    }
}
