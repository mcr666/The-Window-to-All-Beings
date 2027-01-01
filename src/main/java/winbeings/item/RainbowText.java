package winbeings.item;

import java.awt.Color;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;

/**
 * 逐字彩虹渐变动画文本：每次调用按当前时间重新生成每个字符的颜色，逐字错开色相并随时间循环。
 */
public final class RainbowText {
    private static final long PERIOD_MS = 4000L;
    private static final float CHAR_HUE_STEP_TURNS = 0.06F;

    private RainbowText() {
    }

    public static MutableComponent rainbow(String text) {
        MutableComponent result = Component.empty();
        if (text == null || text.isEmpty()) {
            return result;
        }
        float phase = (float) ((Util.getMillis() % PERIOD_MS) / (double) PERIOD_MS);
        int[] codePoints = text.codePoints().toArray();
        for (int i = 0; i < codePoints.length; i++) {
            float hue = (phase + i * CHAR_HUE_STEP_TURNS) % 1.0F;
            int rgb = Color.HSBtoRGB(hue, 1.0F, 1.0F) & 0xFFFFFF;
            String character = new String(Character.toChars(codePoints[i]));
            result.append(Component.literal(character).withStyle(style -> style.withColor(TextColor.fromRgb(rgb))));
        }
        return result;
    }
}
