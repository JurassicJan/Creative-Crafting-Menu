package dev.chililisoup.creativecraftingmenus.gui.components;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.chililisoup.creativecraftingmenus.util.VersionHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

public class DropdownSelector<T> extends ObjectSelectionList<DropdownSelector.Entry<T>> {
    private final int closedHeight;
    private final int openHeight;
    private final int openX;
    private final int openY;
    public boolean open = false;

    public DropdownSelector(int x, int openX, int openY, int width, int closedHeight, int openHeight) {
        super(Minecraft.getInstance(), width, openHeight, 0, 14);
        this.openX = openX;
        this.openY = openY;
        this.closedHeight = closedHeight;
        this.openHeight = openHeight;
        this.setX(x);
    }

    public void updateEntries(Collection<Entry<T>> entries) {
        this.replaceEntries(List.copyOf(entries));
        super.setSelected(this.children().stream().findFirst().orElse(null));
        this.setHeight(this.openHeight);
        this.setScrollAmount(0.0);
    }

    public @Nullable T value() {
        Entry<T> selected = this.getSelected();
        return selected != null ? selected.value : null;
    }

    @Override
    public void setSelected(DropdownSelector.Entry<T> entry) {
        this.open = false;
        this.playDownSound(this.minecraft.getSoundManager());
        if (this.getSelected() == entry) return;
        super.setSelected(entry);
    }

    @Override
    public int getX() {
        return this.open ? this.openX : super.getX();
    }

    @Override
    public int getY() {
        return this.open ? this.openY : super.getY();
    }

    @Override
    public int getWidth() {
        return this.open ? super.getX() - this.openX + super.getWidth() : super.getWidth();
    }

    @Override
    public int getHeight() {
        return this.open ? this.openHeight : this.closedHeight;
    }

    @Override
    public int getRowLeft() {
        return this.getX() + 3;
    }

    @Override
    public int getRowWidth() {
        return this.getWidth() - 6;
    }

    @Override
    public void extractWidgetRenderState(
            //~ gui_extract_parameters
            @NotNull GuiGraphicsExtractor guiGraphics
            //~ !gui_extract_parameters
    ) {
        if (!this.open) {
            this.extractListBackground(guiGraphics);

            //~ gui_extract_parameters
            if (guiGraphics.mouseX() >= this.getX()
                    && guiGraphics.mouseY() >= this.getY()
                    && guiGraphics.mouseX() < this.getRight()
                    && guiGraphics.mouseY() < this.getBottom()
            ) {
            //~ !gui_extract_parameters
                guiGraphics.fill(
                        this.getX(),
                        this.getY(),
                        this.getRight(),
                        this.getBottom(),
                        0x40FFFFFF
                );
                guiGraphics.requestCursor(CursorTypes.POINTING_HAND);
            }

            Entry<T> selected = this.getSelected();
            if (selected != null) VersionHelper.drawScrollingString(
                    guiGraphics,
                    selected.name,
                    this.getX() + 3,
                    this.getX() + 3,
                    this.getRight() - 3,
                    this.getY(),
                    this.getBottom()
            );

            return;
        }

        if (this.isHovered()) guiGraphics.requestCursor(CursorType.DEFAULT);

        //~ gui_extract_parameters
        super.extractWidgetRenderState(guiGraphics);
        //~ !gui_extract_parameters
    }

    @Override
    public boolean mouseClicked(@NotNull MouseButtonEvent mouseButtonEvent, boolean isDoubleClick) {
        if (!this.open) {
            if (this.isValidClickButton(mouseButtonEvent.buttonInfo()) && !this.children().isEmpty()) {
                this.open = true;
                this.setScrollAmount(0);
                Entry<T> selected = this.getSelected();
                if (selected != null) this.scrollToEntry(selected);

                this.playDownSound(this.minecraft.getSoundManager());
            }
            return true;
        }

        return super.mouseClicked(mouseButtonEvent, isDoubleClick);
    }

    @Override
    public boolean mouseReleased(@NotNull MouseButtonEvent mouseButtonEvent) {
        return this.open && super.mouseReleased(mouseButtonEvent);
    }

    @Override
    public boolean mouseDragged(@NotNull MouseButtonEvent mouseButtonEvent, double dragX, double dragY) {
        if (!this.open) return false;
        if (!this.scrolling) return super.mouseDragged(mouseButtonEvent, dragX, dragY);

        double mouseY = mouseButtonEvent.y();
        if (mouseY < this.getY()) this.setScrollAmount(0.0);
        else if (mouseY > this.getBottom()) this.setScrollAmount(this.maxScrollAmount());
        else this.setScrollAmount(this.scrollAmount() + dragY * Math.max(
                1.0,
                (double) Math.max(1, this.maxScrollAmount()) / (this.getHeight() -  this.scrollerHeight())
        ));

        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return this.open && super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }


    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.active && this.visible && mouseX >= this.getX() && mouseY >= this.getY() && mouseX < this.getRight() + 15 && mouseY < this.getBottom();
    }

    @Override
    protected int scrollBarX() {
        return this.getRight() + 3;
    }


    @Override
    public int scrollBarY() {
        return this.scrollable() ? super.scrollBarY() : this.getY();
    }

    @Override
    protected int scrollerHeight() {
        return 15;
    }

    @Override
    protected boolean isOverScrollbar(double mouseX, double mouseY) {
        return mouseX >= this.scrollBarX() && mouseX < this.scrollBarX() + 12 && mouseY >= this.getY() && mouseY < this.getBottom();
    }

    @Override
    protected void extractScrollbar(
            //? if < 26.4 {
            /*@NotNull GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY
            *///?} else
            @NotNull GuiGraphicsExtractor guiGraphics
    ) {
        boolean scrollable = this.scrollable();

        guiGraphics.blitSprite(
                GuiPipeline.TEXTURED,
                scrollable ? StonecutterScreen.SCROLLER_SPRITE : StonecutterScreen.SCROLLER_DISABLED_SPRITE,
                this.scrollBarX(),
                this.scrollBarY(),
                12,
                this.scrollerHeight()
        );

        //~ gui_extract_parameters
        if (scrollable && this.isOverScrollbar(guiGraphics.mouseX(), guiGraphics.mouseY()))
            guiGraphics.requestCursor(this.scrolling ? CursorTypes.RESIZE_NS : CursorTypes.POINTING_HAND);
        //~ !gui_extract_parameters
    }

    public static class Entry<T> extends ObjectSelectionList.Entry<DropdownSelector.Entry<T>> {
        final Component name;
        final T value;

        public Entry(final Component name, final T value) {
            this.name = name;
            this.value = value;
        }

        @Override
        public @NotNull Component getNarration() {
            return Component.translatable("narrator.select", this.name);
        }

        @Override
        public void extractContent(
                //~ gui_extract_parameters
                @NotNull GuiGraphicsExtractor guiGraphics, boolean hovered
                //~ !gui_extract_parameters
        ) {
            int left = this.getContentX();
            int top = this.getContentY();
            int width = this.getContentWidth();
            int height = this.getContentHeight();

            if (hovered) {
                guiGraphics.fill(left, top, left + width, top + height, 0x40FFFFFF);
                guiGraphics.requestCursor(CursorTypes.POINTING_HAND);
            }

            VersionHelper.drawScrollingString(
                    guiGraphics, this.name, left, left, left + width, top, top + height
            );
        }
    }
}
