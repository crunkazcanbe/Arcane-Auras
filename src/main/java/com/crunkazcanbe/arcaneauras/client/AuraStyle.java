package com.crunkazcanbe.arcaneauras.client;

/** The look of one enchantment: particle kind, main + accent colour, emission rate, source of the setting. */
public final class AuraStyle {
    public final FxKind kind;
    public final int color, color2;
    public final float rate;
    public final boolean enabled;
    public final String source; // "config", "builtin", "keyword", "auto"

    public AuraStyle(FxKind kind, int color, int color2, float rate, boolean enabled, String source) {
        this.kind = kind; this.color = color & 0xFFFFFF; this.color2 = color2 & 0xFFFFFF;
        this.rate = rate; this.enabled = enabled; this.source = source;
    }
}
