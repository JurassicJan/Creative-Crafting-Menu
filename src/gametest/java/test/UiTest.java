package test;

import dev.chililisoup.creativecraftingmenus.gui.components.MenuTabButton;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

public class UiTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext sp = context.worldBuilder().create()) {
            sp.getServer().runCommand("gamemode creative @a");
            sp.getServer().runCommand("item replace entity @a hotbar.0 with minecraft:oak_log 64");
            context.waitTicks(40);
            context.getInput().pressKey(o -> o.keyInventory);
            context.waitForScreen(CreativeModeInventoryScreen.class);
            context.waitTicks(10);
            context.takeScreenshot("a_open");
            for (int i = 0; i < 4; i++) {
                clickTab(context, i);
                context.takeScreenshot("b_tab" + i);
            }
            // crafting tab: shift-click the logs into the grid
            clickTab(context, 1);
            clickSlot(context, 9, 142);
            context.takeScreenshot("c_craft");
            clickTab(context, 0);
            clickTab(context, 3);
            clickGui(context, "inventory");
            context.takeScreenshot("d_inventory");
            clickTab(context, 2);
            clickGui(context, "category");
            context.takeScreenshot("e_category");
            clickGui(context, "inventory");
            clickTab(context, 1);
            context.takeScreenshot("f_again");
            context.getInput().pressKey(o -> o.keyInventory);
            context.waitTicks(10);
            context.getInput().pressKey(o -> o.keyInventory);
            context.waitTicks(10);
            context.takeScreenshot("g_reopen");
        }
    }

    private static void click(ClientGameTestContext context, double[] pos) {
        context.getInput().setCursorPos(pos[0], pos[1]);
        context.waitTicks(2);
        context.getInput().pressMouse(1);
        context.waitTicks(10);
    }

    private static void clickTab(ClientGameTestContext context, int index) {
        click(context, context.computeOnClient(client -> {
            MenuTabButton b = client.gui.screen().children().stream()
                    .filter(c -> c instanceof MenuTabButton).map(c -> (MenuTabButton) c).toList().get(index);
            double s = client.getWindow().getGuiScale();
            return new double[]{(b.getX() + 13) * s, (b.getY() + 13) * s};
        }));
    }

    private static void clickSlot(ClientGameTestContext context, int x, int y) {
        context.getInput().holdShift();
        click(context, context.computeOnClient(client -> {
            double s = client.getWindow().getGuiScale();
            int left = (client.getWindow().getGuiScaledWidth() - 195) / 2;
            int top = (client.getWindow().getGuiScaledHeight() - 166) / 2;
            return new double[]{(left + x + 8) * s, (top + y + 8) * s};
        }));
        context.getInput().releaseShift();
    }

    // inventory tab: bottom right; first category tab: top left
    private static void clickGui(ClientGameTestContext context, String which) {
        click(context, context.computeOnClient(client -> {
            double s = client.getWindow().getGuiScale();
            int left = (client.getWindow().getGuiScaledWidth() - 195) / 2;
            int h = ((CreativeModeInventoryScreen) client.gui.screen()).isInventoryOpen() ? 136 : 136;
            int top = (client.getWindow().getGuiScaledHeight() - h) / 2;
            boolean inv = which.equals("inventory");
            int x = inv ? left + 195 - 13 : left + 13;
            int y = inv ? top + h + 16 : top - 16;
            // a menu tab is taller than a vanilla tab
            if (client.gui.screen().children().stream().anyMatch(c -> c instanceof MenuTabButton m && isMenu(client)))
                y = inv ? (client.getWindow().getGuiScaledHeight() + 166) / 2 + 16 : (client.getWindow().getGuiScaledHeight() - 166) / 2 - 16;
            return new double[]{x * s, y * s};
        }));
    }

    private static boolean isMenu(net.minecraft.client.Minecraft client) {
        try {
            var f = CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");
            f.setAccessible(true);
            return f.get(null) instanceof dev.chililisoup.creativecraftingmenus.gui.CreativeMenuTab;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
