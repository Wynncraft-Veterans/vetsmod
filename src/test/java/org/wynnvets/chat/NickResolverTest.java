package org.wynnvets.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link NickResolver}, the real-name lookup and component-flattening walk the chat
 * rewriters share.
 *
 * <p>The walk's rule is <em>child wins, ancestor fills gaps</em>. The two {@code flattenComponent}
 * cases pin a half each, over the fields the rewriters read: colour, italic, shadow, and the font
 * by which {@link org.wynnvets.chat.rewriter.ServerGuildChatRewriter ServerGuildChatRewriter}
 * picks out a line's pill fragments. The two ancestor-hover cases pin the first half again through
 * {@code hoverEvent}, the field the "real name is ..." scan reads, where the wrong order would
 * give back the nickname.</p>
 *
 * <p>The cases below the pattern divider pin which hover texts give a name, and the walk order
 * that decides between two.</p>
 */
class NickResolverTest {

    private static final String REAL_NAME = "RealUser";
    private static final String NICK = "Nickname";
    private static final Style AQUA_STYLE = Style.EMPTY.withColor(ChatFormatting.AQUA);

    /** The font the server composites its rank pill in. */
    private static final FontDescription PILL_FONT =
            new FontDescription.Resource(Identifier.parse("banner/pill"));

    /** The font the guild badge and continuation markers use. */
    private static final FontDescription PREFIX_FONT =
            new FontDescription.Resource(Identifier.parse("chat/prefix"));

    private static final Style DARK_AQUA_ITALIC =
            Style.EMPTY.withColor(ChatFormatting.DARK_AQUA).withItalic(true);
    private static final Style FALLBACK = Style.EMPTY.withColor(ChatFormatting.WHITE);

    private static HoverEvent realNameHover(String realName) {
        return new HoverEvent.ShowText(Component.literal(NICK + "'s real name is " + realName));
    }

    private static MutableComponent aquaRootWithNickChild(Style nickStyle) {
        MutableComponent root = Component.literal("badge ").setStyle(AQUA_STYLE);
        root.append(Component.literal(NICK).setStyle(nickStyle));
        return root;
    }

    /** A hover that is not a real-name hover — enough to mask one if masking happened. */
    private static final HoverEvent DECOY_HOVER =
            new HoverEvent.ShowText(Component.literal("Click to view profile"));

    /** Root carrying {@code rootStyle}, with a nick child carrying the real-name
     *  hover. Both spans hold non-empty text, so both produce a part. */
    private static MutableComponent rootWithNickChild(Style rootStyle) {
        MutableComponent root = Component.literal("badge ").setStyle(rootStyle);
        root.append(
                Component.literal(NICK)
                        .setStyle(
                                Style.EMPTY
                                        .withColor(ChatFormatting.DARK_AQUA)
                                        .withHoverEvent(realNameHover(REAL_NAME))));
        return root;
    }

    /** A hover carrying {@code text} verbatim, on a nick child under an empty root. */
    private static MutableComponent rootWithHoverText(String text) {
        MutableComponent root = Component.literal("").setStyle(Style.EMPTY);
        root.append(
                Component.literal(NICK)
                        .setStyle(
                                Style.EMPTY.withHoverEvent(
                                        new HoverEvent.ShowText(Component.literal(text)))));
        return root;
    }

    @Test
    void realNameSpanStyleOrFallback_childColorOverridesParent() {
        Style nickStyle = DARK_AQUA_ITALIC.withHoverEvent(realNameHover(REAL_NAME));
        MutableComponent root = aquaRootWithNickChild(nickStyle);

        Style resolved = NickResolver.realNameSpanStyleOrFallback(root, FALLBACK);

        assertNotNull(resolved.getColor(), "color must be preserved");
        assertEquals(
                TextColor.DARK_AQUA.getValue(),
                resolved.getColor().getValue(),
                "child DARK_AQUA must win over parent AQUA");
        assertTrue(resolved.isItalic(), "child italic must be preserved");
        assertNotNull(resolved.getHoverEvent(), "hover event must be preserved");
    }

    @Test
    void realNameSpanStyleOrFallback_fallsBackWhenNoHover() {
        MutableComponent root = aquaRootWithNickChild(DARK_AQUA_ITALIC);

        Style resolved = NickResolver.realNameSpanStyleOrFallback(root, FALLBACK);

        assertEquals(
                FALLBACK,
                resolved,
                "no hover-carrying span → return the caller-provided fallback verbatim");
    }

    @Test
    void flattenComponent_theChildsOwnFieldsWin() {
        Style parent = AQUA_STYLE.withFont(PILL_FONT);
        Style own = DARK_AQUA_ITALIC.withShadowColor(1).withFont(PREFIX_FONT);
        MutableComponent root = Component.literal("badge ").setStyle(parent);
        root.append(Component.literal(NICK).setStyle(own));

        List<NickResolver.FlatPart> parts = new ArrayList<>();
        NickResolver.flattenComponent(root, root.getStyle(), parts);

        assertEquals(
                List.of(
                        new NickResolver.FlatPart("badge ", parent),
                        new NickResolver.FlatPart(NICK, own)),
                parts);
    }

    @Test
    void flattenComponent_theParentFillsWhatTheChildLeavesUnset() {
        // The server sets banner/pill once, on an ancestor of the pill's letters.
        Style parent = AQUA_STYLE.withFont(PILL_FONT);
        MutableComponent root = Component.literal("").setStyle(parent);
        root.append(Component.literal("letters").setStyle(Style.EMPTY.withItalic(true)));

        List<NickResolver.FlatPart> parts = new ArrayList<>();
        NickResolver.flattenComponent(root, root.getStyle(), parts);

        assertEquals(
                List.of(new NickResolver.FlatPart("letters", parent.withItalic(true))),
                parts,
                "an empty root gives no part but passes its style down");
    }

    // ----- The discriminating shape: an ancestor hover must not mask a descendant's -----

    @Test
    void realUsernameOrFallback_ancestorHoverDoesNotMaskTheNameSpan() {
        // The root style is not Style.EMPTY (applyTo short-circuits on
        // reference equality, which would hide either orientation) and it
        // carries a hover of its own. Under the inverted orientation the root's
        // decoy hover was copied down over the child's real-name hover, no part
        // matched, and the fallback came back. Child-wins keeps the child's.
        MutableComponent root =
                rootWithNickChild(
                        Style.EMPTY.withColor(ChatFormatting.AQUA).withHoverEvent(DECOY_HOVER));

        assertEquals(
                REAL_NAME,
                NickResolver.realUsernameOrFallback(root, NICK),
                "child.applyTo(inherited) keeps the child's hover — inverting it back"
                        + " returns the nickname instead");
    }

    @Test
    void realUsernameOrFallback_aNestedAncestorHoverDoesNotMaskTheLeafEither() {
        // The same shape one level deeper. Under the inversion the masking
        // compounded with depth and the EMPTY root did not rescue the hovering
        // mid-span, because the short-circuit only ever applies at the root.
        MutableComponent leaf =
                Component.literal(NICK)
                        .setStyle(Style.EMPTY.withHoverEvent(realNameHover(REAL_NAME)));
        MutableComponent mid =
                Component.literal("mid ")
                        .setStyle(
                                Style.EMPTY
                                        .withColor(ChatFormatting.GOLD)
                                        .withHoverEvent(DECOY_HOVER));
        mid.append(leaf);
        MutableComponent root = Component.literal("").setStyle(Style.EMPTY);
        root.append(mid);

        assertEquals(
                REAL_NAME,
                NickResolver.realUsernameOrFallback(root, NICK),
                "the mid-span's hover must not mask the leaf's, at any depth");
    }

    // ----- The pattern the walk feeds, and the walk's own order -----

    @Test
    void realUsernameOrFallback_matchesAnywhereInTheHoverAndFoldsCase() {
        // The pattern takes any text before the words and is CASE_INSENSITIVE, so the leading
        // prose and an odd capitalisation both survive.
        MutableComponent root =
                rootWithHoverText("prefix Real   Name  Is  " + REAL_NAME + " suffix");

        assertEquals(
                REAL_NAME,
                NickResolver.realUsernameOrFallback(root, NICK),
                "the whitespace between the words is a multi-space class, not one literal space");
    }

    @Test
    void realUsernameOrFallback_aNicknameThatSaysAnotherNameDoesNotDecide() {
        MutableComponent root = rootWithHoverText("a real name is Staff's real name is Eve");
        assertEquals("Eve", NickResolver.realUsernameOrFallback(root, "fallback"));

        root = rootWithHoverText("a real name is Staff's real username is Eve\nSince 2014");
        assertEquals("Eve", NickResolver.realUsernameOrFallback(root, "fallback"));
    }

    @Test
    void realUsernameOrFallback_readsTheLineWynntilsRevealsANicknameWith() {
        MutableComponent root = rootWithHoverText("Rank: Captain\nEve's nickname is Staff");
        assertEquals("Eve", NickResolver.realUsernameOrFallback(root, "Eve/Staff"));
    }

    @Test
    void realUsernameOrFallback_aLineThatReadsBothWaysGivesNoName() {
        for (String line :
                new String[] {
                    "Eve's nickname is a real name is Staff",
                    "Staff's nickname is a's real name is Eve"
                }) {
            MutableComponent root = rootWithHoverText(line);
            assertEquals("fallback", NickResolver.realUsernameOrFallback(root, "fallback"), line);
        }
    }

    @Test
    void realUsernameOrFallback_returnsTheFirstMatchingSpanInWalkOrder() {
        // Parent before child, siblings left to right — the walk emits the
        // root's own text first, so a hover on the root wins the scan.
        MutableComponent root =
                Component.literal("badge ")
                        .setStyle(
                                Style.EMPTY.withHoverEvent(
                                        new HoverEvent.ShowText(
                                                Component.literal("real name is FirstOne"))));
        root.append(
                Component.literal(NICK)
                        .setStyle(Style.EMPTY.withHoverEvent(realNameHover(REAL_NAME))));

        assertEquals("FirstOne", NickResolver.realUsernameOrFallback(root, NICK));
    }
}
