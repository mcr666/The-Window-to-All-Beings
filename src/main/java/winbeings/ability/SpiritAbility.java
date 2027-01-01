package winbeings.ability;

/**
 * 灵力能力定义（纯数据）：系别、御灵系元素、是否独占、是否主动、灵力消耗、冷却与是否已实装。
 * 未实装的能力可被命令授予与展示，但不参与随机获取，也无法施放效果。
 */
public enum SpiritAbility {
    // 御灵系·金
    METAL_CONTROL("metal_control", AbilityCategory.YULING, AbilityElement.METAL, false, true, 20.0F, 100, false),
    SHARP_EDGE("sharp_edge", AbilityCategory.YULING, AbilityElement.METAL, false, false, 0.0F, 0, false),
    VORTEX("vortex", AbilityCategory.YULING, AbilityElement.METAL, false, true, 15.0F, 100, false),
    // 御灵系·木
    NOURISH("nourish", AbilityCategory.YULING, AbilityElement.WOOD, false, true, 10.0F, 60, true),
    ROOT_BIND("root_bind", AbilityCategory.YULING, AbilityElement.WOOD, false, true, 20.0F, 200, false),
    WOODEN_FORM("wooden_form", AbilityCategory.YULING, AbilityElement.WOOD, false, true, 25.0F, 240, false),
    // 御灵系·水
    COLD_STREAM("cold_stream", AbilityCategory.YULING, AbilityElement.WATER, false, true, 25.0F, 200, true),
    ICE_SPIKE("ice_spike", AbilityCategory.YULING, AbilityElement.WATER, false, true, 30.0F, 120, false),
    MIST_HIDE("mist_hide", AbilityCategory.YULING, AbilityElement.WATER, false, true, 20.0F, 200, true),
    // 御灵系·火
    FLAME_BLADE("flame_blade", AbilityCategory.YULING, AbilityElement.FIRE, false, true, 15.0F, 200, true),
    FLAME_BREATH("flame_breath", AbilityCategory.YULING, AbilityElement.FIRE, false, true, 30.0F, 100, false),
    EMBER_RING("ember_ring", AbilityCategory.YULING, AbilityElement.FIRE, false, true, 25.0F, 200, false),
    // 御灵系·土
    QUICK_DIG("quick_dig", AbilityCategory.YULING, AbilityElement.EARTH, false, true, 15.0F, 600, true),
    EARTH_CONTROL("earth_control", AbilityCategory.YULING, AbilityElement.EARTH, false, true, 40.0F, 300, false),
    STONE_ARMOR("stone_armor", AbilityCategory.YULING, AbilityElement.EARTH, false, true, 20.0F, 300, false),
    // 造物系
    BIONIC("bionic", AbilityCategory.CREATION, null, false, false, 0.0F, 0, false),
    HANDCRAFT("handcraft", AbilityCategory.CREATION, null, false, false, 0.0F, 0, false),
    SPIRIT_PUPPET("spirit_puppet", AbilityCategory.CREATION, null, false, true, 30.0F, 1200, false),
    // 锁御系
    SHAPING("shaping", AbilityCategory.LOCKING, null, true, true, 30.0F, 0, false),
    INFUSE_SPIRIT("infuse_spirit", AbilityCategory.LOCKING, null, false, false, 0.0F, 0, false),
    TOUGHEN("toughen", AbilityCategory.LOCKING, null, false, false, 0.0F, 0, true),
    // 生灵系
    HEAL("heal", AbilityCategory.LIFEBEING, null, true, true, 25.0F, 200, true),
    SEIZE("seize", AbilityCategory.LIFEBEING, null, true, true, 25.0F, 300, true),
    MIGHT("might", AbilityCategory.LIFEBEING, null, false, true, 20.0F, 600, true),
    // 心灵系
    INSIGHT("insight", AbilityCategory.MIND, null, false, true, 15.0F, 200, false),
    MIND_CONTROL("mind_control", AbilityCategory.MIND, null, false, true, 50.0F, 1200, false),
    CLEANSE("cleanse", AbilityCategory.MIND, null, false, true, 40.0F, 1200, true),
    // 空间系
    TELEPORT("teleport", AbilityCategory.SPACE, null, false, true, 20.0F, 100, false),
    DOMAIN("domain", AbilityCategory.SPACE, null, false, true, 60.0F, 1200, false),
    QIAN_KUN("qian_kun", AbilityCategory.SPACE, null, false, false, 0.0F, 0, false),
    DEVOUR("devour", AbilityCategory.SPACE, null, false, true, 10.0F, 20, false),
    BLESSED_SPIRIT("blessed_spirit", AbilityCategory.SPACE, null, false, false, 0.0F, 0, false);

    private final String id;
    private final AbilityCategory category;
    private final AbilityElement element;
    private final boolean exclusive;
    private final boolean active;
    private final float manaCost;
    private final int cooldownTicks;
    private final boolean implemented;

    SpiritAbility(String id, AbilityCategory category, AbilityElement element, boolean exclusive,
                  boolean active, float manaCost, int cooldownTicks, boolean implemented) {
        this.id = id;
        this.category = category;
        this.element = element;
        this.exclusive = exclusive;
        this.active = active;
        this.manaCost = manaCost;
        this.cooldownTicks = cooldownTicks;
        this.implemented = implemented;
    }

    public String id() {
        return id;
    }

    public AbilityCategory category() {
        return category;
    }

    public AbilityElement element() {
        return element;
    }

    public boolean exclusive() {
        return exclusive;
    }

    public boolean active() {
        return active;
    }

    public float manaCost() {
        return manaCost;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public boolean implemented() {
        return implemented;
    }

    public String nameKey() {
        return "ability.win_beings." + id + ".name";
    }

    public String descKey() {
        return "ability.win_beings." + id + ".desc";
    }

    public static SpiritAbility byId(String id) {
        if (id == null) {
            return null;
        }
        for (SpiritAbility ability : values()) {
            if (ability.id.equals(id)) {
                return ability;
            }
        }
        return null;
    }
}
