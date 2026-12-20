package witchone.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.FontRenderer;

/** Purple WitchOne button, drawn without the vanilla grey gradient. */
public class WitchOneButton extends GuiButton {
    public WitchOneButton(int id, int x, int y, int width, int height, String text) {
        super(id, x, y, width, height, text);
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!this.visible) return;
        this.hovered = mouseX >= this.xPosition && mouseY >= this.yPosition
                && mouseX < this.xPosition + this.width && mouseY < this.yPosition + this.height;
        int fill = !this.enabled ? 0xC0181028 : (this.hovered ? 0xE05E1698 : 0xD02C0B4B);
        int edge = this.hovered ? 0xFFCE8BFF : 0xFF7D2CC2;
        Gui.drawRect(this.xPosition, this.yPosition, this.xPosition + this.width,
                this.yPosition + this.height, fill);
        Gui.drawRect(this.xPosition, this.yPosition, this.xPosition + this.width,
                this.yPosition + 1, edge);
        Gui.drawRect(this.xPosition, this.yPosition + this.height - 1,
                this.xPosition + this.width, this.yPosition + this.height, edge);
        FontRenderer font = mc.fontRendererObj;
        int color = this.enabled ? 0xFFFFFF : 0x999999;
        font.drawStringWithShadow(this.displayString,
                this.xPosition + (this.width - font.getStringWidth(this.displayString)) / 2.0F,
                this.yPosition + (this.height - 8) / 2.0F, color);
    }
}
