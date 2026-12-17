package com.crunkazcanbe.arcaneauras.client;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Every particle look the mod can make. Each enchantment maps to one kind plus its own colours.
 * Numbers: vertical drift per tick, gravity, base life (ticks), base size, sideways wobble, flicker, animate frames.
 */
public enum FxKind {
    SPARKLE(0.004f, 0f, 14, 0.11f, 0f, true, false, 0xA8F4FF, 0x4FB8E8, "sparkle", "twinkle"),
    FLAME(0.035f, 0f, 12, 0.10f, 0.01f, false, true, 0xFF7A1A, 0xFFD040, "flame_0", "flame_1", "flame_2"),
    FROST(-0.008f, 0.002f, 26, 0.09f, 0.01f, true, false, 0xD4F6FF, 0x6EC6FF, "snow", "twinkle"),
    HOLY(0.045f, 0f, 16, 0.13f, 0f, true, false, 0xFFF2A8, 0xFFD34D, "ray", "glow", "twinkle"),
    WEB(-0.01f, 0.01f, 18, 0.10f, 0f, false, false, 0x9BE15D, 0x4E7F2A, "web", "drop"),
    POISON(0.01f, 0.012f, 20, 0.08f, 0.01f, false, false, 0x7CE04A, 0x2F7A1C, "drop", "glow"),
    GOLD(0.02f, 0.012f, 18, 0.09f, 0f, true, false, 0xFFD84A, 0xE0A000, "coin", "sparkle"),
    MENDING(0.03f, 0f, 20, 0.09f, 0.008f, false, false, 0x7CFF6B, 0x2FBF3A, "plus", "glow"),
    STEEL(0.002f, 0f, 10, 0.10f, 0f, true, false, 0xC8D0DC, 0x7D8796, "twinkle", "sparkle"),
    SHIELD(0.006f, 0f, 14, 0.14f, 0f, false, false, 0x8FC8FF, 0x3A6FD8, "hex"),
    THORNS(0.0f, 0f, 10, 0.09f, 0f, false, false, 0x8BC34A, 0x3E6B1F, "spike"),
    BUBBLE(0.03f, 0f, 22, 0.08f, 0.015f, false, false, 0x8EDBFF, 0x2B7BD8, "bubble"),
    WATER(0.01f, 0f, 20, 0.10f, 0.02f, false, false, 0x3D8BFF, 0x1B3F99, "swirl", "bubble"),
    WIND(0.004f, 0f, 12, 0.12f, 0f, false, false, 0xE8F0FF, 0x9AA8C8, "streak", "feather"),
    FEATHER(-0.012f, 0f, 30, 0.10f, 0.02f, false, false, 0xF4F7FF, 0xB8C4E0, "feather"),
    SPEED(0.0f, 0f, 8, 0.12f, 0f, false, false, 0xFFE066, 0xFF9F1C, "streak", "twinkle"),
    SILK(0.006f, 0f, 26, 0.08f, 0.01f, true, false, 0xF7F0FF, 0xC9B8F0, "glow", "twinkle"),
    VOID(0.008f, 0f, 26, 0.13f, 0.006f, false, false, 0x6A2A9A, 0x14001F, "smoke", "swirl"),
    SOUL(0.03f, 0f, 24, 0.10f, 0.01f, false, false, 0x66E0FF, 0x1A6F8F, "glow", "swirl"),
    BLOOD(-0.01f, 0.03f, 18, 0.08f, 0f, false, false, 0xD01E3C, 0x6A0018, "drop"),
    ELECTRIC(0.0f, 0f, 6, 0.11f, 0f, true, false, 0xFFF36B, 0x6BD6FF, "bolt", "twinkle"),
    RUNE(0.015f, 0f, 22, 0.10f, 0.004f, false, false, 0xC77DFF, 0x6A1FB0, "rune_0", "rune_1", "rune_2", "rune_3"),
    /** Impact shock ring: grows instead of drifting. Not picked for enchantments, used by hit bursts. */
    RING(0f, 0f, 7, 0.25f, 0f, false, false, 0xFFFFFF, 0xFFFFFF, "ring"),
    /** Soft aura blob behind enchanted things. */
    GLOW(0.003f, 0f, 20, 0.35f, 0f, false, false, 0xFFFFFF, 0xFFFFFF, "glow");

    public final float rise, gravity, size, wobble;
    public final int life, color, color2;
    public final boolean flicker, animate;
    public final String[] spriteNames;
    public TextureAtlasSprite[] sprites = new TextureAtlasSprite[0];

    FxKind(float rise, float gravity, int life, float size, float wobble, boolean flicker, boolean animate,
           int color, int color2, String... spriteNames) {
        this.rise = rise; this.gravity = gravity; this.life = life; this.size = size; this.wobble = wobble;
        this.flicker = flicker; this.animate = animate; this.color = color; this.color2 = color2;
        this.spriteNames = spriteNames;
    }

    public static FxKind byName(String s) {
        for (FxKind k : values()) if (k.name().equalsIgnoreCase(s)) return k;
        return null;
    }
}
