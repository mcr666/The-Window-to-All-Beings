package winbeings.client.gui;

import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.WinBeings;
import winbeings.appearance.AppearanceData;
import winbeings.appearance.AppearancePart;
import winbeings.appearance.AppearanceService;
import winbeings.config.WBServerConfig;
import winbeings.network.SaveAppearancePayload;

/**
 * 调色与体型选择界面（参考 Dragon Survival 编辑器：模型预览 + 部位选择 + 调色滑条 + 体型档位）。
 */
public class AppearanceScreen extends Screen {
    private static final int PANEL_W = 420;
    private static final int PANEL_H = 236;
    private static final int PREVIEW_X = 12;
    private static final int PREVIEW_Y = 26;
    private static final int PREVIEW_W = 150;
    private static final int PREVIEW_H = 112;
    private static final int SIZE_LABEL_X = 12;
    private static final int SIZE_LABEL_Y = 146;
    private static final int SIZE_BTN_Y = 158;
    private static final int SIZE_BTN_W = 48;
    private static final int SIZE_BTN_H = 18;
    private static final int SIZE_BTN_GAP = 3;
    private static final int PARTS_X = 170;
    private static final int PARTS_Y = 42;
    private static final int PART_W = 112;
    private static final int PART_H = 20;
    private static final int PART_GAP = 4;
    private static final int PICKER_TITLE_X = 290;
    private static final int SECTION_TITLE_Y = 28;
    private static final int SLIDER_X = 294;
    private static final int SLIDER_W = 108;
    private static final int SLIDER_H = 14;
    private static final int[] SLIDER_Y = {56, 88, 120};
    private static final int SWATCH_Y = 148;
    private static final int RGB_X = 294;
    private static final int RGB_Y = 171;
    private static final int RGB_W = 62;
    private static final int RGB_H = 16;
    private static final int RANDOM_X = 14;
    private static final int RANDOM_Y = 202;
    private static final int RANDOM_W = 20;
    private static final int RANDOM_H = 20;
    private static final int RESET_ALL_X = 38;
    private static final int RESET_ALL_Y = 200;
    private static final int RESET_ALL_W = 24;
    private static final int RESET_ALL_H = 24;
    private static final int PART_SWATCH_SIZE = 12;
    private static final int SWATCH_SIZE = 18;
    private static final int CONFIRM_W = 80;
    private static final int CONFIRM_H = 20;
    private static final int BOTTOM_BUTTON_Y = 204;
    private static final int PANEL_TEXTURE_W = 480;
    private static final int PANEL_TEXTURE_H = 640;
    private static final ResourceLocation PANEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/panel.png");
    private static final ResourceLocation RANDOM_ICON =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/random_main.png");
    private static final ResourceLocation RANDOM_ICON_HOVER =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/random_hover.png");
    private static final ResourceLocation RESET_ALL_ICON =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/color_reset_main.png");
    private static final ResourceLocation RESET_ALL_ICON_HOVER =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/color_reset_hover.png");

    private static final int COLOR_BORDER_SOFT = 0xFFB89B5E;
    private static final int COLOR_ROW = 0xFFE6D3A8;
    private static final int COLOR_ROW_HOVER = 0xFFEAD8AE;
    private static final int COLOR_ROW_SELECTED = 0xFFE0C78F;
    private static final int COLOR_PREVIEW_BG = 0xFFE6D3A8;
    private static final int COLOR_SWATCH_BORDER = 0xFF6B4E1E;
    private static final int COLOR_SLIDER_BORDER = 0xFF6B4E1E;
    private static final int COLOR_TEXT = 0xFF5C3A1E;
    private static final int COLOR_BUTTON = 0xFFD9BE84;
    private static final int COLOR_BUTTON_HOVER = 0xFFE7CE97;
    private static final int COLOR_BUTTON_BORDER = 0xFF6B4E1E;

    private static final String PREFIX = "screen.win_beings.appearance.";

    private AppearanceData draft = AppearanceData.DEFAULT;
    private AppearanceData original = AppearanceData.DEFAULT;
    private boolean confirmed;
    private AppearancePart selectedPart = AppearancePart.PRIMARY;
    private float hue;
    private float saturation;
    private float brightness;
    private int selectedSlider = -1;
    private boolean loaded;
    private EditBox rgbBox;
    private boolean syncingBox;
    private final boolean consumeRainbowFlower;

    public AppearanceScreen() {
        this(false);
    }

    public AppearanceScreen(boolean consumeRainbowFlower) {
        super(Component.translatable(PREFIX + "title"));
        this.consumeRainbowFlower = consumeRainbowFlower;
    }

    @Override
    protected void init() {
        super.init();
        if (!this.loaded) {
            Player player = this.minecraft == null ? null : this.minecraft.player;
            if (player != null) {
                this.draft = AppearanceService.getAppearance(player);
            }
            if (!WBServerConfig.allowBodySizeAdjustment()) {
                this.draft = this.draft.withSize(AppearanceData.SIZE_NORMAL);
            }
            this.original = this.draft;
            loadHsb();
            this.loaded = true;
        }
        this.rgbBox = new EditBox(this.font, panelX() + RGB_X + 3, panelY() + RGB_Y + 4,
                RGB_W - 6, RGB_H - 8, Component.translatable(PREFIX + "rgb_hint"));
        this.rgbBox.setMaxLength(7);
        this.rgbBox.setBordered(false);
        this.rgbBox.setTextColor(COLOR_TEXT);
        this.rgbBox.setValue(formatHex(this.draft.color(this.selectedPart)));
        this.rgbBox.setResponder(this::onRgbChanged);
        this.addRenderableWidget(this.rgbBox);
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return (this.height - PANEL_H) / 2;
    }

    private void loadHsb() {
        int rgb = this.draft.color(this.selectedPart);
        float[] hsb = Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
        this.hue = hsb[0];
        this.saturation = hsb[1];
        this.brightness = hsb[2];
    }

    private void applyHsb() {
        int rgb = Color.HSBtoRGB(this.hue, this.saturation, this.brightness) & 0xFFFFFF;
        this.draft = this.draft.withColor(this.selectedPart, rgb);
        updateBoxFromDraft();
    }

    private static String formatHex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    private static Integer parseRgb(String text) {
        if (text == null) {
            return null;
        }
        String hex = text.startsWith("#") ? text.substring(1) : text;
        if (hex.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void updateBoxFromDraft() {
        if (this.rgbBox == null) {
            return;
        }
        this.syncingBox = true;
        this.rgbBox.setValue(formatHex(this.draft.color(this.selectedPart)));
        this.syncingBox = false;
    }

    private void onRgbChanged(String text) {
        if (this.syncingBox) {
            return;
        }
        Integer rgb = parseRgb(text);
        if (rgb != null) {
            this.draft = this.draft.withColor(this.selectedPart, rgb);
            loadHsb();
        }
    }

    private void resetAllColors() {
        AppearanceData data = this.draft;
        for (AppearancePart part : AppearancePart.values()) {
            data = data.withColor(part, AppearanceData.DEFAULT.color(part));
        }
        this.draft = data;
        loadHsb();
        updateBoxFromDraft();
    }

    private void randomizeColor() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        AppearanceData data = this.draft;
        for (AppearancePart part : AppearancePart.values()) {
            float h = random.nextFloat();
            float s = 0.35F + random.nextFloat() * 0.60F;
            float b = 0.50F + random.nextFloat() * 0.50F;
            data = data.withColor(part, Color.HSBtoRGB(h, s, b) & 0xFFFFFF);
        }
        this.draft = data;
        loadHsb();
        updateBoxFromDraft();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        // 本地预览：把草稿写入客户端外观缓存，让预览模型实时显示当前选色
        Player localPlayer = this.minecraft == null ? null : this.minecraft.player;
        if (localPlayer != null) {
            AppearanceService.rememberClientAppearance(localPlayer.getId(), this.draft);
        }
        int ox = panelX();
        int oy = panelY();

        drawPanel(graphics, ox, oy);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, oy + 8, COLOR_TEXT);

        renderPreview(graphics, ox, oy, mouseX, mouseY);
        renderSizeButtons(graphics, ox, oy, mouseX, mouseY);
        renderPartList(graphics, ox, oy, mouseX, mouseY);
        renderColorPicker(graphics, ox, oy, mouseX, mouseY);
        renderCornerIconButtons(graphics, ox, oy, mouseX, mouseY);
        renderBottomButtons(graphics, ox, oy, mouseX, mouseY);
        if (this.rgbBox != null) {
            this.rgbBox.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private void drawPanel(GuiGraphics graphics, int ox, int oy) {
        graphics.blit(PANEL_TEXTURE, ox, oy, PANEL_W, PANEL_H,
                0.0F, 0.0F, PANEL_TEXTURE_W, PANEL_TEXTURE_H, PANEL_TEXTURE_W, PANEL_TEXTURE_H);
    }

    private void renderPreview(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        int x0 = ox + PREVIEW_X;
        int y0 = oy + PREVIEW_Y;
        int x1 = x0 + PREVIEW_W;
        int y1 = y0 + PREVIEW_H;
        graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, COLOR_BORDER_SOFT);
        graphics.fill(x0, y0, x1, y1, COLOR_PREVIEW_BG);
        Player player = this.minecraft == null ? null : this.minecraft.player;
        if (player != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,
                    x0 + 4, y0 + 4, x1 - 4, y1 - 4, 40, 0, mouseX, mouseY, player);
        }
    }

    private void renderSizeButtons(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        if (!WBServerConfig.allowBodySizeAdjustment()) {
            return;
        }
        int labelX = ox + SIZE_LABEL_X;
        int labelY = oy + SIZE_LABEL_Y;
        graphics.drawString(this.font, Component.translatable(PREFIX + "size"), labelX, labelY, COLOR_TEXT, false);
        String[] keys = {PREFIX + "size.small", PREFIX + "size.normal", PREFIX + "size.large"};
        for (int i = 0; i < 3; i++) {
            int x = ox + SIZE_LABEL_X + i * (SIZE_BTN_W + SIZE_BTN_GAP);
            int y = oy + SIZE_BTN_Y;
            boolean hovered = isInside(mouseX, mouseY, x, y, SIZE_BTN_W, SIZE_BTN_H);
            drawButton(graphics, x, y, SIZE_BTN_W, SIZE_BTN_H,
                    Component.translatable(keys[i]), hovered, this.draft.size() == i);
        }
    }

    private void renderPartList(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        graphics.drawString(this.font, Component.translatable(PREFIX + "colors"),
                ox + PARTS_X, oy + SECTION_TITLE_Y, COLOR_TEXT, false);
        AppearancePart[] parts = AppearancePart.values();
        for (int i = 0; i < parts.length; i++) {
            AppearancePart part = parts[i];
            int x = ox + PARTS_X;
            int y = oy + PARTS_Y + i * (PART_H + PART_GAP);
            boolean selected = part == this.selectedPart;
            boolean hovered = isInside(mouseX, mouseY, x, y, PART_W, PART_H);
            int background = selected ? COLOR_ROW_SELECTED : (hovered ? COLOR_ROW_HOVER : COLOR_ROW);
            graphics.fill(x, y, x + PART_W, y + PART_H, background);
            drawOutline(graphics, x, y, PART_W, PART_H, selected ? COLOR_BUTTON_BORDER : COLOR_BORDER_SOFT);
            graphics.drawString(this.font, Component.translatable(part.nameKey()),
                    x + 6, y + (PART_H - 8) / 2, COLOR_TEXT, false);
            int swatchX = x + PART_W - PART_SWATCH_SIZE - 5;
            int swatchY = y + (PART_H - PART_SWATCH_SIZE) / 2;
            graphics.fill(swatchX - 1, swatchY - 1, swatchX + PART_SWATCH_SIZE + 1, swatchY + PART_SWATCH_SIZE + 1, COLOR_SWATCH_BORDER);
            graphics.fill(swatchX, swatchY, swatchX + PART_SWATCH_SIZE, swatchY + PART_SWATCH_SIZE,
                    0xFF000000 | this.draft.color(part));
        }
    }

    private void renderColorPicker(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        graphics.drawString(this.font, Component.translatable(PREFIX + "picker"),
                ox + PICKER_TITLE_X, oy + SECTION_TITLE_Y, COLOR_TEXT, false);

        int x = ox + SLIDER_X;
        String[] labels = {PREFIX + "slider.hue", PREFIX + "slider.saturation", PREFIX + "slider.brightness"};
        float[] values = {this.hue, this.saturation, this.brightness};
        for (int i = 0; i < 3; i++) {
            int barY = oy + SLIDER_Y[i];
            graphics.drawString(this.font, Component.translatable(labels[i]),
                    x, barY - 10, COLOR_TEXT, false);
            drawSliderBar(graphics, x, barY, SLIDER_W, SLIDER_H, values[i], i);
        }

        int swatchX = ox + SLIDER_X + SLIDER_W - SWATCH_SIZE;
        int swatchY = oy + SWATCH_Y;
        graphics.fill(swatchX - 1, swatchY - 1, swatchX + SWATCH_SIZE + 1, swatchY + SWATCH_SIZE + 1, COLOR_SWATCH_BORDER);
        graphics.fill(swatchX, swatchY, swatchX + SWATCH_SIZE, swatchY + SWATCH_SIZE,
                0xFF000000 | this.draft.color(this.selectedPart));

        int rgbBoxX = ox + RGB_X;
        int rgbBoxY = oy + RGB_Y;
        graphics.fill(rgbBoxX, rgbBoxY, rgbBoxX + RGB_W, rgbBoxY + RGB_H, COLOR_ROW);
        drawOutline(graphics, rgbBoxX, rgbBoxY, RGB_W, RGB_H, COLOR_SWATCH_BORDER);
    }

    private void renderCornerIconButtons(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        boolean randomHovered = isInside(mouseX, mouseY, ox + RANDOM_X, oy + RANDOM_Y, RANDOM_W, RANDOM_H);
        renderIcon(graphics, randomHovered ? RANDOM_ICON_HOVER : RANDOM_ICON,
                ox + RANDOM_X, oy + RANDOM_Y, RANDOM_W, RANDOM_H);
        boolean resetAllHovered = isInside(mouseX, mouseY, ox + RESET_ALL_X, oy + RESET_ALL_Y, RESET_ALL_W, RESET_ALL_H);
        renderIcon(graphics, resetAllHovered ? RESET_ALL_ICON_HOVER : RESET_ALL_ICON,
                ox + RESET_ALL_X, oy + RESET_ALL_Y, RESET_ALL_W, RESET_ALL_H);
        if (randomHovered) {
            graphics.renderTooltip(this.font, Component.translatable(PREFIX + "random"), mouseX, mouseY);
        } else if (resetAllHovered) {
            graphics.renderTooltip(this.font, Component.translatable(PREFIX + "reset_all"), mouseX, mouseY);
        }
    }

    private static void renderIcon(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height) {
        graphics.blit(texture, x, y, width, height, 0.0F, 0.0F, width, height, width, height);
    }

    private void drawSliderBar(GuiGraphics graphics, int x, int y, int width, int height, float value, int type) {
        for (int i = 0; i < width; i++) {
            float t = width <= 1 ? 0.0F : i / (float) (width - 1);
            int rgb;
            if (type == 0) {
                rgb = Color.HSBtoRGB(t, 1.0F, 1.0F) & 0xFFFFFF;
            } else if (type == 1) {
                rgb = Color.HSBtoRGB(this.hue, t, 1.0F) & 0xFFFFFF;
            } else {
                rgb = Color.HSBtoRGB(this.hue, 1.0F, t) & 0xFFFFFF;
            }
            graphics.fill(x + i, y, x + i + 1, y + height, 0xFF000000 | rgb);
        }
        drawOutline(graphics, x - 1, y - 1, width + 2, height + 2, COLOR_SLIDER_BORDER);
        float clamped = Math.max(0.0F, Math.min(1.0F, value));
        int markerX = x + Math.round(clamped * (width - 1));
        graphics.fill(markerX - 1, y - 2, markerX + 2, y + height + 2, 0xFF1A1208);
        graphics.fill(markerX, y - 1, markerX + 1, y + height + 1, 0xFFFFFFFF);
    }

    private void renderBottomButtons(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        int cancelX = ox + PANEL_W / 2 - 86;
        int confirmX = ox + PANEL_W / 2 + 6;
        int y = oy + BOTTOM_BUTTON_Y;
        boolean cancelHovered = isInside(mouseX, mouseY, cancelX, y, CONFIRM_W, CONFIRM_H);
        boolean confirmHovered = isInside(mouseX, mouseY, confirmX, y, CONFIRM_W, CONFIRM_H);
        drawButton(graphics, cancelX, y, CONFIRM_W, CONFIRM_H,
                Component.translatable(PREFIX + "cancel"), cancelHovered, false);
        drawButton(graphics, confirmX, y, CONFIRM_W, CONFIRM_H,
                Component.translatable(PREFIX + "confirm"), confirmHovered, true);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int width, int height,
                            Component label, boolean hovered, boolean selected) {
        int background = selected ? COLOR_ROW_SELECTED : (hovered ? COLOR_BUTTON_HOVER : COLOR_BUTTON);
        graphics.fill(x, y, x + width, y + height, background);
        drawOutline(graphics, x, y, width, height, selected ? COLOR_BUTTON_BORDER : COLOR_BORDER_SOFT);
        graphics.drawCenteredString(this.font, label, x + width / 2, y + (height - 8) / 2, COLOR_TEXT);
    }

    private static void drawOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void updateSlider(double mouseX) {
        if (this.selectedSlider < 0) {
            return;
        }
        int ox = panelX();
        float value = (float) ((mouseX - (ox + SLIDER_X)) / (double) Math.max(1, SLIDER_W - 1));
        value = Math.max(0.0F, Math.min(1.0F, value));
        if (this.selectedSlider == 0) {
            this.hue = value;
        } else if (this.selectedSlider == 1) {
            this.saturation = value;
        } else {
            this.brightness = value;
        }
        applyHsb();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int ox = panelX();
        int oy = panelY();

        AppearancePart[] parts = AppearancePart.values();
        for (int i = 0; i < parts.length; i++) {
            int x = ox + PARTS_X;
            int y = oy + PARTS_Y + i * (PART_H + PART_GAP);
            if (isInside(mouseX, mouseY, x, y, PART_W, PART_H)) {
                this.selectedPart = parts[i];
                loadHsb();
                updateBoxFromDraft();
                return true;
            }
        }

        for (int i = 0; i < 3; i++) {
            int x = ox + SLIDER_X - 2;
            int y = oy + SLIDER_Y[i] - 3;
            if (isInside(mouseX, mouseY, x, y, SLIDER_W + 4, SLIDER_H + 6)) {
                this.selectedSlider = i;
                updateSlider(mouseX);
                return true;
            }
        }

        if (isInside(mouseX, mouseY, ox + RANDOM_X, oy + RANDOM_Y, RANDOM_W, RANDOM_H)) {
            randomizeColor();
            return true;
        }

        if (isInside(mouseX, mouseY, ox + RESET_ALL_X, oy + RESET_ALL_Y, RESET_ALL_W, RESET_ALL_H)) {
            resetAllColors();
            return true;
        }

        if (WBServerConfig.allowBodySizeAdjustment()) {
            for (int i = 0; i < 3; i++) {
                int x = ox + SIZE_LABEL_X + i * (SIZE_BTN_W + SIZE_BTN_GAP);
                int y = oy + SIZE_BTN_Y;
                if (isInside(mouseX, mouseY, x, y, SIZE_BTN_W, SIZE_BTN_H)) {
                    this.draft = this.draft.withSize(i);
                    return true;
                }
            }
        }

        int cancelX = ox + PANEL_W / 2 - 86;
        int confirmX = ox + PANEL_W / 2 + 6;
        int buttonY = oy + BOTTOM_BUTTON_Y;
        if (isInside(mouseX, mouseY, cancelX, buttonY, CONFIRM_W, CONFIRM_H)) {
            this.onClose();
            return true;
        }
        if (isInside(mouseX, mouseY, confirmX, buttonY, CONFIRM_W, CONFIRM_H)) {
            this.confirmed = true;
            PacketDistributor.sendToServer(new SaveAppearancePayload(
                    this.draft.primary(), this.draft.secondary(), this.draft.third(), this.draft.iris(),
                    this.draft.pupil(), this.draft.pawPads(), this.draft.size(), this.consumeRainbowFlower));
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.rgbBox != null && this.rgbBox.isFocused()) {
            if (keyCode == 256 || keyCode == 257 || keyCode == 335) {
                this.rgbBox.setFocused(false);
                return true;
            }
            return this.rgbBox.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.rgbBox != null && this.rgbBox.isFocused()) {
            return this.rgbBox.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.selectedSlider >= 0) {
            updateSlider(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.selectedSlider >= 0) {
            this.selectedSlider = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        Player player = this.minecraft == null ? null : this.minecraft.player;
        if (player != null) {
            AppearanceService.rememberClientAppearance(player.getId(), this.confirmed ? this.draft : this.original);
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
