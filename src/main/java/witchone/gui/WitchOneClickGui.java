package witchone.gui;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import witchone.core.ClientModule;
import witchone.core.WitchOneClient;

public final class WitchOneClickGui extends GuiScreen {
    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int x = this.width / 2 - 170, y = 30, w = 340;
        Gui.drawRect(x, y, x + w, this.height - 26, 0xEE10091B);
        Gui.drawRect(x, y, x + w, y + 2, 0xFF9B42D8);
        this.drawCenteredString(this.fontRendererObj, "WITCHONE  |  CLICKGUI", this.width / 2, y + 12, 0xFFE0FF);
        List<ClientModule> modules = WitchOneClient.getModules();
        int rowY = y + 38;
        for (int i = 0; i < modules.size(); i++) {
            ClientModule module = modules.get(i);
            int color = !module.isImplemented() ? 0xFF777777 : (module.isEnabled() ? 0xFFD59BFF : 0xFFEEEEEE);
            Gui.drawRect(x + 12, rowY + i * 22, x + w - 12, rowY + i * 22 + 19,
                    module.isEnabled() ? 0xAA4B176F : 0x8830203A);
            String state = !module.isImplemented() ? "PLANNED" : (module.isEnabled() ? "ON" : "OFF");
            this.fontRendererObj.drawStringWithShadow(module.getName(), x + 22, rowY + i * 22 + 5, color);
            this.fontRendererObj.drawStringWithShadow(state, x + w - 70, rowY + i * 22 + 5, color);
        }
        this.drawCenteredString(this.fontRendererObj, "Right Shift / ESC: close", this.width / 2, this.height - 18, 0xFFB88BDA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            int x = this.width / 2 - 170, rowY = 30 + 38;
            int index = (mouseY - rowY) / 22;
            if (mouseX >= x + 12 && mouseX <= x + 328 && mouseY >= rowY
                    && index >= 0 && index < WitchOneClient.getModules().size()) {
                ClientModule module = WitchOneClient.getModules().get(index);
                module.toggle();
                WitchOneClient.save();
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1 || keyCode == 54) {
            this.mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }
}
