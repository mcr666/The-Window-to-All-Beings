package winbeings.client.gui;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import winbeings.client.SpiritReviewState;

public class SpiritReviewScreen extends Screen {
    private static final String PREFIX = "screen.win_beings.spirit_review.";
    private static final int PANEL_W = 340;
    private static final int PANEL_H = 236;
    private static final int PADDING = 8;
    private static final int CONTENT_TOP = 28;
    private static final int LINE_SPACING = 10;
    private static final int SECTION_GAP = 6;

    private static final int COLOR_OUTER_BORDER = 0xFF091426;
    private static final int COLOR_BORDER = 0xFF2E5C9A;
    private static final int COLOR_PANEL = 0xFF12263F;
    private static final int COLOR_PANEL_INNER = 0xFF17314F;
    private static final int COLOR_DIVIDER = 0xFF2E5C9A;
    private static final int COLOR_TITLE = 0xFFE3F0FF;
    private static final int COLOR_STAGE = 0xFF7FD0FF;
    private static final int COLOR_BODY = 0xFFB9D1EE;
    private static final int COLOR_FOOTER = 0xFF6C8FBE;

    public SpiritReviewScreen() {
        super(Component.translatable(PREFIX + "title"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int ox = (this.width - PANEL_W) / 2;
        int oy = (this.height - PANEL_H) / 2;

        drawPanel(graphics, ox, oy);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, oy + 10, COLOR_TITLE);
        graphics.fill(ox + PADDING + 2, oy + 22, ox + PANEL_W - PADDING - 2, oy + 23, COLOR_DIVIDER);

        Player player = this.minecraft.player;
        SpiritReviewState state = SpiritReviewState.of(player);

        int x = ox + PADDING;
        int y = oy + CONTENT_TOP;
        y = renderSection(graphics, x, y, PREFIX + "section.species",
                state.speciesName(), state.speciesDescription(), null);
        y = renderSection(graphics, x, y, PREFIX + "section.intelligence",
                state.intelligenceName(), state.intelligenceDescription(), null);
        renderSection(graphics, x, y, PREFIX + "section.spirit",
                state.spiritName(), state.spiritDescription(), state.spiritSystemName());

        graphics.drawCenteredString(this.font,
                Component.translatable(PREFIX + "footer"),
                this.width / 2, oy + PANEL_H - 13, COLOR_FOOTER);
    }

    private int renderSection(GuiGraphics graphics, int x, int y, String headerKey,
                              Component name, Component description, Component spiritSystem) {
        graphics.drawString(this.font, Component.translatable(headerKey), x, y, COLOR_STAGE, false);
        y += 11;
        graphics.drawString(this.font, name, x, y, COLOR_TITLE, false);
        y += LINE_SPACING;
        List<FormattedCharSequence> lines = this.font.split(description, PANEL_W - PADDING * 2);
        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.font, line, x, y, COLOR_BODY, false);
            y += LINE_SPACING;
        }
        if (spiritSystem != null) {
            Component line = Component.translatable(PREFIX + "spirit_system.label").append(spiritSystem);
            for (FormattedCharSequence wrapped : this.font.split(line, PANEL_W - PADDING * 2)) {
                graphics.drawString(this.font, wrapped, x, y, COLOR_BODY, false);
                y += LINE_SPACING;
            }
        }
        return y + SECTION_GAP;
    }

    private void drawPanel(GuiGraphics graphics, int ox, int oy) {
        graphics.fill(ox, oy, ox + PANEL_W, oy + PANEL_H, COLOR_OUTER_BORDER);
        graphics.fill(ox + 1, oy + 1, ox + PANEL_W - 1, oy + PANEL_H - 1, COLOR_BORDER);
        graphics.fill(ox + 2, oy + 2, ox + PANEL_W - 2, oy + PANEL_H - 2, COLOR_PANEL);
        graphics.fill(ox + 3, oy + 3, ox + PANEL_W - 3, oy + PANEL_H - 3, COLOR_PANEL_INNER);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
