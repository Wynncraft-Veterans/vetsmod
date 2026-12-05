package org.wynnvets.mixin.client.accessors;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads the tooltip a widget holds, which {@link AbstractWidget} keeps private behind
 * {@code setTooltip}, so
 * {@link org.wynnvets.mixin.client.legacy.LegacySlotTooltipMixin LegacySlotTooltipMixin} can
 * read the one Wynntils set on a slot widget.
 */
@Mixin(AbstractWidget.class)
public interface AbstractWidgetAccessor {

    @Accessor("tooltip")
    WidgetTooltipHolder vetsmod$getTooltip();
}
