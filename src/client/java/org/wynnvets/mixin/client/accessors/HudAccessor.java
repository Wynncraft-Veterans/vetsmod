package org.wynnvets.mixin.client.accessors;

import com.mojang.datafixers.util.Pair;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads which bar the HUD draws above the hotbar this frame, so retro's HUD draws its experience
 * bar only where vanilla would draw one.
 *
 * <p>{@code Hud.contextualInfoBar} pairs the private {@code Hud.ContextualInfo} vanilla picked
 * (empty, experience, locator or a mount's jump bar) with the {@link ContextualBar} that
 * draws it; {@code extractHotbarAndDecorations} updates it before it draws the bar, from
 * conditions that are partly private (how recently the experience or the jump changed). Its
 * bar is an {@link net.minecraft.client.gui.contextualbar.ExperienceBar
 * ExperienceBar} exactly when vanilla draws the experience bar
 * ({@link org.wynnvets.retro.render.RetroHud RetroHud}).</p>
 */
@Mixin(Hud.class)
public interface HudAccessor {

    @Accessor("contextualInfoBar")
    Pair<?, ContextualBar> vetsmod$getContextualInfoBar();
}
