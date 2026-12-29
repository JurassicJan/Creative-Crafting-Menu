package test;

import dev.chililisoup.creativecraftingmenus.gui.components.MenuTabButton;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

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
            clickTab(context, 1);
            state(context, "start");
            clickSlot(context, 36, true, 1);   // hotbar 0, shift
            state(context, "shift_logs");
            context.takeScreenshot("c_grid");
            clickSlot(context, 0, true, 1);    // result, shift
            state(context, "shift_result");
            // carry a stack through every kind of tab switch
            clickTab(context, 0);
            state(context, "to_anvil");
            clickTab(context, 2);
            state(context, "to_loom");
            clickTab(context, 3);
            state(context, "to_smithing");
            clickGui(context, "category");
            state(context, "carry_category");
            clickGui(context, "inventory");
            state(context, "survival_tab");
            context.takeScreenshot("d_inventory");
            clickTab(context, 1);
            clickSlot(context, 41, false, 1);
            state(context, "A_picked_up");
            clickTab(context, 0);
            state(context, "B_anvil");
            clickTab(context, 2);
            state(context, "C_loom");
            clickTab(context, 3);
            state(context, "D_smithing");
            clickGui(context, "category");
            state(context, "E_category");
            clickGui(context, "inventory");
            state(context, "F_survival");
            clickTab(context, 1);
            state(context, "G_crafting");
            clickSlot(context, 1, false, 3);
            state(context, "H_one_in_grid");
            context.takeScreenshot("e_one");
            clickSlot(context, 41, false, 1);
            state(context, "I_put_back");
            clickTab(context, 0);
            state(context, "J_left_with_item_in_grid");
            context.getInput().pressKey(o -> o.keyInventory);
            context.waitTicks(10);
            context.getInput().pressKey(o -> o.keyInventory);
            context.waitTicks(10);
            state(context, "reopen");
            context.takeScreenshot("g_reopen");
        }
    }

    private static void state(ClientGameTestContext context, String label) {
        context.runOnClient(client -> {
            StringBuilder b = new StringBuilder("STATE " + label + " inv:");
            var inv = client.player.getInventory();
            for (int i = 0; i < 36; i++) if (!inv.getItem(i).isEmpty()) b.append(" ").append(i).append("=").append(inv.getItem(i));
            b.append(" carried=").append(client.player.inventoryMenu.getCarried());
            if (client.gui.screen() instanceof CreativeModeInventoryScreen screen) {
                b.append(" shown:");
                for (var c : screen.children()) if (c instanceof SlotGroup g) for (var w : g.children())
                    if (w.slot().hasItem() && screen.isInventoryOpen() == false && !isMenu()) { }
                    else if (w.slot().hasItem()) b.append(" [").append(w.getX()).append(",").append(w.getY()).append("]").append(w.slot().getItem());
            }
            var server = client.getSingleplayerServer().getPlayerList().getPlayers().get(0).getInventory();
            b.append(" server:");
            for (int i = 0; i < 36; i++) if (!server.getItem(i).isEmpty()) b.append(" ").append(i).append("=").append(server.getItem(i));
            System.out.println(b);
        });
    }

    // menu tab: 0 = result, 1-9 = grid, 9+ = player inventory positions of the screen
    private static void clickSlot(ClientGameTestContext context, int which, boolean shift, int button) {
        double[] pos = context.computeOnClient(client -> {
            int left = (client.getWindow().getGuiScaledWidth() - 195) / 2;
            int top = (client.getWindow().getGuiScaledHeight() - 166) / 2;
            int x = which == 0 ? 134 : which == 1 ? 40 : 9 + (which % 9) * 18;
            int y = which == 0 ? 35 : which == 1 ? 17 : which >= 36 ? 142 : 66 + (which / 9) * 18;
            double s = client.getWindow().getGuiScale();
            return new double[]{(left + x + 8) * s, (top + y + 8) * s};
        });
        context.getInput().setCursorPos(pos[0], pos[1]);
        context.waitTicks(2);
        if (shift) context.runOnClient(client -> {
            var event = new MouseButtonEvent(pos[0] / client.getWindow().getGuiScale(), pos[1] / client.getWindow().getGuiScale(),
                    new MouseButtonInfo(button, InputConstants.MOD_SHIFT));
            client.gui.screen().mouseClicked(event, false);
            client.gui.screen().mouseReleased(event);
        });
        else context.getInput().pressMouse(button);
        context.waitTicks(10);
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
            if (client.gui.screen().children().stream().anyMatch(c -> c instanceof MenuTabButton m && isMenu()))
                y = inv ? (client.getWindow().getGuiScaledHeight() + 166) / 2 + 16 : (client.getWindow().getGuiScaledHeight() - 166) / 2 - 16;
            return new double[]{x * s, y * s};
        }));
    }

    private static boolean isMenu() {
        try {
            var f = CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");
            f.setAccessible(true);
            return f.get(null) instanceof dev.chililisoup.creativecraftingmenus.gui.CreativeMenuTab;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
