package org.wynnvets.chat;

import com.wynntils.utils.mc.McUtils;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.wynnvets.logging.VetsLogger;

/**
 * Lets {@code ChatLogMixin} run once per chat line instead of once per {@link ChatComponent}.
 *
 * <p>The mixin targets the class, so every instance carries the hook. With Wynntils' Chat Tabs on
 * (its default), the HUD's component is Wynntils' {@code WrappingChatComponent}, which forwards
 * each message to the hidden vanilla one and then calls {@code addClientSystemMessage} on every
 * matching tab's own {@link ChatComponent}. Only the HUD component's pass is let through. A line a
 * rewriter cancels and re-displays comes back through that component too, with the
 * internal-dispatch flag set.</p>
 *
 * <p>With debug logging on, each call logs one {@code chat hook:} line with running counters and
 * the line's identity hash, for checking in game that a line gets one primary pass.</p>
 */
public final class ChatHookGate {
    private static final int PREVIEW_CHARS = 40;
    private static final AtomicInteger primaryPasses = new AtomicInteger();
    private static final AtomicInteger skippedPasses = new AtomicInteger();

    private ChatHookGate() {}

    /**
     * True when {@code self} is the HUD chat component, or when there is no HUD chat component
     * to compare with (fail open). Identity, not {@code equals}.
     */
    // Package-private for unit tests. See ChatHookGateTest.
    static boolean isPrimary(Object self, Object primary) {
        return primary == null || self == primary;
    }

    /** Whether the hook running on the {@code ChatComponent} {@code self} should process a line. */
    public static boolean shouldRun(Object self, Component message) {
        boolean primary = isPrimary(self, hudChat());
        int primaryCount = primary ? primaryPasses.incrementAndGet() : primaryPasses.get();
        int skippedCount = primary ? skippedPasses.get() : skippedPasses.incrementAndGet();
        if (VetsLogger.isDebugEnabled()) {
            VetsLogger.debug(
                    "chat hook: {} (self={}@{}, line@{}, primary={} skipped={}): {}",
                    primary ? "primary pass" : "skipped re-add",
                    self.getClass().getSimpleName(),
                    Integer.toHexString(System.identityHashCode(self)),
                    Integer.toHexString(System.identityHashCode(message)),
                    primaryCount,
                    skippedCount,
                    preview(message));
        }
        return primary;
    }

    private static ChatComponent hudChat() {
        Minecraft minecraft = McUtils.mc();
        return minecraft == null || minecraft.gui == null ? null : minecraft.gui.hud.getChat();
    }

    private static String preview(Component message) {
        String text = message.getString().replace('\n', ' ');
        return text.length() <= PREVIEW_CHARS ? text : text.substring(0, PREVIEW_CHARS);
    }
}
