package dev.chililisoup.creativecraftingmenus.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;

//? if < 26.2 {
/*import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BannerItem;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.stream.Collectors;
*///?} else {
import net.minecraft.world.item.Items;
//?}

//? if >= 26.4 {
import net.minecraft.util.CommonColors;
//?}

public final class VersionHelper {
    //? if < 26.2 {
    /*private static @Nullable Map<DyeColor, Item> DYE_ITEMS = null;
    private static @Nullable Map<DyeColor, Item> BANNER_ITEMS = null;

    private static Map<DyeColor, Item> getDyeItemMap() {
        if (DYE_ITEMS != null) return DYE_ITEMS;
        DYE_ITEMS = ServerResourceProvider.getFromComponent(DataComponents.DYE).stream().collect(Collectors.toMap(
                item -> item.components().getOrDefault(DataComponents.DYE, DyeColor.WHITE),
                item -> item
        ));
        return DYE_ITEMS;
    }

    private static Map<DyeColor, Item> getBannerItemMap() {
        if (BANNER_ITEMS != null) return BANNER_ITEMS;
        BANNER_ITEMS = ServerResourceProvider.getFromTag(ItemTags.BANNERS).stream().collect(Collectors.toMap(
                item -> item instanceof BannerItem bannerItem ? bannerItem.getColor() : DyeColor.WHITE,
                item -> item
        ));
        return BANNER_ITEMS;
    }
    *///?}

    public static Item getDyeItem(DyeColor color) {
        //? if >= 26.2 {
        return Items.DYE.pick(color);
        //?} else
        //return getDyeItemMap().get(color);
    }

    public static Item getBannerItem(DyeColor color) {
        //? if >= 26.2 {
        return Items.BANNER.pick(color);
        //?} else
        //return getBannerItemMap().get(color);
    }

    public static int getTextureTintColor(DyeColor color) {
        //? if < 26.4
        //return color.getTextureDiffuseColor();
        //? else
        return CommonColors.TEXTURE_TINT_COLORS.pick(color);
    }

    public static void drawScrollingString(GuiGraphicsExtractor guiGraphics, Component text, int center, int minX, int maxX, int minY, int maxY) {
        guiGraphics.textRenderer().acceptScrolling(
                text,
                center,
                minX,
                maxX,
                minY,
                maxY
        );
    }
}
