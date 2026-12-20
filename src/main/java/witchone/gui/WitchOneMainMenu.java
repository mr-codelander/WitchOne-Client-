package witchone.gui;

import java.io.IOException;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiSelectWorld;
import net.minecraft.client.multiplayer.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.util.ResourceLocation;

/** Main menu: the artwork already contains the WitchOne name, so no extra title is drawn. */
public final class WitchOneMainMenu extends GuiScreen {
    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("witchone", "textures/gui/mainmenu.png");

    @Override
    public void initGui() {
        this.buttonList.clear();
        int leftX = Math.max(12, (int) (this.width * 0.145F));
        int menuWidth = Math.min(230, Math.max(176, (int) (this.width * 0.27F)));
        int buttonHeight = 28;
        int firstY = Math.min(this.height - 78, (int) (this.height * 0.705F));
        this.buttonList.add(new WitchOneButton(1, leftX, firstY, menuWidth, buttonHeight, "Singleplayer"));
        this.buttonList.add(new WitchOneButton(2, leftX, firstY + 36, menuWidth, buttonHeight, "Multiplayer"));

        int topY = 12;
        int gap = 7;
        int exitW = 66, accountW = 92, settingsW = 82;
        int right = this.width - 12;
        // Mirrored order from the reference mockup: Settings, Accounts, Exit (left to right).
        this.buttonList.add(new WitchOneButton(7, right - exitW, topY, exitW, 24, "Exit"));
        right -= exitW + gap;
        this.buttonList.add(new WitchOneButton(6, right - accountW, topY, accountW, 24, "Accounts"));
        right -= accountW + gap;
        this.buttonList.add(new WitchOneButton(5, right - settingsW, topY, settingsW, 24, "Settings"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button == null || !button.enabled) return;
        switch (button.id) {
            case 1:
                this.mc.displayGuiScreen(new GuiSelectWorld(this));
                break;
            case 2:
                this.mc.displayGuiScreen(new GuiMultiplayer(this));
                break;
            case 5:
                this.mc.displayGuiScreen(new WitchOneSettingsScreen(this));
                break;
            case 6:
                this.mc.displayGuiScreen(new WitchOneAccountsScreen(this));
                break;
            case 7:
                this.mc.shutdown();
                break;
            default:
                break;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        try {
            this.mc.getTextureManager().bindTexture(BACKGROUND);
            this.drawModalRectWithCustomSizedTexture(0, 0, 0.0F, 0.0F,
                    this.width, this.height, (float) this.width, (float) this.height);
        } catch (Throwable missingArtwork) {
            this.drawDefaultBackground();
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
