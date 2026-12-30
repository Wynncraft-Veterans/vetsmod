package org.wynnvets.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wynntils.mc.extension.EntityExtension;
import com.wynntils.mc.extension.EntityRenderStateExtension;
import com.wynntils.utils.colors.CustomColor;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** {@link BetaCompat}, against stand-ins and against the Wynntils on the test classpath. */
class BetaCompatTest {

    // BEGIN PATCH(wynntils-beta7-compat): TODO: once 5.0.0-beta.8 is the minimum Wynntils, delete
    // this block.
    private static final MethodType RETURNS_STRING = MethodType.methodType(String.class);

    /** An extension as Wynntils had it up to beta.7. */
    public interface OldExtension {
        String getName();
    }

    /** The same extension after beta.7. */
    public interface NewExtension {
        String wynntils$getName();
    }

    @Test
    void anOldNameIsFoundWhereItIsTheOnlyOne() throws Throwable {
        OldExtension old = () -> "old";
        assertEquals("old", find(OldExtension.class).invoke(old));
    }

    @Test
    void aNewNameIsFound() throws Throwable {
        NewExtension renamed = () -> "new";
        assertEquals("new", find(NewExtension.class).invoke(renamed));
    }

    @Test
    void aMethodWithNeitherNameIsALinkageErrorNamingBoth() {
        LinkageError error =
                assertThrows(NoSuchMethodError.class, () -> find(AutoCloseable.class).invoke());
        assertTrue(error.getMessage().contains("wynntils$getName()"), error.getMessage());
        assertTrue(error.getMessage().contains(" getName"), error.getMessage());
    }

    @Test
    void aClassIsLookedUpByItsNewNameThenItsOld() {
        assertTrue(BetaCompat.hasNewClass("java.lang.String", "java.lang.Gone"));
        assertFalse(BetaCompat.hasNewClass("java.lang.Gone", "java.lang.String"));
    }

    @Test
    void aClassWithNeitherNameIsALinkageErrorNamingBoth() {
        LinkageError error =
                assertThrows(
                        NoClassDefFoundError.class,
                        () -> BetaCompat.hasNewClass("java.lang.NewGone", "java.lang.OldGone"));
        assertTrue(error.getMessage().contains("java.lang.NewGone"), error.getMessage());
        assertTrue(error.getMessage().contains("java.lang.OldGone"), error.getMessage());
    }

    /** Fails when Wynntils has neither name for one of the events vetsmod listens to. */
    @Test
    void everyRenamedEventIsInWynntils() {
        BetaCompat.hasNewEvent("ItemTooltipExtractEvent", "ItemTooltipRenderEvent");
        BetaCompat.hasNewEvent("SlotWidgetExtractEvent", "SlotRenderEvent");
        BetaCompat.hasNewEvent("HotbarSlotExtractEvent", "HotbarSlotRenderEvent");
        BetaCompat.hasNewEvent("ContainerLabelExtractEvent", "ContainerLabelRenderEvent");
    }

    /** Fails when Wynntils has neither name for one of the methods, or its type has changed. */
    @Test
    void everyRenamedMethodReachesWynntils() {
        List<String> calls = new ArrayList<>();
        BetaCompat.getGlowColor(recording(EntityExtension.class, calls));
        BetaCompat.setGlowColor(recording(EntityExtension.class, calls), CustomColor.NONE);
        BetaCompat.getEntity(recording(EntityRenderStateExtension.class, calls));
        assertEquals(List.of("getGlowColor", "setGlowColor", "getEntity"), calls);
    }

    @Test
    void whatTheMethodThrowsComesOutUnchanged() {
        IllegalStateException thrown = new IllegalStateException("from Wynntils");
        EntityExtension broken =
                proxy(
                        EntityExtension.class,
                        method -> {
                            throw thrown;
                        });
        assertEquals(
                thrown,
                assertThrows(IllegalStateException.class, () -> BetaCompat.getGlowColor(broken)));
    }

    private static MethodHandle find(Class<?> extension) {
        return BetaCompat.method(extension, "getName", RETURNS_STRING);
    }

    /** Notes each call by its old name, and answers {@code null}. */
    private static <T> T recording(Class<T> extension, List<String> calls) {
        return proxy(extension, method -> calls.add(method.replace("wynntils$", "")));
    }

    private static <T> T proxy(Class<T> extension, Consumer<String> onCall) {
        return extension.cast(
                Proxy.newProxyInstance(
                        extension.getClassLoader(),
                        new Class<?>[] {extension},
                        (self, method, args) -> {
                            onCall.accept(method.getName());
                            return null;
                        }));
    }

    // END PATCH(wynntils-beta7-compat)
}
