package com.crunkazcanbe.arcaneauras;

import net.minecraftforge.common.config.Config;

/** In-game editable via Mods > Arcane Auras > Config. Per-enchantment looks live in config/arcaneauras/enchantments.json. */
@Config(modid = ArcaneAuras.MODID, name = "arcaneauras/arcaneauras")
public class ArcaneConfig {

    @Config.Comment("Master strength of every effect: particle amount, outline brightness, trail brightness. 0 = off, 1 = normal, 2 = extra.")
    @Config.RangeDouble(min = 0, max = 2)
    @Config.SlidingOption
    public static double intensity = 1.0;

    @Config.Comment("Hard cap on particles this mod spawns per game tick (keeps FPS safe in crowds).")
    @Config.RangeInt(min = 0, max = 400)
    public static int maxParticlesPerTick = 60;

    @Config.Comment("Only entities / items within this many blocks get particles and trails.")
    @Config.RangeInt(min = 4, max = 96)
    public static int effectRange = 24;

    @Config.Comment("Enchanted books get outlines/effects too (off by default: JEI shows hundreds of them).")
    public static boolean includeEnchantedBooks = false;

    @Config.Comment("Outline thickness in item pixels.")
    @Config.RangeDouble(min = 0.25, max = 3)
    @Config.SlidingOption
    public static double outlineWidth = 1.0;

    @Config.Comment("Draw a second, softer outer outline (two-tone aura). Off halves the outline cost.")
    public static boolean doubleOutline = true;

    @Config.Comment("Outline opacity.")
    @Config.RangeDouble(min = 0, max = 1)
    @Config.SlidingOption
    public static double outlineOpacity = 0.9;

    @Config.Comment("Outlines on items held in first and third person (players, mobs, armor stands).")
    public static boolean outlineHeld = true;
    @Config.Comment("Outlines on dropped items.")
    public static boolean outlineGround = true;
    @Config.Comment("Outlines on items in item frames.")
    public static boolean outlineFrames = true;
    @Config.Comment("Outlines on items in inventories / GUIs.")
    public static boolean outlineGui = true;
    @Config.Comment("Soft coloured halo behind enchanted items in inventories / GUIs.")
    public static boolean guiHalo = true;

    @Config.Comment("Particles around enchanted items held by players, mobs and armor stands.")
    public static boolean heldParticles = true;
    @Config.Comment("Particles around enchanted dropped items.")
    public static boolean groundParticles = true;
    @Config.Comment("Particles around enchanted items in item frames.")
    public static boolean frameParticles = true;
    @Config.Comment("Particle auras around anyone wearing enchanted armor.")
    public static boolean armorParticles = true;
    @Config.Comment("Glowing silhouette lines on enchanted armor pieces.")
    public static boolean armorOutline = true;
    @Config.Comment("Armor outline line width in screen pixels (shrinks with distance).")
    @Config.RangeDouble(min = 1, max = 6)
    public static double armorOutlineWidth = 2.5;
    @Config.Comment("Coloured trail when swinging an enchanted weapon or tool.")
    public static boolean swingTrails = true;
    @Config.Comment("Burst of the weapon's enchantment effects when you hit something.")
    public static boolean hitImpacts = true;
    @Config.Comment("Trails behind arrows shot from enchanted bows.")
    public static boolean arrowTrails = true;
    @Config.Comment("Energy gathering at an enchanted bow while it is drawn.")
    public static boolean bowCharge = true;
    @Config.Comment("Effects around the bobber of an enchanted fishing rod.")
    public static boolean fishingEffects = true;
    @Config.Comment("Draw item/armor outlines even while a shader pack is active. Shader packs ignore the trick the outlines use, so they usually look wrong; particles, trails and GUI outlines work either way.")
    public static boolean outlinesUnderShaders = false;
    @Config.Comment("Show held-item particles in your own first-person view (they spawn near the camera).")
    public static boolean firstPersonParticles = true;
}
