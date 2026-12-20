package witchone.gui;

import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.util.EnumChatFormatting;

/** Account information screen. Microsoft sign-in remains managed by the user's normal launcher. */
public final class WitchOneAccountsScreen extends GuiScreen {
    private final GuiScreen parent;

    public WitchOneAccountsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        this.buttonList.add(new WitchOneButton(0, this.width / 2 - 75,
                this.height - 42, 150, 26, "Back"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 0) this.mc.displayGuiScreen(this.parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int center = this.width / 2;
        this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.LIGHT_PURPLE + "WitchOne Accounts", center, 72, 0xFFFFFF);
        this.drawCenteredString(this.fontRendererObj, "Current profile", center, 124, 0xAAAAAA);
        String username = this.mc.getSession() == null ? "Unknown" : this.mc.getSession().getUsername();
        this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + username, center, 143, 0xFFFFFF);
        this.drawCenteredString(this.fontRendererObj, "Manage Microsoft accounts in your Minecraft launcher.", center, 176, 0xBBBBBB);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
