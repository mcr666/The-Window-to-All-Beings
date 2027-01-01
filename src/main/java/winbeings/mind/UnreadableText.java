package winbeings.mind;

import net.minecraft.network.chat.Component;

/**
 * 低智力文本表现：保留原文但打上乱码样式，并清掉悬停/点击信息。
 */
public final class UnreadableText {
    public static final String INSERTION_MARKER = "win_beings:static_gibberish";

    private UnreadableText() {
    }

    public static Component gibberish(Component original) {
        return Component.literal(original.getString()).withStyle(style -> style
                .withObfuscated(true)
                .withHoverEvent(null)
                .withClickEvent(null)
                .withInsertion(INSERTION_MARKER));
    }
}
