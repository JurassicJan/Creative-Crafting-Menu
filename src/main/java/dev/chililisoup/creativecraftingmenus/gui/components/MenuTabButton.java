package dev.chililisoup.creativecraftingmenus.gui.components;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.chililisoup.creativecraftingmenus.CreativeCraftingMenus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;

import java.util.function.BooleanSupplier;

public class MenuTabButton extends AbstractWidget {
    private static final Identifier SELECTED = CreativeCraftingMenus.id("container/creative_menu_tab_selected");
    private static final Identifier UNSELECTED = CreativeCraftingMenus.id("container/creative_menu_tab_unselected");

    private final CreativeModeTab tab;
    private final BooleanSupplier selected;
    private final Runnable onPress;

    public MenuTabButton(int x, int y, CreativeModeTab tab, BooleanSupplier selected, Runnable onPress) {
        super(x, y, 26, 26, tab.getDisplayName());
        this.tab = tab;
        this.selected = selected;
        this.onPress = onPress;
        this.setTooltip(Tooltip.create(tab.getDisplayName()));
    }

    public void press() {
        this.onPress.run();
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        boolean isSelected = this.selected.getAsBoolean();
        graphics.blitSprite(GuiPipeline.TEXTURED, isSelected ? SELECTED : UNSELECTED, this.getX(), this.getY(), 26, 26);
        graphics.item(this.tab.getIconItem(), this.getX() + 5, this.getY() + 5);
        if (!isSelected && this.isHovered()) graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, this.getMessage());
    }
}
