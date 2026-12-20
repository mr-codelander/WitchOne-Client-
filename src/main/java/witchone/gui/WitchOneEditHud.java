package witchone.gui;

import java.io.IOException;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import witchone.hud.HudElement;
import witchone.core.WitchOneClient;

public final class WitchOneEditHud extends GuiScreen {
    private HudElement dragging;
    private int dragOffsetX, dragOffsetY;

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        for (HudElement element : WitchOneClient.getHud().elements()) {
            Gui.drawRect(element.x, element.y, element.x + element.width,
                    element.y + element.height, 0x553F1762);
            Gui.drawRect(element.x, element.y, element.x + element.width,
                    element.y + 1, 0xFFFF70F2);
            this.fontRendererObj.drawStringWithShadow(element.title,
                    element.x + 5, element.y + 5, 0xFFFFFFFF);
        }
        this.drawCenteredString(this.fontRendererObj, "DRAG HUD ELEMENTS  |  ESC TO SAVE",
                this.width / 2, this.height - 18, 0xFFD5A5FF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            HudElement[] elements = WitchOneClient.getHud().elements();
            for (int i = elements.length - 1; i >= 0; i--) {
                HudElement element = elements[i];
                if (mouseX >= element.x && mouseX <= element.x + element.width
                        && mouseY >= element.y && mouseY <= element.y + element.height) {
                    dragging = element;
                    dragOffsetX = mouseX - element.x;
                    dragOffsetY = mouseY - element.y;
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (dragging != null && clickedMouseButton == 0) {
            dragging.x = Math.max(0, Math.min(this.width - dragging.width, mouseX - dragOffsetX));
            dragging.y = Math.max(0, Math.min(this.height - dragging.height, mouseY - dragOffsetY));
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = null;
        WitchOneClient.save();
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1 || keyCode == 184) {
            WitchOneClient.save();
            this.mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }
}
