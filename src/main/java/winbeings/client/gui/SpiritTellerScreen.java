package winbeings.client.gui;

import java.util.HashSet;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import winbeings.WinBeings;
import winbeings.ability.AbilityService;
import winbeings.ability.SpiritAbility;
import winbeings.client.SpiritTellerState;
import winbeings.registry.WBItems;

public class SpiritTellerScreen extends Screen {
    private static final int PANEL_W = 360;
    private static final int PANEL_H = 210;
    private static final int PREVIEW_X = 10;
    private static final int PREVIEW_Y = 26;
    private static final int PREVIEW_W = 140;
    private static final int PREVIEW_H = 66;
    private static final int DIVIDER_X = 156;
    private static final int ATTR_X = 12;
    private static final int ATTR_Y = 98;
    private static final int ATTR_BAR_WIDTH = 136;
    private static final int ATTR_BAR_HEIGHT = 6;
    private static final int RIGHT_X = 164;
    private static final int RIGHT_Y = 26;
    private static final int LINE_SPACING = 11;
    private static final int INSPECT_BUTTON_W = 64;
    private static final int INSPECT_BUTTON_H = 18;
    private static final int INSPECT_BUTTON_MARGIN_RIGHT = 10;
    private static final int INSPECT_BUTTON_MARGIN_BOTTOM = 8;
    private static final int PANEL_TEXTURE_W = 480;
    private static final int PANEL_TEXTURE_H = 640;
    private static final ResourceLocation PANEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/panel.png");

    private static final int COLOR_BORDER = 0xFF8B6914;
    private static final int COLOR_BORDER_SOFT = 0xFFB89B5E;
    private static final int COLOR_PREVIEW_BG = 0xFFE6D3A8;
    private static final int COLOR_TEXT = 0xFF5C3A1E;
    private static final int COLOR_TEXT_MUTED = 0xFF998866;
    private static final int COLOR_BUTTON = 0xFFE3CC9B;
    private static final int COLOR_BUTTON_HOVER = 0xFFEDD9B0;
    private static final int COLOR_BAR_BORDER = 0xFF2B1B0C;
    private static final int COLOR_BAR_BG = 0xFF4A3520;
    private static final int COLOR_BAR_FILL = 0xFF7FBF3F;
    private static final int COLOR_CULTIVATION_BAR_FILL = 0xFF3F7FBF;

    private static final String[] INTELLIGENCE_HINT_KEYS = {
            "screen.win_beings.spirit_teller.hint.intelligence.time",
            "screen.win_beings.spirit_teller.hint.intelligence.biome",
            "screen.win_beings.spirit_teller.hint.intelligence.advancement",
            "screen.win_beings.spirit_teller.hint.intelligence.item"
    };

    private static final String[] CULTIVATION_HINT_KEYS = {
            "screen.win_beings.spirit_teller.hint.cultivation.start",
            "screen.win_beings.spirit_teller.hint.cultivation.placeholder"
    };

    private static final String[] MORTAL_CULTIVATION_HINT_KEYS = {
            "screen.win_beings.spirit_teller.hint.cultivation.mortal"
    };

    private int abilityLineX;
    private int abilityLineY;
    private int abilityLineW;
    private int abilityLineH;

    public SpiritTellerScreen() {
        super(Component.translatable("screen.win_beings.spirit_teller.title"));
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return (this.height - PANEL_H) / 2;
    }

    private int inspectButtonX(int originX) {
        return originX + PANEL_W - INSPECT_BUTTON_W - INSPECT_BUTTON_MARGIN_RIGHT;
    }

    private int inspectButtonY(int originY) {
        return originY + PANEL_H - INSPECT_BUTTON_H - INSPECT_BUTTON_MARGIN_BOTTOM;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int ox = panelX();
        int oy = panelY();
        Player player = this.minecraft.player;

        drawPanel(graphics, ox, oy);
        graphics.renderItem(new ItemStack(WBItems.SPIRIT_TELLER.get()), ox + 8, oy + 4);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, oy + 8, COLOR_TEXT);

        renderPreview(graphics, ox, oy, mouseX, mouseY, player);

        int dividerX = ox + DIVIDER_X;
        graphics.fill(dividerX, oy + 26, dividerX + 1, oy + PANEL_H - 12, 0x558B6914);

        SpiritTellerState state = SpiritTellerState.of(player);
        renderAttributes(graphics, ox, oy, player, state, mouseX, mouseY);
        renderHints(graphics, ox, oy, state);
        renderInspectButton(graphics, ox, oy, mouseX, mouseY);

        graphics.drawCenteredString(this.font,
                Component.translatable("screen.win_beings.spirit_teller.footer"),
                this.width / 2, this.height - 13, COLOR_TEXT_MUTED);
    }

    private void drawPanel(GuiGraphics graphics, int ox, int oy) {
        graphics.blit(PANEL_TEXTURE, ox, oy, PANEL_W, PANEL_H,
                0.0F, 0.0F, PANEL_TEXTURE_W, PANEL_TEXTURE_H, PANEL_TEXTURE_W, PANEL_TEXTURE_H);
    }

    private void renderPreview(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY, Player player) {
        int x0 = ox + PREVIEW_X;
        int y0 = oy + PREVIEW_Y;
        int x1 = x0 + PREVIEW_W;
        int y1 = y0 + PREVIEW_H;
        graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, COLOR_BORDER_SOFT);
        graphics.fill(x0, y0, x1, y1, COLOR_PREVIEW_BG);

        if (player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,
                    x0 + 3, y0 + 3, x1 - 3, y1 - 3, 30, 0, mouseX, mouseY, player);
        }
    }

    private void renderAttributes(GuiGraphics graphics, int ox, int oy, Player player, SpiritTellerState state,
                                  int mouseX, int mouseY) {
        int x = ox + ATTR_X;
        int y = oy + ATTR_Y;
        if (player != null) {
            graphics.drawString(this.font, player.getName(), x, y, COLOR_TEXT, false);
        }
        y += 14;
        y = drawAttribute(graphics, x, y, state.race());
        y = drawAttribute(graphics, x, y, state.diet());
        Component intelligenceValue = state.intelligence().copy().append(" ").append(state.intelligenceProgress());
        y = drawAttribute(graphics, x, y, intelligenceValue);
        drawProgressBar(graphics, x, y, ATTR_BAR_WIDTH, state.experienceProgress(), COLOR_BAR_FILL);
        y += ATTR_BAR_HEIGHT + 4;
        y = drawAttribute(graphics, x, y, state.spirit());
        int cultivationBarY = y + 1;
        drawProgressBar(graphics, x, cultivationBarY, ATTR_BAR_WIDTH, state.cultivationProgress(), COLOR_CULTIVATION_BAR_FILL);
        Component abilityLine = Component.translatable("screen.win_beings.spirit_teller.ability_system.label")
                .append(state.abilitySystem());
        int abilityY = cultivationBarY + ATTR_BAR_HEIGHT + 5;
        this.abilityLineX = x;
        this.abilityLineY = abilityY;
        this.abilityLineW = ATTR_BAR_WIDTH;
        this.abilityLineH = 9;
        boolean hovered = mouseX >= this.abilityLineX && mouseX < this.abilityLineX + this.abilityLineW
                && mouseY >= this.abilityLineY && mouseY < this.abilityLineY + this.abilityLineH;
        graphics.drawString(this.font, fitWidth(abilityLine.getString(), ATTR_BAR_WIDTH),
                x, abilityY, hovered ? COLOR_BORDER : COLOR_TEXT, false);
    }

    private String fitWidth(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, maxWidth - this.font.width("…")) + "…";
    }

    private int drawAttribute(GuiGraphics graphics, int x, int y, Component value) {
        graphics.drawString(this.font, value, x, y, COLOR_TEXT, false);
        return y + LINE_SPACING;
    }

    private void drawProgressBar(GuiGraphics graphics, int x, int y, int width, float progress, int fillColor) {
        float clampedProgress = Math.max(0.0F, Math.min(1.0F, progress));
        int filled = Math.round(width * clampedProgress);
        graphics.fill(x - 1, y - 1, x + width + 1, y + ATTR_BAR_HEIGHT + 1, COLOR_BAR_BORDER);
        graphics.fill(x, y, x + width, y + ATTR_BAR_HEIGHT, COLOR_BAR_BG);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + ATTR_BAR_HEIGHT, fillColor);
        }
    }

    private void renderInspectButton(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        int x = inspectButtonX(ox);
        int y = inspectButtonY(oy);
        boolean hovered = mouseX >= x && mouseX < x + INSPECT_BUTTON_W && mouseY >= y && mouseY < y + INSPECT_BUTTON_H;
        graphics.fill(x - 1, y - 1, x + INSPECT_BUTTON_W + 1, y + INSPECT_BUTTON_H + 1, COLOR_BORDER);
        graphics.fill(x, y, x + INSPECT_BUTTON_W, y + INSPECT_BUTTON_H, hovered ? COLOR_BUTTON_HOVER : COLOR_BUTTON);
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.win_beings.spirit_teller.inspect"),
                x + INSPECT_BUTTON_W / 2, y + (INSPECT_BUTTON_H - 8) / 2, COLOR_TEXT);
    }

    private void renderHints(GuiGraphics graphics, int ox, int oy, SpiritTellerState state) {
        int x = ox + RIGHT_X;
        int y = oy + RIGHT_Y;
        graphics.drawString(this.font, Component.translatable("screen.win_beings.spirit_teller.hint.header"),
                x, y, COLOR_TEXT, false);
        y += 16;

        boolean anyHint = false;
        if (state.showIntelligenceHint()) {
            y = drawHintLines(graphics, x, y, INTELLIGENCE_HINT_KEYS);
            anyHint = true;
        }
        if (state.canCultivate()) {
            y = drawHintLines(graphics, x, y, CULTIVATION_HINT_KEYS);
            anyHint = true;
        } else if (state.mortalHuman()) {
            y = drawHintLines(graphics, x, y, MORTAL_CULTIVATION_HINT_KEYS);
            anyHint = true;
        }
        if (!anyHint) {
            graphics.drawString(this.font, Component.translatable("screen.win_beings.spirit_teller.hint.none"),
                    x, y, COLOR_TEXT_MUTED, false);
        }
    }

    private int drawHintLines(GuiGraphics graphics, int x, int y, String[] keys) {
        for (String key : keys) {
            graphics.drawString(this.font, Component.translatable(key), x, y, COLOR_TEXT, false);
            y += LINE_SPACING;
        }
        return y + 5;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int bx = inspectButtonX(panelX());
            int by = inspectButtonY(panelY());
            if (mouseX >= bx && mouseX < bx + INSPECT_BUTTON_W && mouseY >= by && mouseY < by + INSPECT_BUTTON_H) {
                this.minecraft.setScreen(new SpiritReviewScreen());
                return true;
            }
            if (mouseX >= this.abilityLineX && mouseX < this.abilityLineX + this.abilityLineW
                    && mouseY >= this.abilityLineY && mouseY < this.abilityLineY + this.abilityLineH) {
                openOwnAbilityBrowser();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void openOwnAbilityBrowser() {
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        java.util.List<SpiritAbility> owned = AbilityService.ownedAbilities(this.minecraft.player);
        this.minecraft.setScreen(new AbilityBrowseScreen(this, owned, new HashSet<>(owned), true));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
