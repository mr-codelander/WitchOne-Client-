package witchone.gui;

import java.io.IOException;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiButton;

public final class WitchOneSettingsScreen extends GuiScreen {
    private final GuiScreen parent;

    public WitchOneSettingsScreen(GuiScreen parent) { this.parent = parent; }

    @Override
    public void initGui() {
        this.buttonList.clear();
        int x = this.width / 2 - 112;
        int y = this.height / 2 - 54;
        this.buttonList.add(new WitchOneButton(1, x, y, 224, 26, "Minecraft Settings"));
        this.buttonList.add(new WitchOneButton(2, x, y + 34, 224, 26, "Client Modules"));
        this.buttonList.add(new WitchOneButton(3, x, y + 68, 224, 26, "Edit HUD"));
        this.buttonList.add(new WitchOneButton(4, x, y + 102, 224, 26, "Back"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case 1: this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings)); break;
            case 2: this.mc.displayGuiScreen(new WitchOneClickGui()); break;
            case 3: this.mc.displayGuiScreen(new WitchOneEditHud()); break;
            case 4: this.mc.displayGuiScreen(this.parent); break;
            default: break;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj, "WITCHONE SETTINGS", this.width / 2, this.height / 2 - 92, 0xFFD4A0FF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
