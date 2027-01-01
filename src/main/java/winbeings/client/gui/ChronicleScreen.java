package winbeings.client.gui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import winbeings.WinBeings;
import winbeings.ability.SpiritAbility;
import winbeings.chronicle.ChronicleService;
import winbeings.mind.MindData;
import winbeings.mind.MindLevel;
import winbeings.network.ChronicleEditPayload;
import winbeings.network.ChronicleStatePayload;
import winbeings.race.Race;
import winbeings.race.RaceRegistry;
import winbeings.registry.WBItems;
import winbeings.spirit.SpiritStage;

/**
 * 岁月史书设置界面：沿用述灵面板布局，右侧提示区替换为对目标玩家种族、智力、灵力、能力的设置选项，
 * 右下角“审视”按钮变为“确定”（关闭界面；修改均即时应用到服务端）。
 */
public class ChronicleScreen extends Screen {
    private static final String PREFIX = "screen.win_beings.chronicle.";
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
    private static final int SETTING_ROW_TOP = 18;
    private static final int ROW_HEIGHT = 14;
    private static final int LABEL_OFFSET = 42;
    private static final int ARROW_W = 11;
    private static final int ARROW_H = 11;
    private static final int VALUE_W = 62;
    private static final int ACTION_W = 34;
    private static final int BROWSE_W = 16;
    private static final int CONFIRM_W = 64;
    private static final int CONFIRM_H = 18;
    private static final int CONFIRM_MARGIN_RIGHT = 10;
    private static final int CONFIRM_MARGIN_BOTTOM = 8;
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
    private static final int COLOR_BUTTON_DISABLED = 0xFFD8C7A4;
    private static final int COLOR_BAR_BORDER = 0xFF2B1B0C;
    private static final int COLOR_BAR_BG = 0xFF4A3520;
    private static final int COLOR_BAR_FILL = 0xFF7FBF3F;

    private static final int ROW_RACE = 0;
    private static final int ROW_MIND = 1;
    private static final int ROW_SPIRIT_STAGE = 2;
    private static final int ROW_SPIRIT_LEVEL = 3;
    private static final int ROW_OWNED = 4;
    private static final int ROW_GRANT = 5;
    private static final int ROW_REVOKE = 6;
    private static final int ROW_SELECT = 7;
    private static final int ROW_RESET = 8;

    private ChronicleStatePayload state;
    private int grantIndex;
    private int revokeIndex;
    private int selectIndex;

    public ChronicleScreen(ChronicleStatePayload state) {
        super(Component.translatable(PREFIX + "title"));
        this.state = state;
        seedSelectIndex();
        clampIndices();
    }

    public String targetUuid() {
        return this.state.targetUuid();
    }

    public void updateState(ChronicleStatePayload newState) {
        this.state = newState;
        clampIndices();
    }

    // ==================== 数据解析 ====================

    private Race targetRace() {
        ResourceLocation id = ResourceLocation.tryParse(this.state.raceId());
        return id == null ? null : RaceRegistry.get(id);
    }

    private boolean nonHuman() {
        Race race = targetRace();
        return race != null && race.traits().nonHuman();
    }

    private MindLevel mindLevel() {
        return MindLevel.fromPoints(this.state.mindPoints());
    }

    private SpiritStage spiritStage() {
        SpiritStage stage = SpiritStage.byId(this.state.spiritStageId());
        return stage == null ? SpiritStage.MORTAL : stage;
    }

    private List<SpiritAbility> ownedAbilities() {
        List<SpiritAbility> result = new ArrayList<>();
        for (String id : this.state.ownedAbilities()) {
            SpiritAbility ability = SpiritAbility.byId(id);
            if (ability != null) {
                result.add(ability);
            }
        }
        return result;
    }

    private List<SpiritAbility> selectableAbilities() {
        List<SpiritAbility> result = new ArrayList<>();
        for (SpiritAbility ability : ownedAbilities()) {
            if (ability.active()) {
                result.add(ability);
            }
        }
        return result;
    }

    private List<SpiritAbility> grantableAbilities() {
        return List.of(SpiritAbility.values());
    }

    private List<SpiritStage> allowedStages() {
        List<SpiritStage> result = new ArrayList<>();
        boolean nonHuman = nonHuman();
        for (SpiritStage stage : SpiritStage.values()) {
            if (stage.allows(nonHuman)) {
                result.add(stage);
            }
        }
        return result;
    }

    private void seedSelectIndex() {
        List<SpiritAbility> selectable = selectableAbilities();
        this.selectIndex = 0;
        for (int i = 0; i < selectable.size(); i++) {
            if (selectable.get(i).id().equals(this.state.selectedAbility())) {
                this.selectIndex = i;
                break;
            }
        }
    }

    private void clampIndices() {
        this.grantIndex = clampIndex(this.grantIndex, grantableAbilities().size());
        this.revokeIndex = clampIndex(this.revokeIndex, ownedAbilities().size());
        this.selectIndex = clampIndex(this.selectIndex, selectableAbilities().size());
    }

    private static int clampIndex(int index, int size) {
        return size <= 0 ? 0 : Math.floorMod(index, size);
    }

    // ==================== 布局 ====================

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return (this.height - PANEL_H) / 2;
    }

    private int labelX(int ox) {
        return ox + RIGHT_X;
    }

    private int leftArrowX(int ox) {
        return labelX(ox) + LABEL_OFFSET;
    }

    private int valueX(int ox) {
        return leftArrowX(ox) + ARROW_W + 2;
    }

    private int rightArrowX(int ox) {
        return valueX(ox) + VALUE_W + 2;
    }

    private int actionX(int ox) {
        return rightArrowX(ox) + ARROW_W + 4;
    }

    private int browseX(int ox) {
        return actionX(ox) + ACTION_W + 2;
    }

    private int rowY(int oy, int row) {
        return oy + RIGHT_Y + SETTING_ROW_TOP + row * ROW_HEIGHT;
    }

    private int confirmButtonX(int ox) {
        return ox + PANEL_W - CONFIRM_W - CONFIRM_MARGIN_RIGHT;
    }

    private int confirmButtonY(int oy) {
        return oy + PANEL_H - CONFIRM_H - CONFIRM_MARGIN_BOTTOM;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    // ==================== 渲染 ====================

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        int ox = panelX();
        int oy = panelY();

        drawPanel(graphics, ox, oy);
        graphics.renderItem(new ItemStack(WBItems.CHRONICLE.get()), ox + 8, oy + 4);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, oy + 8, COLOR_TEXT);

        renderPreview(graphics, ox, oy, mouseX, mouseY);

        int dividerX = ox + DIVIDER_X;
        graphics.fill(dividerX, oy + 26, dividerX + 1, oy + PANEL_H - 12, 0x558B6914);

        renderAttributes(graphics, ox, oy);
        renderSettings(graphics, ox, oy, mouseX, mouseY);
        renderConfirmButton(graphics, ox, oy, mouseX, mouseY);

        graphics.drawCenteredString(this.font,
                Component.translatable(PREFIX + "footer"),
                this.width / 2, this.height - 13, COLOR_TEXT_MUTED);
    }

    private void drawPanel(GuiGraphics graphics, int ox, int oy) {
        graphics.blit(PANEL_TEXTURE, ox, oy, PANEL_W, PANEL_H,
                0.0F, 0.0F, PANEL_TEXTURE_W, PANEL_TEXTURE_H, PANEL_TEXTURE_W, PANEL_TEXTURE_H);
    }

    private Player resolveTargetEntity() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        Entity entity = this.minecraft.level.getEntity(this.state.targetEntityId());
        if (entity instanceof Player player) {
            return player;
        }
        if (this.minecraft.player != null && this.minecraft.player.getStringUUID().equals(this.state.targetUuid())) {
            return this.minecraft.player;
        }
        return null;
    }

    private void renderPreview(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        int x0 = ox + PREVIEW_X;
        int y0 = oy + PREVIEW_Y;
        int x1 = x0 + PREVIEW_W;
        int y1 = y0 + PREVIEW_H;
        graphics.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, COLOR_BORDER_SOFT);
        graphics.fill(x0, y0, x1, y1, COLOR_PREVIEW_BG);
        Player target = resolveTargetEntity();
        if (target != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(graphics,
                    x0 + 3, y0 + 3, x1 - 3, y1 - 3, 30, 0, mouseX, mouseY, target);
        }
    }

    private void renderAttributes(GuiGraphics graphics, int ox, int oy) {
        int x = ox + ATTR_X;
        int y = oy + ATTR_Y;
        graphics.drawString(this.font, this.state.targetName(), x, y, COLOR_TEXT, false);
        y += 14;

        Race race = targetRace();
        Component raceText = race == null
                ? Component.translatable("screen.win_beings.spirit_teller.unknown")
                : Component.translatable(race.nameKey());
        graphics.drawString(this.font, raceText, x, y, COLOR_TEXT, false);
        y += LINE_SPACING;

        Component diet = Component.translatable("meat".equals(this.state.dietTag())
                ? "race.win_beings.diet.meat"
                : "race.win_beings.diet.omnivore");
        graphics.drawString(this.font, diet, x, y, COLOR_TEXT, false);
        y += LINE_SPACING;

        Component intelligence = Component.translatable(mindLevel().displayKey(nonHuman()))
                .copy()
                .append(" ")
                .append(intelligenceProgress());
        graphics.drawString(this.font, intelligence, x, y, COLOR_TEXT, false);
        y += LINE_SPACING;

        Component spirit = Component.translatable("screen.win_beings.spirit_teller.spirit_value",
                Component.translatable(spiritStage().displayKey()), this.state.spiritLevel());
        graphics.drawString(this.font, spirit, x, y, COLOR_TEXT, false);

        float progress = new MindData(this.state.mindPoints(), Set.of()).progress();
        drawExperienceBar(graphics, x, y + LINE_SPACING + 2, ATTR_BAR_WIDTH, progress);
    }

    private Component intelligenceProgress() {
        MindLevel level = mindLevel();
        MindLevel next = level.next();
        if (next == null) {
            return Component.translatable("screen.win_beings.spirit_teller.intelligence.complete");
        }
        int current = Math.max(0, this.state.mindPoints() - level.minPoints());
        int required = Math.max(1, next.minPoints() - level.minPoints());
        return Component.literal((current / MindData.SCALE) + "/" + (required / MindData.SCALE));
    }

    private void drawExperienceBar(GuiGraphics graphics, int x, int y, int width, float progress) {
        float clampedProgress = Math.max(0.0F, Math.min(1.0F, progress));
        int filled = Math.round(width * clampedProgress);
        graphics.fill(x - 1, y - 1, x + width + 1, y + ATTR_BAR_HEIGHT + 1, COLOR_BAR_BORDER);
        graphics.fill(x, y, x + width, y + ATTR_BAR_HEIGHT, COLOR_BAR_BG);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + ATTR_BAR_HEIGHT, COLOR_BAR_FILL);
        }
    }

    private void renderSettings(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        int x = labelX(ox);
        graphics.drawString(this.font, Component.translatable(PREFIX + "settings"),
                x, oy + RIGHT_Y + 2, COLOR_TEXT, false);

        Race race = targetRace();
        Component raceValue = race == null
                ? Component.translatable(PREFIX + "none")
                : Component.translatable(race.nameKey());
        drawCycleRow(graphics, ox, oy, ROW_RACE, PREFIX + "race", raceValue,
                mouseX, mouseY, true);

        drawCycleRow(graphics, ox, oy, ROW_MIND, PREFIX + "mind",
                Component.translatable(mindLevel().displayKey(nonHuman())),
                mouseX, mouseY, nonHuman());

        drawCycleRow(graphics, ox, oy, ROW_SPIRIT_STAGE, PREFIX + "spirit_stage",
                Component.translatable(spiritStage().displayKey()),
                mouseX, mouseY, true);

        drawCycleRow(graphics, ox, oy, ROW_SPIRIT_LEVEL, PREFIX + "spirit_level",
                Component.literal("lv." + this.state.spiritLevel()),
                mouseX, mouseY, spiritStage() != SpiritStage.MORTAL);

        drawInfoRow(graphics, ox, oy, ROW_OWNED, PREFIX + "abilities",
                Component.translatable(PREFIX + "owned", ownedAbilities().size()));

        List<SpiritAbility> grantable = grantableAbilities();
        drawCycleRow(graphics, ox, oy, ROW_GRANT, PREFIX + "grant",
                abilityName(grantable, this.grantIndex), mouseX, mouseY, !grantable.isEmpty());
        drawActionButton(graphics, ox, oy, ROW_GRANT, Component.translatable(PREFIX + "grant_action"),
                mouseX, mouseY, !grantable.isEmpty());
        drawButton(graphics, browseX(ox), rowY(oy, ROW_GRANT), BROWSE_W, ARROW_H,
                Component.translatable(PREFIX + "browse"), mouseX, mouseY, true);

        List<SpiritAbility> owned = ownedAbilities();
        drawCycleRow(graphics, ox, oy, ROW_REVOKE, PREFIX + "revoke",
                abilityName(owned, this.revokeIndex), mouseX, mouseY, !owned.isEmpty());
        drawActionButton(graphics, ox, oy, ROW_REVOKE, Component.translatable(PREFIX + "revoke_action"),
                mouseX, mouseY, !owned.isEmpty());

        List<SpiritAbility> selectable = selectableAbilities();
        drawCycleRow(graphics, ox, oy, ROW_SELECT, PREFIX + "select",
                abilityName(selectable, this.selectIndex), mouseX, mouseY, !selectable.isEmpty());
        drawActionButton(graphics, ox, oy, ROW_SELECT, Component.translatable(PREFIX + "select_action"),
                mouseX, mouseY, !selectable.isEmpty());

        int resetX = valueX(ox);
        int resetW = actionX(ox) + ACTION_W - resetX;
        int resetY = rowY(oy, ROW_RESET);
        graphics.drawString(this.font, Component.translatable(PREFIX + "reset"),
                x, resetY + 1, COLOR_TEXT, false);
        drawButton(graphics, resetX, resetY, resetW, ARROW_H,
                Component.translatable(PREFIX + "reset_action"), mouseX, mouseY, true);
    }

    private Component abilityName(List<SpiritAbility> abilities, int index) {
        if (abilities.isEmpty()) {
            return Component.translatable(PREFIX + "none");
        }
        return Component.translatable(abilities.get(clampIndex(index, abilities.size())).nameKey());
    }

    private void drawInfoRow(GuiGraphics graphics, int ox, int oy, int row, String labelKey, Component value) {
        int y = rowY(oy, row);
        graphics.drawString(this.font, Component.translatable(labelKey), labelX(ox), y + 1, COLOR_TEXT, false);
        String text = this.font.plainSubstrByWidth(value.getString(), VALUE_W + ARROW_W + 2 + ACTION_W + 8);
        graphics.drawString(this.font, text, valueX(ox), y + 1, COLOR_TEXT, false);
    }

    private void drawCycleRow(GuiGraphics graphics, int ox, int oy, int row, String labelKey, Component value,
                              int mouseX, int mouseY, boolean arrowsEnabled) {
        int y = rowY(oy, row);
        graphics.drawString(this.font, Component.translatable(labelKey), labelX(ox), y + 1,
                arrowsEnabled ? COLOR_TEXT : COLOR_TEXT_MUTED, false);
        drawArrowButton(graphics, leftArrowX(ox), y, "<", mouseX, mouseY, arrowsEnabled);
        drawArrowButton(graphics, rightArrowX(ox), y, ">", mouseX, mouseY, arrowsEnabled);
        String text = this.font.plainSubstrByWidth(value.getString(), VALUE_W);
        int textX = valueX(ox) + (VALUE_W - this.font.width(text)) / 2;
        graphics.drawString(this.font, text, textX, y + 1, arrowsEnabled ? COLOR_TEXT : COLOR_TEXT_MUTED, false);
    }

    private void drawActionButton(GuiGraphics graphics, int ox, int oy, int row, Component label,
                                  int mouseX, int mouseY, boolean enabled) {
        drawButton(graphics, actionX(ox), rowY(oy, row), ACTION_W, ARROW_H, label, mouseX, mouseY, enabled);
    }

    private void drawArrowButton(GuiGraphics graphics, int x, int y, String arrow,
                                 int mouseX, int mouseY, boolean enabled) {
        drawButton(graphics, x, y, ARROW_W, ARROW_H, Component.literal(arrow), mouseX, mouseY, enabled);
    }

    private void drawButton(GuiGraphics graphics, int x, int y, int w, int h, Component label,
                            int mouseX, int mouseY, boolean enabled) {
        boolean hovered = enabled && inside(mouseX, mouseY, x, y, w, h);
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, COLOR_BORDER);
        int fill = !enabled ? COLOR_BUTTON_DISABLED : (hovered ? COLOR_BUTTON_HOVER : COLOR_BUTTON);
        graphics.fill(x, y, x + w, y + h, fill);
        graphics.drawCenteredString(this.font, label, x + w / 2, y + (h - 8) / 2 + 1,
                enabled ? COLOR_TEXT : COLOR_TEXT_MUTED);
    }

    private void renderConfirmButton(GuiGraphics graphics, int ox, int oy, int mouseX, int mouseY) {
        drawButton(graphics, confirmButtonX(ox), confirmButtonY(oy), CONFIRM_W, CONFIRM_H,
                Component.translatable(PREFIX + "confirm"), mouseX, mouseY, true);
    }

    // ==================== 交互 ====================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int ox = panelX();
        int oy = panelY();

        if (inside(mouseX, mouseY, confirmButtonX(ox), confirmButtonY(oy), CONFIRM_W, CONFIRM_H)) {
            this.minecraft.setScreen(null);
            return true;
        }

        if (clickArrow(mouseX, mouseY, ox, oy, ROW_RACE, true)) {
            return true;
        }
        if (clickArrow(mouseX, mouseY, ox, oy, ROW_MIND, nonHuman())) {
            return true;
        }
        if (clickArrow(mouseX, mouseY, ox, oy, ROW_SPIRIT_STAGE, true)) {
            return true;
        }
        if (clickArrow(mouseX, mouseY, ox, oy, ROW_SPIRIT_LEVEL, spiritStage() != SpiritStage.MORTAL)) {
            return true;
        }
        if (clickCycleArrows(mouseX, mouseY, ox, oy, ROW_GRANT, grantableAbilities().size(),
                true, delta -> this.grantIndex = Math.floorMod(this.grantIndex + delta, grantableAbilities().size()))) {
            return true;
        }
        if (clickCycleArrows(mouseX, mouseY, ox, oy, ROW_REVOKE, ownedAbilities().size(),
                true, delta -> this.revokeIndex = Math.floorMod(this.revokeIndex + delta, ownedAbilities().size()))) {
            return true;
        }
        if (clickCycleArrows(mouseX, mouseY, ox, oy, ROW_SELECT, selectableAbilities().size(),
                true, delta -> this.selectIndex = Math.floorMod(this.selectIndex + delta, selectableAbilities().size()))) {
            return true;
        }

        if (inside(mouseX, mouseY, browseX(ox), rowY(oy, ROW_GRANT), BROWSE_W, ARROW_H)) {
            openAbilityBrowser();
            return true;
        }
        if (inside(mouseX, mouseY, actionX(ox), rowY(oy, ROW_GRANT), ACTION_W, ARROW_H)) {
            List<SpiritAbility> grantable = grantableAbilities();
            if (!grantable.isEmpty()) {
                sendEdit(ChronicleService.ACTION_ABILITY_GRANT,
                        grantable.get(clampIndex(this.grantIndex, grantable.size())).id());
            }
            return true;
        }
        if (inside(mouseX, mouseY, actionX(ox), rowY(oy, ROW_REVOKE), ACTION_W, ARROW_H)) {
            List<SpiritAbility> owned = ownedAbilities();
            if (!owned.isEmpty()) {
                sendEdit(ChronicleService.ACTION_ABILITY_REVOKE,
                        owned.get(clampIndex(this.revokeIndex, owned.size())).id());
            }
            return true;
        }
        if (inside(mouseX, mouseY, actionX(ox), rowY(oy, ROW_SELECT), ACTION_W, ARROW_H)) {
            List<SpiritAbility> selectable = selectableAbilities();
            if (!selectable.isEmpty()) {
                sendEdit(ChronicleService.ACTION_ABILITY_SELECT,
                        selectable.get(clampIndex(this.selectIndex, selectable.size())).id());
            }
            return true;
        }
        int resetX = valueX(ox);
        int resetW = actionX(ox) + ACTION_W - resetX;
        if (inside(mouseX, mouseY, resetX, rowY(oy, ROW_RESET), resetW, ARROW_H)) {
            sendEdit(ChronicleService.ACTION_ABILITY_RESET, "");
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickArrow(double mouseX, double mouseY, int ox, int oy, int row, boolean enabled) {
        if (!enabled) {
            return false;
        }
        int y = rowY(oy, row);
        if (inside(mouseX, mouseY, leftArrowX(ox), y, ARROW_W, ARROW_H)) {
            handleServerCycle(row, -1);
            return true;
        }
        if (inside(mouseX, mouseY, rightArrowX(ox), y, ARROW_W, ARROW_H)) {
            handleServerCycle(row, 1);
            return true;
        }
        return false;
    }

    private boolean clickCycleArrows(double mouseX, double mouseY, int ox, int oy, int row, int listSize,
                                     boolean enabled, java.util.function.IntConsumer onDelta) {
        if (!enabled || listSize <= 0) {
            return false;
        }
        int y = rowY(oy, row);
        if (inside(mouseX, mouseY, leftArrowX(ox), y, ARROW_W, ARROW_H)) {
            onDelta.accept(-1);
            return true;
        }
        if (inside(mouseX, mouseY, rightArrowX(ox), y, ARROW_W, ARROW_H)) {
            onDelta.accept(1);
            return true;
        }
        return false;
    }

    private void handleServerCycle(int row, int delta) {
        switch (row) {
            case ROW_RACE -> {
                List<Race> races = RaceRegistry.all();
                if (races.isEmpty()) {
                    return;
                }
                int index = -1;
                for (int i = 0; i < races.size(); i++) {
                    if (races.get(i).id().toString().equals(this.state.raceId())) {
                        index = i;
                        break;
                    }
                }
                Race next = races.get(Math.floorMod(index + delta, races.size()));
                sendEdit(ChronicleService.ACTION_RACE, next.id().toString());
            }
            case ROW_MIND -> {
                if (!nonHuman()) {
                    return;
                }
                MindLevel[] levels = MindLevel.values();
                MindLevel next = levels[Math.floorMod(mindLevel().ordinal() + delta, levels.length)];
                sendEdit(ChronicleService.ACTION_MIND, next.id());
            }
            case ROW_SPIRIT_STAGE -> {
                List<SpiritStage> stages = allowedStages();
                if (stages.isEmpty()) {
                    return;
                }
                int index = stages.indexOf(spiritStage());
                if (index < 0) {
                    index = delta > 0 ? -1 : 0;
                }
                SpiritStage next = stages.get(Math.floorMod(index + delta, stages.size()));
                sendEdit(ChronicleService.ACTION_SPIRIT_STAGE, next.id());
            }
            case ROW_SPIRIT_LEVEL -> {
                SpiritStage stage = spiritStage();
                if (stage == SpiritStage.MORTAL) {
                    return;
                }
                int max = stage.unlimited() ? 999 : stage.maxLevel();
                int next = Math.max(1, Math.min(max, this.state.spiritLevel() + delta));
                if (next == this.state.spiritLevel()) {
                    return;
                }
                sendEdit(ChronicleService.ACTION_SPIRIT_LEVEL, String.valueOf(next));
            }
            default -> {
            }
        }
    }

    private void openAbilityBrowser() {
        if (this.minecraft == null) {
            return;
        }
        List<SpiritAbility> grantable = grantableAbilities();
        SpiritAbility initial = grantable.isEmpty()
                ? null
                : grantable.get(clampIndex(this.grantIndex, grantable.size()));
        this.minecraft.setScreen(new AbilityBrowseScreen(this, List.of(SpiritAbility.values()),
                new HashSet<>(ownedAbilities()), false, initial, ability -> {
                    int index = grantableAbilities().indexOf(ability);
                    if (index >= 0) {
                        this.grantIndex = index;
                    }
                }));
    }

    private void sendEdit(String action, String value) {
        PacketDistributor.sendToServer(new ChronicleEditPayload(this.state.targetUuid(), action, value));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
