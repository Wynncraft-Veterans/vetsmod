package org.wynnvets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.DirectMethodHandleDesc;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.wynnvets.subsystem.Subsystem;

/**
 * Fails the build on a hook that could crash the game when a Wynntils update removes something it
 * uses. A missing class or method arrives as a {@code LinkageError}, which neither Fabric nor the
 * game catches, so each mixin injector and each Fabric callback runs its body through its part of
 * {@link Subsystem}, which switches the part off instead. So does each handler of a Wynntils event:
 * Wynntils catches there, but then skips the event's later listeners, and the player hears nothing.
 *
 * <p>It reads source text. Every hook needs a call to a guard in its body, and the exempt lists
 * name the files that guard themselves another way, each with its reason. An entry that is no
 * longer needed fails too. What runs in front of the guard is not checked.</p>
 *
 * <p>The last test reads the compiled classes instead, for what the JVM would load before the guard
 * runs.</p>
 */
class SubsystemTripwireTest {

    private static final Pattern GUARD =
            Pattern.compile("\\bSubsystem\\.[A-Z_]+\\s*\\.(start|run|call|cleanUp|attempt)\\(");

    /** The guards, and {@code CommandRegistry.mount}, which hands its lambda to one. */
    private static final Set<String> GUARDS =
            Set.of("start", "run", "call", "cleanUp", "attempt", "mount");

    /** Its name as the class files spell it. */
    private static final String SUBSYSTEM = Subsystem.class.getName().replace('.', '/');

    private static final Set<String> EXEMPT_MIXINS =
            Set.of(
                    // InterceptGuard guards, and answers for a command that failed.
                    "GuildChatCommandMixin.java",
                    // The third injector only hands on the border that the second one chose.
                    "LegacyItemTooltipMixin.java",
                    // Both injectors go through vetsmod$applyOverride, which guards.
                    "NametagMixin.java",
                    // ExtrasPanorama catches for itself, since a failed draw must fall back to the
                    // game's own panorama.
                    "PanoramaRendererMixin.java",
                    // RetroGuard guards, in the class each calls.
                    "RetroContainerBackgroundMixin.java",
                    "RetroEffectsInInventoryMixin.java",
                    "RetroHoveredSlotMixin.java",
                    "RetroItemModelResolverMixin.java",
                    "RetroSlotWidgetMixin.java",
                    // RetroPackInjector catches for itself, since it must hand the reload its
                    // packs.
                    "RetroResourceReloadMixin.java");

    private static final Set<String> EXEMPT_CALLBACKS =
            Set.of(
                    // RetroGuard guards. A part switched off whole would take vanilla's hearts and
                    // food, which these replace, with it.
                    "RetroHud.java",
                    // Tells the player, so it must work when a part does not. It uses nothing of
                    // Wynntils'.
                    "SubsystemNotice.java",
                    // Each step of onClientStarted is guarded.
                    "VetsmodClient.java");

    private static final Set<String> EXEMPT_SUBSCRIBERS =
            Set.of(
                    // Act only in a run of /wv distribute's, which one that fails ends.
                    "GuildLogWalker.java",
                    "GuildManageOpener.java",
                    "MemberSlotPresser.java",
                    "MembersListSearcher.java",
                    "MembersListWalker.java",
                    // Every handler goes through captureAndSchedule, which guards.
                    "PartyRosterListener.java",
                    // RetroGuard guards, in the class each calls.
                    "RetroActionBarListener.java",
                    "RetroContainerTitleListener.java",
                    "RetroSlotIconListener.java",
                    "RetroSlotListener.java");

    @Test
    void everyMixinInjectorIsGuarded() throws IOException {
        SourceTree.checkHooks(
                SourceTree.CLIENT.resolve("mixin"),
                SourceTree.INJECTOR,
                GUARD,
                EXEMPT_MIXINS,
                true,
                "run the body through its Subsystem");
    }

    @Test
    void everyFabricCallbackIsGuarded() throws IOException {
        SourceTree.checkHooks(
                SourceTree.CLIENT,
                SourceTree.FABRIC_CALLBACK,
                GUARD,
                EXEMPT_CALLBACKS,
                true,
                "run the body through its Subsystem");
    }

    @Test
    void everyWynntilsSubscriberIsGuarded() throws IOException {
        SourceTree.checkHooks(
                SourceTree.CLIENT,
                SourceTree.SUBSCRIBER,
                GUARD,
                EXEMPT_SUBSCRIBERS,
                true,
                "run the body through its Subsystem");
    }

    @Test
    void whatAGuardIsHandedLoadsNothingOfWynntils() throws Exception {
        Path classes =
                Path.of(
                        Subsystem.class
                                .getProtectionDomain()
                                .getCodeSource()
                                .getLocation()
                                .toURI());
        List<String> hits = new ArrayList<>();
        int guarded = 0;
        try (Stream<Path> walk = Files.walk(classes)) {
            for (Path file : walk.filter(p -> p.toString().endsWith(".class")).toList()) {
                ClassModel owner = ClassFile.of().parse(file);
                for (MethodModel method : owner.methods()) guarded += check(owner, method, hits);
            }
        }
        assertEquals(List.of(), hits);
        assertTrue(guarded > 100, "found only " + guarded + " guarded lambdas");
    }

    /** Adds what is wrong with each lambda {@code method} hands to a guard, and counts them. */
    private static int check(ClassModel owner, MethodModel method, List<String> hits) {
        if (method.code().isEmpty()) return 0;
        String self = owner.thisClass().asInternalName();
        int guarded = 0;
        InvokeDynamicInstruction lambda = null;
        for (CodeElement element : method.code().get()) {
            if (element instanceof InvokeDynamicInstruction made && isHook(made)) lambda = made;
            if (!(element instanceof InvokeInstruction call) || lambda == null) continue;
            String target = call.owner().asInternalName();
            if (!target.equals(SUBSYSTEM) && !target.equals(self)) continue;
            if (!GUARDS.contains(call.name().stringValue())) continue;
            guarded++;
            String where = self + "." + method.methodName().stringValue() + ": ";
            DirectMethodHandleDesc body = (DirectMethodHandleDesc) lambda.bootstrapArgs().get(1);
            if (!body.methodName().startsWith("lambda$")) {
                hits.add(where + "pass a lambda, not a reference to " + body.methodName());
            }
            // The return type, and the captured values this method was not itself given.
            List<ClassDesc> types = new ArrayList<>(lambda.typeSymbol().parameterList());
            types.removeAll(method.methodTypeSymbol().parameterList());
            types.add(((MethodTypeDesc) lambda.bootstrapArgs().get(2)).returnType());
            for (ClassDesc type : types) {
                if (type.descriptorString().contains("com/wynntils/")) {
                    hits.add(where + "its lambda returns or captures " + type.displayName());
                }
            }
            lambda = null;
        }
        return guarded;
    }

    private static boolean isHook(InvokeDynamicInstruction made) {
        String type = made.typeSymbol().returnType().displayName();
        return type.equals("Runnable") || type.equals("Supplier");
    }
}
