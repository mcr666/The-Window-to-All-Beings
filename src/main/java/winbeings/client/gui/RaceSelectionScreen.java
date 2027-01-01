package winbeings.client.gui;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.WinBeings;

import winbeings.network.ChooseRacePayload;
import winbeings.race.Race;
import winbeings.race.RaceRegistry;

/**
 * 首次打开述灵时的种族选择界面（羊皮纸双栏布局）。
 */
public class RaceSelectionScreen extends Screen {
    private static final int PANEL_W = 420;
    private static final int PANEL_H = 236;
    private static final int LIST_X = 14;
    private static final int LIST_Y = 36;
    private static final int ROW_W = 148;
    private static final int ROW_H = 34;
    private static final int ROW_GAP = 6;
    private static final int DETAIL_X = 176;
    private static final int DETAIL_Y = 36;
    private static final int DETAIL_W = 230;
    private static final int CONFIRM_W = 84;
    private static final int CONFIRM_H = 20;
    private static final int LINE_SPACING = 11;
    private static final int PANEL_TEXTURE_W = 480;
    private static final int PANEL_TEXTURE_H = 640;
    private static final ResourceLocation PANEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/panel.png");

    private static final int COLOR_BORDER_SOFT = 0xFFB89B5E;
    private static final int COLOR_ROW = 0xFFE6D3A8;
    private static final int COLOR_ROW_HOVER = 0xFFEAD8AE;
    private static final int COLOR_ROW_SELECTED = 0xFFE0C78F;
    private static final int COLOR_TEXT = 0xFF5C3A1E;
    private static final int COLOR_TEXT_MUTED = 0xFF998866;
    private static final int COLOR_BUTTON = 0xFFD9BE84;
    private static final int COLOR_BUTTON_HOVER = 0xFFE7CE97;
    private static final int COLOR_BUTTON_DISABLED = 0xFFCFC0A0;
    private static final int COLOR_BUTTON_BORDER = 0xFF6B4E1E;

    private final List<Race> races = RaceRegistry.all();
    private int selectedIndex = -1;

    public RaceSelectionScreen() {
        super(Component.translatable("screen.win_beings.race_select.title"));
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return (this.height - PANEL_H) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int ox = panelX();
        int oy = panelY();
        drawPanel(graphics, ox, oy);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, oy + 8, COLOR_TEXT);

        renderList(graphics, ox, oy, mouseX, mouseY);
        renderDetail(graphics, ox, oy);
        renderConfirmButton(graphics, ox, oy, mouseX, mouseY);

        graphics.drawCenteredString(this.font,
                Component.translatable("screen.win_beings.race_select.footer"),
                this.width / 2, oy + PANEL_H - 13, COLOR_TEXT_MUTED);
    }

    private void drawPanel(GuiGraphics graphics, int ox, int oy) {
        graphics.blit(PANEL_TEXTURE, ox, oy, PANEL_W, PANEL_H,
                0.0F, 0.0F, PANEL_TEXTURE_W, PANEL_TEXTURE_H, PANEL_TEXTURE_W, PANEL_TEXTURE_H);
    }

    private void renderList(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        for (int i = 0; i < this.races.size(); i++) {
            Race race = this.races.get(i);
            int x = ox + LIST_X;
            int y = oy + LIST_Y + i * (ROW_H + ROW_GAP);
            boolean hovered = isInside(mouseX, mouseY, x, y, ROW_W, ROW_H);
            int background = i == this.selectedIndex ? COLOR_ROW_SELECTED : (hovered ? COLOR_ROW_HOVER : COLOR_ROW);
            graphics.fill(x, y, x + ROW_W, y + ROW_H, background);
            graphics.fill(x, y, x + ROW_W, y + 1, COLOR_BORDER_SOFT);
            graphics.fill(x, y + ROW_H - 1, x + ROW_W, y + ROW_H, COLOR_BORDER_SOFT);
            graphics.fill(x, y, x + 1, y + ROW_H, COLOR_BORDER_SOFT);
            graphics.fill(x + ROW_W - 1, y, x + ROW_W, y + ROW_H, COLOR_BORDER_SOFT);
            graphics.renderItem(new ItemStack(race.icon()), x + 8, y + 9);
            graphics.drawString(this.font, Component.translatable(race.nameKey()), x + 34, y + 13, COLOR_TEXT, false);
        }
    }

    private void renderDetail(GuiGraphics graphics, int ox, int oy) {
        int x = ox + DETAIL_X;
        int y = oy + DETAIL_Y;
        if (this.selectedIndex < 0) {
            graphics.drawString(this.font, Component.translatable("screen.win_beings.race_select.empty"),
                    x, y, COLOR_TEXT_MUTED, false);
            return;
        }
        Race race = this.races.get(this.selectedIndex);
        graphics.drawString(this.font, Component.translatable(race.nameKey()), x, y, COLOR_TEXT, false);
        y += 18;
        List<FormattedCharSequence> lines = this.font.split(Component.translatable(race.descriptionKey()), DETAIL_W);
        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.font, line, x, y, COLOR_TEXT, false);
            y += LINE_SPACING;
        }
        y += 8;
        for (String traitKey : race.traitKeys()) {
            List<FormattedCharSequence> traitLines = this.font.split(
                    Component.literal("· ").append(Component.translatable(traitKey)), DETAIL_W);
            for (FormattedCharSequence line : traitLines) {
                graphics.drawString(this.font, line, x, y, COLOR_TEXT, false);
                y += LINE_SPACING;
            }
        }
    }

    private void renderConfirmButton(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        int x = confirmX(ox);
        int y = confirmY(oy);
        boolean hovered = isInside(mouseX, mouseY, x, y, CONFIRM_W, CONFIRM_H);
        boolean enabled = this.selectedIndex >= 0;
        int background = !enabled ? COLOR_BUTTON_DISABLED : (hovered ? COLOR_BUTTON_HOVER : COLOR_BUTTON);
        graphics.fill(x, y, x + CONFIRM_W, y + CONFIRM_H, background);
        graphics.fill(x, y, x + CONFIRM_W, y + 1, COLOR_BUTTON_BORDER);
        graphics.fill(x, y + CONFIRM_H - 1, x + CONFIRM_W, y + CONFIRM_H, COLOR_BUTTON_BORDER);
        graphics.fill(x, y, x + 1, y + CONFIRM_H, COLOR_BUTTON_BORDER);
        graphics.fill(x + CONFIRM_W - 1, y, x + CONFIRM_W, y + CONFIRM_H, COLOR_BUTTON_BORDER);
        Component label = Component.translatable("screen.win_beings.race_select.confirm");
        graphics.drawString(this.font, label, x + (CONFIRM_W - this.font.width(label)) / 2,
                y + (CONFIRM_H - 8) / 2, enabled ? COLOR_TEXT : COLOR_TEXT_MUTED, false);
    }

    private int confirmX(int ox) {
        return ox + PANEL_W - 14 - CONFIRM_W;
    }

    private int confirmY(int oy) {
        return oy + PANEL_H - 26 - CONFIRM_H;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int ox = panelX();
        int oy = panelY();
        for (int i = 0; i < this.races.size(); i++) {
            int x = ox + LIST_X;
            int y = oy + LIST_Y + i * (ROW_H + ROW_GAP);
            if (isInside(mouseX, mouseY, x, y, ROW_W, ROW_H)) {
                this.selectedIndex = i;
                return true;
            }
        }
        if (this.selectedIndex >= 0 && isInside(mouseX, mouseY, confirmX(ox), confirmY(oy), CONFIRM_W, CONFIRM_H)) {
            Race race = this.races.get(this.selectedIndex);
            PacketDistributor.sendToServer(new ChooseRacePayload(race.id()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
