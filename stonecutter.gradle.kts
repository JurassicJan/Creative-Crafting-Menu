plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.4"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    replacements {
        string(current.parsed >= "26.2") {
            replace("Minecraft.getInstance().screen", "Minecraft.getInstance().gui.screen()")
            replace("Minecraft.getInstance().setScreen", "Minecraft.getInstance().gui.setScreen")
        }

        string(current.parsed >= "26.4") {
            replace("net.minecraft.client.renderer.RenderPipelines", "net.minecraft.client.gui.GuiPipeline")
            replace("RenderPipelines.GUI_TEXTURED", "GuiPipeline.TEXTURED")
        }

        string(current.parsed >= "26.4", "gui_extract_parameters") {
            replace(
                "GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, boolean hovered, float partialTick",
                "GuiGraphicsExtractor guiGraphics, boolean hovered"
            )
            replace(
                "GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick",
                "GuiGraphicsExtractor guiGraphics"
            )
            replace("(guiGraphics, mouseX, mouseY, partialTick)", "(guiGraphics)")
            replace("mouseX", "guiGraphics.mouseX()")
            replace("mouseY", "guiGraphics.mouseY()")
            replace("partialTick", "guiGraphics.partialTicks()")
        }
    }
}
