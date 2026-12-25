package dev.rdh.sarcio.util;

import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.options.GameOptions;

public final class UnicodeFont {
    // the default font only has some of these alphabets' letters, so words would mix both fonts
    private static final List<String> PARTIAL_ALPHABETS = Arrays.asList("el_GR", "vi_VN");

    private UnicodeFont() {}

    public static boolean shouldUse(boolean vanilla) {
        GameOptions options = Minecraft.getInstance().options;
        return vanilla && (options.forceUnicodeFont || PARTIAL_ALPHABETS.contains(options.language));
    }
}
