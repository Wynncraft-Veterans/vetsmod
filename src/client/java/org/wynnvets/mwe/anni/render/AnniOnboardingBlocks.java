package org.wynnvets.mwe.anni.render;

import java.net.URI;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.wynnvets.mwe.anni.state.AnniSnapshot;

/**
 * The registration part of the not-announced {@code /wv anni} render for a vets-tier user: the
 * role chips, shown beside the dashboard link, or, for a player without roles, the unregistered
 * nudge or the fill-only explainer under the prediction.
 *
 * <p>The registration in the snapshot picks the shape. The nudge and the explainer are fixed
 * prose, each with its own colours and links.</p>
 */
final class AnniOnboardingBlocks {

    private AnniOnboardingBlocks() {}

    /** The registration block under the prediction, for a vets user:
     *
     *  <ul>
     *    <li><b>Unregistered</b>: prose that nudges them to choose their roles on
     *        anni.wynnvets.org/me. vets-anni marks a registration registered only when it holds a
     *        role, so a player without any lands here too. A player vets-anni doesn't know at all
     *        gets no snapshot.</li>
     *    <li><b>Fill-only</b>, registered without a specific role: an explainer about fill slots
     *        with a link to claim a role. vets-anni does not send this today.</li>
     *    <li><b>Has roles</b>: {@code null}. They are on the link line
     *        ({@link #vetsNotAnnouncedRoles}).</li>
     *  </ul> */
    static MutableComponent vetsNotAnnouncedRegistrationBlock(AnniSnapshot snapshot) {
        if (showsUnregisteredNudge(snapshot)) {
            return unregisteredNudgeBlock();
        }
        if (snapshot.registration().roles().isEmpty()) {
            return fillOnlyExplainerBlock();
        }
        return null;
    }

    /** Whether {@link #vetsNotAnnouncedRegistrationBlock} is the unregistered nudge. It has its own
     *  anni.wynnvets.org/me link, so the render then leaves out the dashboard link line. */
    static boolean showsUnregisteredNudge(AnniSnapshot snapshot) {
        AnniSnapshot.Registration reg = snapshot.registration();
        return reg == null || !reg.registered();
    }

    /** The {@code Eligible Roles} line, shown beside the dashboard link, or {@code null} for a
     *  player without roles. */
    static MutableComponent vetsNotAnnouncedRoles(AnniSnapshot snapshot) {
        AnniSnapshot.Registration reg = snapshot.registration();
        if (reg == null || !reg.registered() || reg.roles().isEmpty()) {
            return null;
        }
        return AnniHoverBuilder.eligibleRolesLine(reg.roles());
    }

    /** Four-line prose for the registered-but-fill-only case. */
    private static MutableComponent fillOnlyExplainerBlock() {
        Style yellowBoldItalic =
                Style.EMPTY.withColor(ChatFormatting.YELLOW).withBold(true).withItalic(true);
        // The later lines clear bold, which they would otherwise inherit from the first.
        Style goldItalic =
                Style.EMPTY.withColor(ChatFormatting.GOLD).withBold(false).withItalic(true);
        Style goldItalicLink =
                goldItalic
                        .withUnderlined(true)
                        .withClickEvent(
                                new ClickEvent.OpenUrl(
                                        URI.create(
                                                "https://www.wynnvets.org/docs/guild/anni/#fill-builds")));
        Style mediumGrayItalic =
                Style.EMPTY.withColor(TextColor.fromRgb(0x7E7E7E)).withBold(false).withItalic(true);
        Style whiteBoldItalic =
                Style.EMPTY.withColor(ChatFormatting.WHITE).withBold(true).withItalic(true);
        Style aquaBoldItalicLink =
                Style.EMPTY
                        .withColor(ChatFormatting.AQUA)
                        .withBold(true)
                        .withItalic(true)
                        .withUnderlined(true)
                        .withClickEvent(
                                new ClickEvent.OpenUrl(URI.create("https://anni.wynnvets.org/me")));

        MutableComponent out =
                Component.literal("You have not yet indicated any role capabilities!")
                        .withStyle(yellowBoldItalic);
        out.append(Component.literal("\n"));
        out.append(
                Component.literal("We will try our best to slot you in a ").withStyle(goldItalic));
        out.append(Component.literal("fill slot").withStyle(goldItalicLink));
        out.append(
                Component.literal(", but our capacity to do this is unfortunately limited!")
                        .withStyle(goldItalic));
        out.append(Component.literal("\n"));
        out.append(
                Component.literal(
                                "In the likely event we are unable to offer enough "
                                        + "fill slots, we will prioritise those who have attended the fewest Annis.")
                        .withStyle(mediumGrayItalic));
        out.append(Component.literal("\n"));
        out.append(
                Component.literal("If you believe you are able to claim a role, please do so ")
                        .withStyle(whiteBoldItalic));
        out.append(Component.literal("here").withStyle(aquaBoldItalicLink));
        out.append(Component.literal("!").withStyle(whiteBoldItalic));
        return out;
    }

    /** The prose for a player without a registered role. */
    private static MutableComponent unregisteredNudgeBlock() {
        Style redBold = Style.EMPTY.withColor(ChatFormatting.RED).withBold(true);
        Style yellowBoldUnderlinedLink =
                Style.EMPTY
                        .withColor(ChatFormatting.YELLOW)
                        .withBold(true)
                        .withUnderlined(true)
                        .withClickEvent(
                                new ClickEvent.OpenUrl(URI.create("https://anni.wynnvets.org/me")));
        // These clear bold, which they would otherwise inherit from the first component.
        Style redPlain = Style.EMPTY.withColor(ChatFormatting.RED).withBold(false);
        Style darkRedItalic =
                Style.EMPTY.withColor(ChatFormatting.DARK_RED).withBold(false).withItalic(true);

        MutableComponent out =
                Component.literal("You have not yet chosen your roles on ").withStyle(redBold);
        out.append(Component.literal("anni.wynnvets.org/me").withStyle(yellowBoldUnderlinedLink));
        out.append(Component.literal("!").withStyle(redPlain));
        out.append(Component.literal("\n"));
        // Broken after the comma: unbroken, the default chat width wraps "organise" onto a
        // line of its own.
        out.append(
                Component.literal(
                                "Doing so unlocks all sorts of features,\nand helps us organise vets guild annis!")
                        .withStyle(darkRedItalic));
        return out;
    }
}
