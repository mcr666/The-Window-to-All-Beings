package winbeings.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import org.lwjgl.glfw.GLFW;

import winbeings.WinBeings;
import winbeings.ability.SpiritAbility;
import winbeings.registry.WBItems;

/**
 * 能力图鉴界面：左侧可搜索的能力列表，右侧展示选中能力的类型、状态、消耗与描述。
 * 从岁月史书打开时展示全部能力；从述灵界面打开时仅展示自己已拥有的能力。
 */
public class AbilityBrowseScreen extends Screen {
    private static final String PREFIX = "screen.win_beings.ability_browser.";
    private static final int PANEL_W = 420;
    private static final int PANEL_H = 236;
    private static final int SEARCH_X = 14;
    private static final int SEARCH_Y = 30;
    private static final int SEARCH_W = 182;
    private static final int SEARCH_H = 16;
    private static final int LIST_X = 14;
    private static final int LIST_Y = 52;
    private static final int LIST_W = 182;
    private static final int LIST_H = 156;
    private static final int ROW_H = 12;
    private static final int DETAIL_X = 206;
    private static final int DETAIL_Y = 30;
    private static final int DETAIL_W = 200;
    private static final int DETAIL_TOP = 44;
    private static final int DETAIL_LINE = 11;
    private static final int BACK_W = 64;
    private static final int SELECT_W = 64;
    private static final int BACK_H = 18;
    private static final int BACK_MARGIN_RIGHT = 10;
    private static final int BACK_MARGIN_BOTTOM = 8;
    private static final int BUTTON_GAP = 6;
    private static final int PANEL_TEXTURE_W = 480;
    private static final int PANEL_TEXTURE_H = 640;
    private static final ResourceLocation PANEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/gui/panel.png");

    private static final int COLOR_BORDER = 0xFF8B6914;
    private static final int COLOR_BORDER_SOFT = 0xFFB89B5E;
    private static final int COLOR_LIST_BG = 0xFFE6D3A8;
    private static final int COLOR_ROW_HOVER = 0xFFEAD8AE;
    private static final int COLOR_ROW_SELECTED = 0xFFDCC086;
    private static final int COLOR_TEXT = 0xFF5C3A1E;
    private static final int COLOR_TEXT_MUTED = 0xFF998866;
    private static final int COLOR_OWNED = 0xFF2F6B2F;
    private static final int COLOR_IMPLEMENTED = 0xFF2F6B2F;
    private static final int COLOR_UNIMPLEMENTED = 0xFFA05A2C;
    private static final int COLOR_BUTTON = 0xFFE3CC9B;
    private static final int COLOR_BUTTON_HOVER = 0xFFEDD9B0;
    private static final int COLOR_BUTTON_DISABLED = 0xFFD8C7A4;
    private static final int COLOR_SCROLL_TRACK = 0xFFD2BD95;
    private static final int COLOR_SCROLL_THUMB = 0xFF8B6914;

    private final Screen parent;
    private final List<SpiritAbility> allAbilities;
    private final Set<SpiritAbility> owned;
    private final boolean ownedOnly;
    private final Consumer<SpiritAbility> onSelect;
    private final List<SpiritAbility> filtered = new ArrayList<>();

    private EditBox searchBox;
    private String query = "";
    private int scrollOffset;
    private SpiritAbility selected;

    public AbilityBrowseScreen(Screen parent, List<SpiritAbility> abilities, Set<SpiritAbility> owned, boolean ownedOnly) {
        this(parent, abilities, owned, ownedOnly, null, null);
    }

    public AbilityBrowseScreen(Screen parent, List<SpiritAbility> abilities, Set<SpiritAbility> owned, boolean ownedOnly,
                               SpiritAbility initialSelected, Consumer<SpiritAbility> onSelect) {
        super(Component.translatable(PREFIX + "title"));
        this.parent = parent;
        this.allAbilities = List.copyOf(abilities);
        this.owned = Set.copyOf(owned);
        this.ownedOnly = ownedOnly;
        this.onSelect = onSelect;
        this.selected = initialSelected != null && this.allAbilities.contains(initialSelected)
                ? initialSelected
                : (this.allAbilities.isEmpty() ? null : this.allAbilities.get(0));
        applyFilter();
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return (this.height - PANEL_H) / 2;
    }

    private int backButtonX(int ox) {
        return ox + PANEL_W - BACK_W - BACK_MARGIN_RIGHT;
    }

    private int backButtonY(int oy) {
        return oy + PANEL_H - BACK_H - BACK_MARGIN_BOTTOM;
    }

    private int selectButtonX(int ox) {
        return backButtonX(ox) - SELECT_W - BUTTON_GAP;
    }

    private int maxScroll() {
        int visibleRows = LIST_H / ROW_H;
        return Math.max(0, this.filtered.size() - visibleRows);
    }

    @Override
    protected void init() {
        super.init();
        int ox = panelX();
        int oy = panelY();
        this.searchBox = new EditBox(this.font, ox + SEARCH_X, oy + SEARCH_Y, SEARCH_W, SEARCH_H,
                Component.translatable(PREFIX + "search"));
        this.searchBox.setHint(Component.translatable(PREFIX + "search"));
        this.searchBox.setMaxLength(64);
        this.searchBox.setResponder(value -> {
            String next = value == null ? "" : value;
            if (!this.query.equals(next)) {
                this.query = next;
                applyFilter();
            }
        });
        if (!this.query.isEmpty()) {
            this.searchBox.setValue(this.query);
        }
        this.addRenderableWidget(this.searchBox);
        this.setInitialFocus(this.searchBox);
    }

    private void applyFilter() {
        String keyword = this.query.trim().toLowerCase(Locale.ROOT);
        this.filtered.clear();
        for (SpiritAbility ability : this.allAbilities) {
            if (keyword.isEmpty() || matches(ability, keyword)) {
                this.filtered.add(ability);
            }
        }
        if (this.selected == null || !this.filtered.contains(this.selected)) {
            this.selected = this.filtered.isEmpty() ? null : this.filtered.get(0);
        }
        this.scrollOffset = Math.max(0, Math.min(this.scrollOffset, maxScroll()));
    }

    private static boolean matches(SpiritAbility ability, String keyword) {
        if (ability.id().toLowerCase(Locale.ROOT).contains(keyword)) {
            return true;
        }
        String name = Component.translatable(ability.nameKey()).getString().toLowerCase(Locale.ROOT);
        String desc = Component.translatable(ability.descKey()).getString().toLowerCase(Locale.ROOT);
        String category = Component.translatable(ability.category().displayKey()).getString().toLowerCase(Locale.ROOT);
        String element = ability.element() == null ? ""
                : Component.translatable(ability.element().displayKey()).getString().toLowerCase(Locale.ROOT);
        return name.contains(keyword) || desc.contains(keyword) || category.contains(keyword)
                || (!element.isEmpty() && element.contains(keyword));
    }

    // ==================== 渲染 ====================

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int ox = panelX();
        int oy = panelY();

        drawPanel(graphics, ox, oy);
        graphics.renderItem(new ItemStack(WBItems.SPIRIT_TELLER.get()), ox + 8, oy + 4);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, oy + 8, COLOR_TEXT);

        if (this.searchBox != null) {
            this.searchBox.render(graphics, mouseX, mouseY, partialTick);
        }

        renderList(graphics, ox, oy, mouseX, mouseY);
        renderDetail(graphics, ox, oy);
        renderBackButton(graphics, ox, oy, mouseX, mouseY);
        if (this.onSelect != null) {
            renderSelectButton(graphics, ox, oy, mouseX, mouseY);
        }

        Component count = Component.translatable(PREFIX + "count", this.filtered.size(), this.allAbilities.size());
        graphics.drawString(this.font, count, ox + LIST_X, oy + PANEL_H - 13, COLOR_TEXT_MUTED, false);
    }

    private void drawPanel(GuiGraphics graphics, int ox, int oy) {
        graphics.blit(PANEL_TEXTURE, ox, oy, PANEL_W, PANEL_H,
                0.0F, 0.0F, PANEL_TEXTURE_W, PANEL_TEXTURE_H, PANEL_TEXTURE_W, PANEL_TEXTURE_H);
    }

    private void renderList(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        int listX = ox + LIST_X;
        int listY = oy + LIST_Y;
        int listBottom = listY + LIST_H;
        graphics.fill(listX - 1, listY - 1, listX + LIST_W + 1, listBottom + 1, COLOR_BORDER_SOFT);
        graphics.fill(listX, listY, listX + LIST_W, listBottom, COLOR_LIST_BG);

        if (this.filtered.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable(PREFIX + "empty"),
                    listX + LIST_W / 2, listY + LIST_H / 2 - 4, COLOR_TEXT_MUTED);
        } else {
            graphics.enableScissor(listX, listY, listX + LIST_W, listBottom);
            int visibleRows = LIST_H / ROW_H;
            int end = Math.min(this.filtered.size(), this.scrollOffset + visibleRows);
            for (int i = this.scrollOffset; i < end; i++) {
                SpiritAbility ability = this.filtered.get(i);
                int rowY = listY + (i - this.scrollOffset) * ROW_H;
                boolean hovered = mouseX >= listX && mouseX < listX + LIST_W
                        && mouseY >= rowY && mouseY < rowY + ROW_H;
                int background = ability == this.selected ? COLOR_ROW_SELECTED
                        : (hovered ? COLOR_ROW_HOVER : COLOR_LIST_BG);
                graphics.fill(listX, rowY, listX + LIST_W, rowY + ROW_H, background);
                String name = this.font.plainSubstrByWidth(
                        Component.translatable(ability.nameKey()).getString(), LIST_W - 16);
                graphics.drawString(this.font, name, listX + 4, rowY + 2,
                        this.owned.contains(ability) ? COLOR_OWNED : COLOR_TEXT, false);
                if (this.owned.contains(ability)) {
                    graphics.fill(listX + LIST_W - 9, rowY + 4, listX + LIST_W - 5, rowY + 8, COLOR_OWNED);
                }
            }
            graphics.disableScissor();

            int maxScroll = maxScroll();
            if (maxScroll > 0) {
                int trackX = listX + LIST_W - 3;
                int trackH = LIST_H - 2;
                graphics.fill(trackX, listY + 1, trackX + 2, listY + 1 + trackH, COLOR_SCROLL_TRACK);
                int thumbH = Math.max(12, trackH * visibleRows / this.filtered.size());
                int thumbY = listY + 1 + (trackH - thumbH) * this.scrollOffset / maxScroll;
                graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, COLOR_SCROLL_THUMB);
            }
        }
    }

    private void renderDetail(GuiGraphics graphics, int ox, int oy) {
        int x = ox + DETAIL_X;
        String scopeKey = this.ownedOnly ? "scope.owned" : (this.onSelect != null ? "scope.select" : "scope.all");
        graphics.drawString(this.font, Component.translatable(PREFIX + scopeKey),
                x, oy + DETAIL_Y, COLOR_TEXT_MUTED, false);
        int y = oy + DETAIL_TOP;
        if (this.selected == null) {
            graphics.drawString(this.font, Component.translatable(PREFIX + "select"), x, y, COLOR_TEXT_MUTED, false);
            return;
        }
        SpiritAbility ability = this.selected;
        graphics.drawString(this.font, Component.translatable(ability.nameKey()), x, y, COLOR_TEXT, false);
        y += DETAIL_LINE + 3;

        Component category = Component.translatable(ability.category().displayKey());
        if (ability.element() != null) {
            category = category.copy().append(" · ")
                    .append(Component.translatable(ability.element().displayKey()));
        }
        graphics.drawString(this.font, category, x, y, COLOR_TEXT, false);
        y += DETAIL_LINE;

        Component implemented = Component.translatable(PREFIX + (ability.implemented() ? "implemented" : "unimplemented"));
        Component active = Component.translatable(PREFIX + (ability.active() ? "active" : "passive"));
        graphics.drawString(this.font, implemented, x, y, ability.implemented() ? COLOR_IMPLEMENTED : COLOR_UNIMPLEMENTED, false);
        int activeX = x + this.font.width(implemented) + 8;
        graphics.drawString(this.font, active, activeX, y, COLOR_TEXT, false);
        if (ability.exclusive()) {
            int exclusiveX = activeX + this.font.width(active) + 8;
            graphics.drawString(this.font, Component.translatable(PREFIX + "exclusive"),
                    exclusiveX, y, COLOR_UNIMPLEMENTED, false);
        }
        y += DETAIL_LINE;

        boolean isOwned = this.owned.contains(ability);
        graphics.drawString(this.font, Component.translatable(PREFIX + (isOwned ? "owned" : "not_owned")),
                x, y, isOwned ? COLOR_OWNED : COLOR_TEXT_MUTED, false);
        y += DETAIL_LINE + 3;

        graphics.drawString(this.font, Component.translatable(PREFIX + "cost", formatAmount(ability.manaCost())),
                x, y, COLOR_TEXT, false);
        y += DETAIL_LINE;
        Component cooldown = ability.cooldownTicks() <= 0
                ? Component.translatable(PREFIX + "cooldown_none")
                : Component.translatable(PREFIX + "cooldown", formatTicks(ability.cooldownTicks()));
        graphics.drawString(this.font, cooldown, x, y, COLOR_TEXT, false);
        y += DETAIL_LINE + 4;

        List<FormattedCharSequence> lines = this.font.split(Component.translatable(ability.descKey()), DETAIL_W);
        for (FormattedCharSequence line : lines) {
            if (y > oy + PANEL_H - 16) {
                break;
            }
            graphics.drawString(this.font, line, x, y, COLOR_TEXT, false);
            y += DETAIL_LINE;
        }
    }

    private static String formatAmount(float value) {
        if (value <= 0.0F) {
            return "0";
        }
        if (value == (int) value) {
            return String.valueOf((int) value);
        }
        return String.valueOf(value);
    }

    private static String formatTicks(int ticks) {
        if (ticks % 20 == 0) {
            return String.valueOf(ticks / 20);
        }
        return String.valueOf(Math.round(ticks / 2.0F) / 10.0F);
    }

    private void renderBackButton(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        drawSmallButton(graphics, backButtonX(ox), backButtonY(oy), BACK_W, BACK_H,
                Component.translatable(PREFIX + "back"), mouseX, mouseY, true);
    }

    private void renderSelectButton(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        drawSmallButton(graphics, selectButtonX(ox), backButtonY(oy), SELECT_W, BACK_H,
                Component.translatable(PREFIX + "confirm"), mouseX, mouseY, this.selected != null);
    }

    private void drawSmallButton(GuiGraphics graphics, int x, int y, int w, int h, Component label,
                                 int mouseX, int mouseY, boolean enabled) {
        boolean hovered = enabled && isInside(mouseX, mouseY, x, y, w, h);
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, COLOR_BORDER);
        int fill = !enabled ? COLOR_BUTTON_DISABLED : (hovered ? COLOR_BUTTON_HOVER : COLOR_BUTTON);
        graphics.fill(x, y, x + w, y + h, fill);
        graphics.drawCenteredString(this.font, label, x + w / 2, y + (h - 8) / 2,
                enabled ? COLOR_TEXT : COLOR_TEXT_MUTED);
    }

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    // ==================== 交互 ====================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int ox = panelX();
            int oy = panelY();
            if (this.onSelect != null && this.selected != null
                    && isInside(mouseX, mouseY, selectButtonX(ox), backButtonY(oy), SELECT_W, BACK_H)) {
                this.onSelect.accept(this.selected);
                returnToParent();
                return true;
            }
            if (isInside(mouseX, mouseY, backButtonX(ox), backButtonY(oy), BACK_W, BACK_H)) {
                returnToParent();
                return true;
            }
            int listX = ox + LIST_X;
            int listY = oy + LIST_Y;
            if (isInside(mouseX, mouseY, listX, listY, LIST_W, LIST_H)) {
                int row = (int) ((mouseY - listY) / ROW_H) + this.scrollOffset;
                if (row >= 0 && row < this.filtered.size()) {
                    this.selected = this.filtered.get(row);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int ox = panelX();
        int oy = panelY();
        if (isInside(mouseX, mouseY, ox + LIST_X, oy + LIST_Y, LIST_W, LIST_H)) {
            int delta = (int) Math.signum(scrollY);
            if (delta != 0) {
                this.scrollOffset = Math.max(0, Math.min(maxScroll(), this.scrollOffset - delta));
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            returnToParent();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void returnToParent() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
