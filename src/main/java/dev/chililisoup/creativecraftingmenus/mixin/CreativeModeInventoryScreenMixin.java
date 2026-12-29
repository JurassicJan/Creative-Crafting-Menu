package dev.chililisoup.creativecraftingmenus.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.chililisoup.creativecraftingmenus.CreativeCraftingMenus;
import dev.chililisoup.creativecraftingmenus.config.ModConfig;
import dev.chililisoup.creativecraftingmenus.gui.CreativeMenuTab;
import dev.chililisoup.creativecraftingmenus.gui.LoomMenuTab;
import dev.chililisoup.creativecraftingmenus.gui.components.MenuTabButton;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import dev.chililisoup.creativecraftingmenus.reg.CreativeMenuTabs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeInventoryListener;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"NameDoesntMatchTargetClass", "LocalMayUseName"})
@Mixin(value = CreativeModeInventoryScreen.class, priority = 999)
public abstract class CreativeModeInventoryScreenMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.@NotNull ItemPickerMenu> {
    @Unique private static final Identifier CRAFTING_INVENTORY_BACKGROUND =
            CreativeCraftingMenus.id("textures/gui/container/creative_crafting_inventory.png");
    @Unique private static final Identifier ALT_LOOM_MENU_BACKGROUND =
            CreativeCraftingMenus.id("textures/gui/container/creative_loom_menu_alt.png");
    @Unique private static final Identifier SELECTED_MENU_TAB = CreativeCraftingMenus.id("container/creative_menu_tab_selected");
    @Unique private static final Identifier UNSELECTED_MENU_TAB = CreativeCraftingMenus.id("container/creative_menu_tab_unselected");

    public CreativeModeInventoryScreenMixin(CreativeModeInventoryScreen.ItemPickerMenu abstractContainerMenu, Inventory inventory, Component component) {
        super(abstractContainerMenu, inventory, component);
    }

    @Shadow @Final private static SimpleContainer CONTAINER;
    @Shadow private static CreativeModeTab selectedTab;
    @Shadow protected abstract void selectTab(CreativeModeTab tab);
    @Shadow private void showTab(CreativeModeTab tab) {}
    @Shadow protected abstract void updateSlotWidgets();
    @Shadow public abstract boolean isInventoryOpen();
    @Shadow private EditBox searchBox;
    @Shadow private @Nullable List<Slot> originalSlots;
    @Shadow private @Nullable Slot destroyItemSlot;
    @Shadow private boolean hasClickedOutside;
    @Shadow private TabNavigationBar tabBarTop;
    @Shadow private TabNavigationBar tabBarBottom;
    @Shadow @Final private TabManager tabManager;

    @Unique private final List<MenuTabButton> menuTabButtons = new ArrayList<>();
    @Unique private boolean skipTabRelease = false;

    @Unique
    private void setImageHeight(int height) {
        if (this.imageHeight == height) return;
        this.imageHeight = height;
        this.topPos = (this.height - this.imageHeight) / 2;
        if (this.searchBox != null) this.searchBox.setY(this.topPos + 6);
        if (this.tabBarTop != null) {
            this.tabBarTop.setY(this.topPos - 28);
            this.tabBarTop.arrangeElements(this.width);
        }
        if (this.tabBarBottom != null) {
            this.tabBarBottom.setY(this.topPos + this.imageHeight - 4);
            this.tabBarBottom.arrangeElements(this.width);
        }
    }

    // Menu tabs get their own buttons at the side instead of a place in the vanilla tab bars.
    // Filtering here instead of CreativeModeTabs.tabs(), because Fabric API replaces that list.
    @WrapOperation(
            method = "init", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/tabs/TabNavigationBar$Builder;addTabToGroup(Lnet/minecraft/client/gui/components/tabs/TabNavigationBar$Align;Lnet/minecraft/client/gui/components/TabButton;Lnet/minecraft/client/gui/components/tabs/Tab;)Lnet/minecraft/client/gui/components/tabs/TabNavigationBar$Builder;"
    ))
    private TabNavigationBar.Builder hideMenuTabsFromTabBars(
            TabNavigationBar.Builder builder,
            TabNavigationBar.Align align,
            TabButton button,
            Tab adapter,
            Operation<TabNavigationBar.Builder> original,
            @Local CreativeModeTab tab
    ) {
        return tab instanceof CreativeMenuTab ? builder : original.call(builder, align, button, adapter);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void addMenuTabButtons(CallbackInfo ci) {
        this.menuTabButtons.clear();
        if (this.minecraft.player == null || !this.minecraft.player.hasInfiniteMaterials()) return;

        ModConfig config = ModConfig.HANDLER.instance();
        List<CreativeMenuTab<?>> tabs = CreativeMenuTabs.MENU_TABS.stream().filter(CreativeMenuTab::shouldDisplay).toList();
        int size = (tabs.size() - 1) * config.tabSpacingY + tabs.size() * 26;
        int x = config.tabAlignment == ModConfig.Alignment.RIGHT ?
                this.leftPos + this.imageWidth + config.tabSpacingX :
                this.leftPos - config.tabSpacingX - 26;
        int y = (this.height - size) / 2;

        for (CreativeMenuTab<?> tab : tabs) {
            MenuTabButton button = new MenuTabButton(x, y, tab, () -> selectedTab == tab, () -> this.selectTab(tab));
            this.menuTabButtons.add(button);
            this.addRenderableWidget(button);
            y += 26 + config.tabSpacingY;
        }
    }

    @Inject(method = "selectTab", at = @At("HEAD"), cancellable = true)
    private void selectMenuTab(CreativeModeTab tab, CallbackInfo ci) {
        if (!(tab instanceof CreativeMenuTab)) return;
        this.showTab(tab);
        ci.cancel();
    }

    @Inject(method = "showTab", at = @At("HEAD"))
    private void beforeShowTab(CreativeModeTab tab, CallbackInfo ci) {
        if (selectedTab instanceof CreativeMenuTab<?> oldTab) {
            if (oldTab != tab) {
                oldTab.remove();
                // Tell the server about the items the menu just returned to the inventory
                if (this.minecraft.player != null) this.minecraft.player.inventoryMenu.broadcastChanges();
            }
            if (this.originalSlots != null) {
                this.menu.slots.clear();
                this.menu.slots.addAll(this.originalSlots);
                this.originalSlots = null;
            }
        }
        // Menu tabs bypass the tab manager, so it must forget the previous tab to allow selecting it again
        if (tab instanceof CreativeMenuTab) this.tabManager.currentTab = null;

        this.setImageHeight(tab instanceof CreativeMenuTab ? 166 : 136);
    }

    @Inject(method = "showTab", at = @At("TAIL"))
    private void afterShowTab(CreativeModeTab tab, CallbackInfo ci) {
        if (this.minecraft.player == null) return;
        AbstractContainerMenu invMenu = this.minecraft.player.inventoryMenu;

        if (tab instanceof CreativeMenuTab<?> menuTab) {
            menuTab.init(this, this.minecraft.player);
            if (this.originalSlots == null) this.originalSlots = ImmutableList.copyOf(this.menu.slots);
            this.menu.slots.clear();

            for (int i = 9; i < 45; i++) {
                this.addWrappedSlot(invMenu.slots.get(i), i, 9 + (i % 9) * 18, i >= 36 ? 142 : 66 + (i / 9) * 18);
            }

            this.destroyItemSlot = new Slot(CONTAINER, 0, 173, 142, Slot.Section.DESTROY_ITEM);
            this.menu.slots.add(this.destroyItemSlot);

            menuTab.getMenu().slots.forEach(slot -> this.addWrappedSlot(slot, slot.index, slot.x, slot.y));

            this.updateSlotWidgets();
            menuTab.subInit();
        } else if (tab.getType() == CreativeModeTab.Type.INVENTORY && ModConfig.HANDLER.instance().inventoryCraftingGrid) {
            this.addWrappedSlot(invMenu.slots.get(0), 0, 173, 20);
            for (int i = 1; i < 5; i++) {
                this.addWrappedSlot(invMenu.slots.get(i), i, 117 + ((i + 1) % 2) * 18, 10 + ((i - 1) / 2) * 18);
            }
            this.updateSlotWidgets();
        }
    }

    @Unique
    private void addWrappedSlot(Slot slot, int index, int x, int y) {
        CreativeModeInventoryScreen.SlotWrapper wrapped = new CreativeModeInventoryScreen.SlotWrapper(slot, index, x, y);
        wrapped.index = this.menu.slots.size();
        this.menu.slots.add(wrapped);
    }

    @WrapOperation(
            method = "showTab", at = @At(
            value = "NEW",
            target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;"
    ))
    private CreativeModeInventoryScreen.SlotWrapper moveSlots(Slot slot, int index, int x, int y, Operation<CreativeModeInventoryScreen.SlotWrapper> original) {
        if (ModConfig.HANDLER.instance().inventoryCraftingGrid && ((index >= 5 && index < 9) || index == 45))
            x -= 27;
        return original.call(slot, index, x, y);
    }

    @Inject(method = "hasClickedOutside", at = @At("RETURN"), cancellable = true)
    private void menuTabButtonsAreInside(double mouseX, double mouseY, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && this.menuTabButtons.stream().anyMatch(button -> button.isMouseOver(mouseX, mouseY))) {
            this.hasClickedOutside = false;
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(
            method = "extractLabels", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"
    ))
    private void drawMenuTabLabels(
            GuiGraphicsExtractor guiGraphics,
            Font font,
            Component title,
            int x,
            int y,
            int color,
            boolean dropShadow,
            Operation<Void> original
    ) {
        if (selectedTab instanceof CreativeMenuTab<?> menuTab) {
            menuTab.drawTitle(
                    (mX, mY, mColor) -> original.call(guiGraphics, font, title, mX, mY, mColor, dropShadow),
                    x,
                    y,
                    color
            );
            guiGraphics.text(font, this.playerInventoryTitle, 9, this.imageHeight - 94, color, dropShadow);
        } else original.call(guiGraphics, font, title, x, y, color, dropShadow);
    }

    @Inject(
            method = "extractBackground",
            at = @At("TAIL")
    )
    //~ gui_extract_parameters
    private void renderTabMenu(GuiGraphicsExtractor guiGraphics, CallbackInfo ci) {
        if (selectedTab instanceof CreativeMenuTab<?> menuTab)
            menuTab.render(this, guiGraphics, guiGraphics.partialTicks(), guiGraphics.mouseX(), guiGraphics.mouseY());
    }
    //~ !gui_extract_parameters

    @WrapOperation(
            method = "slotClicked", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/InventoryMenu;clicked(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V")
    )
    private void modifyInventoryClick(
            InventoryMenu instance,
            int slotIndex,
            int mouseButton,
            ContainerInput clickType,
            Player player,
            Operation<Void> original,
            @Local(ordinal = 0) Slot slot
    ) {
        if (!(selectedTab instanceof CreativeMenuTab<?> menuTab)) {
            original.call(instance, slotIndex, mouseButton, clickType, player);
        } else if (clickType == ContainerInput.QUICK_MOVE && (mouseButton == 0 || mouseButton == 1) && slotIndex >= 0) {
            CreativeMenuTab.CreativeTabMenu<?> tabMenu = menuTab.getMenu();
            if (slot != null && slot.container instanceof Inventory) {
                ItemStack itemStack = tabMenu.quickMoveFromInventory(player, slotIndex);
                while (!itemStack.isEmpty() && ItemStack.isSameItem(slot.getItem(), itemStack))
                    itemStack = tabMenu.quickMoveFromInventory(player, slotIndex);
            } else tabMenu.clicked(slotIndex, mouseButton, clickType, player);
        } else this.menu.clicked(slot == null ? slotIndex : slot.index, mouseButton, clickType, player);
    }

    @Definition(id = "destroyItemSlot", field = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;destroyItemSlot:Lnet/minecraft/world/inventory/Slot;")
    @Expression("? == this.destroyItemSlot")
    @WrapOperation(method = "slotClicked", at = @At(value = "MIXINEXTRAS:EXPRESSION", ordinal = 0))
    private boolean clearMenuTabSlots(
            Object left, Object right, Operation<Boolean> original, @Local(argsOnly = true) ContainerInput clickType
    ) {
        boolean base = original.call(left, right);
        if (!base) return false;
        if (!(selectedTab instanceof CreativeMenuTab)) return true;
        if (clickType == ContainerInput.QUICK_MOVE)
            this.menu.slots.forEach(slot -> {
                if (slot.mayPlace(ItemStack.EMPTY))
                    slot.set(ItemStack.EMPTY);
            });
        return true;
    }

    @Inject(
            method = "keyPressed", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/CreativeModeTab;getType()Lnet/minecraft/world/item/CreativeModeTab$Type;"),
            cancellable = true
    )
    private void menuTabKeyPressed(KeyEvent keyEvent, CallbackInfoReturnable<Boolean> cir) {
        if (selectedTab instanceof CreativeMenuTab<?> menuTab && menuTab.keyPressed(keyEvent))
            cir.setReturnValue(true);
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void allowMenuTabTyping(CharacterEvent characterEvent, CallbackInfoReturnable<Boolean> cir) {
        if (selectedTab instanceof CreativeMenuTab)
            cir.setReturnValue(super.charTyped(characterEvent));
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void menuTabMouseClicked(MouseButtonEvent mouseButtonEvent, boolean isDoubleClick, CallbackInfoReturnable<Boolean> cir) {
        // Switching from a menu tab moves the tab bars, so the rest of this click must not be
        // treated as a click outside the screen (which would throw away the carried stack)
        this.skipTabRelease = false;
        for (TabNavigationBar tabBar : List.of(this.tabBarTop, this.tabBarBottom)) {
            if (mouseButtonEvent.isLeftMouse() && tabBar.isMouseOver(mouseButtonEvent.x(), mouseButtonEvent.y())) {
                tabBar.mouseClicked(mouseButtonEvent, isDoubleClick);
                this.skipTabRelease = true;
                cir.setReturnValue(true);
                return;
            }
        }
        for (MenuTabButton button : this.menuTabButtons) {
            if (mouseButtonEvent.isLeftMouse() && button.isMouseOver(mouseButtonEvent.x(), mouseButtonEvent.y())) {
                button.press();
                cir.setReturnValue(true);
                return;
            }
        }
        if (selectedTab instanceof CreativeMenuTab<?> menuTab && menuTab.mouseClicked(mouseButtonEvent))
            cir.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void menuTabMouseReleased(MouseButtonEvent mouseButtonEvent, CallbackInfoReturnable<Boolean> cir) {
        if (this.skipTabRelease) {
            this.skipTabRelease = false;
            cir.setReturnValue(true);
        } else if (this.menuTabButtons.stream().anyMatch(button -> button.isMouseOver(mouseButtonEvent.x(), mouseButtonEvent.y())))
            cir.setReturnValue(true);
        else if (selectedTab instanceof CreativeMenuTab<?> menuTab && menuTab.mouseReleased(mouseButtonEvent))
            cir.setReturnValue(true);
    }

    @Inject(
            method = "mouseDragged", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z"),
            cancellable = true
    )
    private void menuTabDragged(MouseButtonEvent mouseButtonEvent, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
        if (selectedTab instanceof CreativeMenuTab<?> menuTab && menuTab.mouseDragged(mouseButtonEvent))
            cir.setReturnValue(true);
    }

    @Inject(method = "mouseScrolled", at = @At("RETURN"), cancellable = true)
    private void menuTabScrolled(double mouseX, double mouseY, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && selectedTab instanceof CreativeMenuTab<?> menuTab && menuTab.mouseScrolled(mouseX, mouseY, scrollX, scrollY))
            cir.setReturnValue(true);
    }

    @WrapOperation(
            method = "extractBackground", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/social/EntityPortraitWidget;extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFLnet/minecraft/world/entity/Entity;)V"
    ))
    private void movePaperDoll(GuiGraphicsExtractor guiGraphics, int x1, int y1, int x2, int y2, float a, float b, Entity entity, Operation<Void> original) {
        int offset = ModConfig.HANDLER.instance().inventoryCraftingGrid ? 27 : 0;
        original.call(guiGraphics, x1 - offset, y1, x2 - offset, y2, a, b, entity);
    }

    @WrapOperation(
            method = "extractBackground", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/CreativeModeTab;getBackgroundTexture()Lnet/minecraft/resources/Identifier;"
    ))
    private Identifier swapBackgroundTexture(CreativeModeTab instance, Operation<Identifier> original) {
        if (instance instanceof LoomMenuTab) return ModConfig.HANDLER.instance().altLoomMenu ?
                ALT_LOOM_MENU_BACKGROUND :
                original.call(instance);
        else return this.isInventoryOpen() && ModConfig.HANDLER.instance().inventoryCraftingGrid ?
                CRAFTING_INVENTORY_BACKGROUND :
                original.call(instance);
    }

    @WrapOperation(
            method = "slotClicked", at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/CreativeModeTab;getType()Lnet/minecraft/world/item/CreativeModeTab$Type;"
    ))
    private CreativeModeTab.Type wrapSlotClickedInventoryCheck(CreativeModeTab instance, Operation<CreativeModeTab.Type> original) {
        CreativeModeTab.Type type = original.call(instance);
        return type == CreativeModeTab.Type.CREATIVE_CRAFTING_MENUS_MENU ?
                CreativeModeTab.Type.INVENTORY : type;
    }
}
