package org.wynnvets.distribute.command;

import com.wynntils.core.components.Handlers;
import com.wynntils.handlers.command.CommandHandler;
import java.lang.reflect.Field;
import java.util.Deque;
import org.wynnvets.logging.VetsLogger;

/**
 * Puts a command at the <em>front</em> of Wynntils' outbound queue
 * ({@link com.wynntils.handlers.command.CommandHandler CommandHandler}), so one the player asked
 * for does not wait behind the background commands vetsmod and Wynntils have queued there.
 *
 * <p>Wynntils has no method for that: {@code queueCommand} appends, and
 * {@code sendCommandImmediately} skips the 7-tick spacing ({@code TICKS_PER_EXECUTE}) that respects
 * the server's rate limit, along with the queue. So this class reads the queue field by
 * reflection; it is declared a {@code Queue} but holds a {@code LinkedList}, which has
 * {@code addFirst}. The command goes out on a later on-world tick, at the usual spacing, never from
 * the call itself.</p>
 *
 * <p>If the field cannot be read or holds no {@code Deque}, that is logged at warn once and cached,
 * and commands go through {@code queueCommand}: they lose their priority and nothing else.</p>
 */
public final class OutboundCommand {

    /** The {@code commandQueue} field; {@code null} before the first lookup, and
     *  {@link #FIELD_LOOKUP_FAILED} after one that failed. */
    private static volatile Field commandQueueField;

    /** Marks a failed lookup, so it is not repeated on every call. */
    private static final Field FIELD_LOOKUP_FAILED;

    static {
        try {
            FIELD_LOOKUP_FAILED = OutboundCommand.class.getDeclaredField("FIELD_LOOKUP_FAILED");
        } catch (NoSuchFieldException e) {
            // Self-reflection of a field we just declared; can only fail
            // if the class file is corrupted.
            throw new IllegalStateException(e);
        }
    }

    private OutboundCommand() {}

    /**
     * Queues {@code command} ahead of everything waiting in Wynntils' outbound queue. Client
     * thread only: the queue is an unsynchronised {@code LinkedList} that Wynntils drains on that
     * thread.
     *
     * @param command command text without leading slash
     */
    public static void queueFront(String command) {
        Deque<String> deque = obtainDeque();
        if (deque != null) {
            deque.addFirst(command);
            return;
        }
        Handlers.Command.queueCommand(command);
    }

    /**
     * Removes every queued copy of {@code command} from Wynntils' outbound queue. Wynntils keeps
     * that queue across a disconnect and sends what is left at the next session's first on-world
     * tick, so a run ended by one would otherwise open a menu nobody asked for. Does nothing when
     * the queue can't be reached, as on {@link #queueFront}'s fallback path.
     *
     * <p>Client thread only, as {@link #queueFront}.</p>
     */
    public static void dropQueued(String command) {
        Deque<String> deque = obtainDeque();
        if (deque != null && deque.removeIf(command::equals)) {
            VetsLogger.debug("OutboundCommand: dropped a queued {}", command);
        }
    }

    private static Deque<String> obtainDeque() {
        Field field = commandQueueField;
        if (field == null) {
            field = lookupField();
            commandQueueField = field;
        }
        if (field == FIELD_LOOKUP_FAILED) return null;
        try {
            Object value = field.get(Handlers.Command);
            if (value instanceof Deque<?>) {
                @SuppressWarnings("unchecked")
                Deque<String> deque = (Deque<String>) value;
                return deque;
            }
            VetsLogger.debug(
                    "OutboundCommand: commandQueue is not a Deque ({}), falling back",
                    value == null ? "null" : value.getClass().getName());
        } catch (IllegalAccessException e) {
            VetsLogger.debug("OutboundCommand: failed to read commandQueue: {}", e.getMessage());
        }
        return null;
    }

    private static Field lookupField() {
        try {
            Field field = CommandHandler.class.getDeclaredField("commandQueue");
            field.setAccessible(true);
            // Checked here so a value that is no Deque is warned about once and
            // cached; obtainDeque's own check is the backstop.
            Object value = field.get(Handlers.Command);
            if (!(value instanceof Deque<?>)) {
                VetsLogger.warn(
                        "OutboundCommand: Wynntils commandQueue is not a Deque ({}), using fallback",
                        value == null ? "null" : value.getClass().getName());
                return FIELD_LOOKUP_FAILED;
            }
            return field;
        } catch (NoSuchFieldException | IllegalAccessException e) {
            VetsLogger.warn(
                    "OutboundCommand: could not access Wynntils commandQueue ({}); "
                            + "front-of-queue priority disabled, using queueCommand fallback",
                    e.getMessage());
            return FIELD_LOOKUP_FAILED;
        }
    }
}
