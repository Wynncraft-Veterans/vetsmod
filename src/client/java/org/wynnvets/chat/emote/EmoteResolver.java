package org.wynnvets.chat.emote;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import org.wynnvets.chat.MessageBodyFormatter;

/**
 * Turns the pending segments {@link EmoteFormatter} left in a line into emotes, as the line
 * reaches the chat HUD ({@link org.wynnvets.mixin.client.chat.EmoteResolveMixin
 * EmoteResolveMixin}). By then wynnmod has replaced the tokens it knows, keeping each segment's
 * style except on the emoji it put in, which carry wynnmod's own font, so they are no longer
 * pending and stay wynnmod's.
 *
 * <p>The walk is structural, over each node's contents and children, with the style each node
 * draws in (its own over its parent's). Every node that is not pending, and holds none, is kept
 * as the same object, so an object such as a player head keeps its contents. A pending node's
 * text is scanned again ({@link EmoteScanner}) rather than taken as one token, so a segment that
 * a rebuild merged with its neighbour still gives each token. Pending text split only by a line
 * break, as vetsmod's wrap splits a word wider than the chat, is scanned as one, and an emote it
 * finds is drawn where it starts. Text that is no emote loses the pending font and its
 * {@code U+2060}, and reads as it did.</p>
 *
 * <p>The result holds no pending font, so resolving it again changes nothing, and a line with no
 * pending segment is returned as the same object. Wynntils' Chat Tabs adds each line to several
 * components, and replays a tab's history, so a line can arrive here more than once.</p>
 */
public final class EmoteResolver {

    /**
     * A text node in document order.
     *
     * @param node the node
     * @param text its text, or {@code null} for contents that are not plain text
     * @param style the style it draws in
     * @param pending whether it is pending text
     */
    private record Leaf(Component node, String text, Style style, boolean pending) {}

    private EmoteResolver() {}

    /**
     * Resolves a line's pending segments.
     *
     * @param message the line
     * @return the resolved line, or {@code message} itself when it holds no pending segment
     */
    public static Component resolve(Component message) {
        List<Leaf> leaves = new ArrayList<>();
        collect(message, Style.EMPTY, leaves);
        if (leaves.stream().noneMatch(Leaf::pending)) return message;
        Map<Component, List<Component>> replaced = new IdentityHashMap<>();
        List<Leaf> run = new ArrayList<>();
        // Since the run's last node: whether anything came between, and whether a line broke.
        boolean gap = false;
        boolean lineBreak = false;
        for (Leaf leaf : leaves) {
            String text = leaf.text();
            if (leaf.pending()) {
                if (gap && !lineBreak) resolveRun(run, replaced);
                run.add(leaf);
                gap = false;
                lineBreak = false;
            } else if (text != null && text.isEmpty()) {
                continue;
            } else if (text != null && isWrapStructure(text)) {
                gap = true;
                lineBreak |= text.indexOf('\n') >= 0;
            } else {
                resolveRun(run, replaced);
            }
        }
        resolveRun(run, replaced);
        return rebuild(message, replaced);
    }

    private static void collect(Component node, Style inherited, List<Leaf> out) {
        Style style = node.getStyle().applyTo(inherited);
        if (node.getContents() instanceof PlainTextContents plain) {
            boolean pending = EmoteFormatter.PENDING_FONT.equals(style.getFont());
            out.add(new Leaf(node, plain.text(), style, pending));
        } else {
            out.add(new Leaf(node, null, style, false));
        }
        for (Component child : node.getSiblings()) {
            collect(child, style, out);
        }
    }

    /** Whether text is only the structure of a wrap: blank, or one of its markers. */
    private static boolean isWrapStructure(String text) {
        return text.isBlank() || MessageBodyFormatter.isWrapStructure(text);
    }

    /** Scans a run of pending text as one and plans what each of its nodes becomes. */
    private static void resolveRun(List<Leaf> run, Map<Component, List<Component>> replaced) {
        if (run.isEmpty()) return;
        StringBuilder joined = new StringBuilder();
        for (Leaf leaf : run) {
            joined.append(leaf.text());
        }
        String text = joined.toString();
        List<EmoteScanner.Match> matches = EmoteScanner.scan(EmojiTable.get(), text, true);
        int from = 0;
        for (Leaf leaf : run) {
            int to = from + leaf.text().length();
            List<Component> pieces = new ArrayList<>();
            int cursor = from;
            for (EmoteScanner.Match match : matches) {
                if (match.end() <= from || match.start() >= to) continue;
                if (match.start() > cursor) addText(pieces, text.substring(cursor, match.start()));
                if (match.start() >= from) pieces.add(EmoteFormatter.span(match, leaf.style()));
                cursor = Math.min(match.end(), to);
            }
            if (cursor < to) addText(pieces, text.substring(cursor, to));
            replaced.put(leaf.node(), pieces);
            from = to;
        }
        run.clear();
    }

    private static void addText(List<Component> pieces, String text) {
        String kept = text.replace(EmoteFormatter.MARKER, "");
        if (!kept.isEmpty()) pieces.add(Component.literal(kept));
    }

    /** Copies the line with each pending node replaced, sharing every subtree left unchanged. */
    private static Component rebuild(Component node, Map<Component, List<Component>> replaced) {
        List<Component> children = node.getSiblings();
        List<Component> rebuilt = null;
        for (int i = 0; i < children.size(); i++) {
            Component child = rebuild(children.get(i), replaced);
            if (child != children.get(i) && rebuilt == null) {
                rebuilt = new ArrayList<>(children.subList(0, i));
            }
            if (rebuilt != null) rebuilt.add(child);
        }
        List<Component> pieces = replaced.get(node);
        if (pieces == null && rebuilt == null) return node;
        MutableComponent copy;
        if (pieces != null) {
            Style own = node.getStyle();
            copy = Component.empty().setStyle(pending(own) ? own.withFont(null) : own);
            pieces.forEach(copy::append);
        } else {
            copy = MutableComponent.create(node.getContents()).setStyle(node.getStyle());
        }
        (rebuilt != null ? rebuilt : children).forEach(copy::append);
        return copy;
    }

    private static boolean pending(Style style) {
        return EmoteFormatter.PENDING_FONT.equals(style.getFont());
    }
}
