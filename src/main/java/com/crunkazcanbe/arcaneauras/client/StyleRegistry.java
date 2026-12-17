package com.crunkazcanbe.arcaneauras.client;

import com.crunkazcanbe.arcaneauras.ArcaneAuras;
import com.crunkazcanbe.arcaneauras.ArcaneConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.io.File;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Decides the look of every enchantment, vanilla or modded:
 * 1. config/arcaneauras/enchantments.json override, 2. built-in table (vanilla + popular mods),
 * 3. keyword match on the enchantment id (fire/frost/holy/...), 4. automatic colour hashed from the id.
 */
public final class StyleRegistry {
    private StyleRegistry() {}

    public static final AuraStyle[] NONE = new AuraStyle[0];
    private static final Map<String, AuraStyle> BUILTIN = new LinkedHashMap<>();
    private static final Map<String, AuraStyle> OVERRIDES = new HashMap<>();
    private static final Map<Enchantment, AuraStyle> RESOLVED = new IdentityHashMap<>();
    private static final Map<NBTTagList, AuraStyle[]> STACK_CACHE = new IdentityHashMap<>();
    private static final List<Object[]> KEYWORDS = new ArrayList<>();

    private static void b(String id, FxKind k, int c, int c2) { BUILTIN.put(id, new AuraStyle(k, c, c2, 1f, true, "builtin")); }
    private static void kw(String regex, FxKind k) { KEYWORDS.add(new Object[]{java.util.regex.Pattern.compile(regex), k}); }

    static {
        // ---- vanilla ----
        b("minecraft:protection", FxKind.SHIELD, 0x8FC8FF, 0x3A6FD8);
        b("minecraft:fire_protection", FxKind.SHIELD, 0xFF9A3C, 0xC2410C);
        b("minecraft:feather_falling", FxKind.FEATHER, 0xF4F7FF, 0xB8C4E0);
        b("minecraft:blast_protection", FxKind.SHIELD, 0xC9B28A, 0x6B5B45);
        b("minecraft:projectile_protection", FxKind.SHIELD, 0x7FE0C8, 0x1F8A70);
        b("minecraft:respiration", FxKind.BUBBLE, 0x8EDBFF, 0x2B7BD8);
        b("minecraft:aqua_affinity", FxKind.WATER, 0x5FE3F0, 0x1C8FB0);
        b("minecraft:thorns", FxKind.THORNS, 0x8BC34A, 0x3E6B1F);
        b("minecraft:depth_strider", FxKind.WATER, 0x3D8BFF, 0x1B3F99);
        b("minecraft:frost_walker", FxKind.FROST, 0xD4F6FF, 0x6EC6FF);
        b("minecraft:binding_curse", FxKind.VOID, 0x8A1236, 0x2A0010);
        b("minecraft:sharpness", FxKind.SPARKLE, 0xA8F4FF, 0x4FB8E8);
        b("minecraft:smite", FxKind.HOLY, 0xFFF2A8, 0xFFC93D);
        b("minecraft:bane_of_arthropods", FxKind.WEB, 0x9BE15D, 0x4E7F2A);
        b("minecraft:knockback", FxKind.WIND, 0xE8F0FF, 0x9AA8C8);
        b("minecraft:fire_aspect", FxKind.FLAME, 0xFF7A1A, 0xFFD040);
        b("minecraft:looting", FxKind.GOLD, 0xFFD84A, 0xE0A000);
        b("minecraft:sweeping", FxKind.WIND, 0xD8E6FF, 0x8FA4D8);
        b("minecraft:efficiency", FxKind.SPEED, 0xFFE066, 0xFF9F1C);
        b("minecraft:silk_touch", FxKind.SILK, 0xF7F0FF, 0xC9B8F0);
        b("minecraft:unbreaking", FxKind.STEEL, 0xC8D0DC, 0x7D8796);
        b("minecraft:fortune", FxKind.GOLD, 0x57E389, 0xFFD84A);
        b("minecraft:power", FxKind.SPARKLE, 0xFF6A5A, 0xB01E1E);
        b("minecraft:punch", FxKind.WIND, 0xFFFFFF, 0xC0C8D8);
        b("minecraft:flame", FxKind.FLAME, 0xFF6A00, 0xFFC23D);
        b("minecraft:infinity", FxKind.RUNE, 0xC77DFF, 0x6A1FB0);
        b("minecraft:luck_of_the_sea", FxKind.GOLD, 0x4FE6D8, 0x1E9C9C);
        b("minecraft:lure", FxKind.BUBBLE, 0x4AA8FF, 0x1D5FB8);
        b("minecraft:mending", FxKind.MENDING, 0x7CFF6B, 0x2FBF3A);
        b("minecraft:vanishing_curse", FxKind.VOID, 0x5A2A8A, 0x120020);
        // ---- popular 1.12.2 mods ----
        b("cofhcore:holding", FxKind.RUNE, 0xA0A8FF, 0x4048B0);
        b("cofhcore:insight", FxKind.GOLD, 0xB6FF3B, 0x5FA000);
        b("cofhcore:leech", FxKind.BLOOD, 0xD01E3C, 0x6A0018);
        b("cofhcore:multishot", FxKind.SPARKLE, 0xFFB347, 0xB06000);
        b("cofhcore:smashing", FxKind.STEEL, 0xB0B0B0, 0x505050);
        b("cofhcore:smelting", FxKind.FLAME, 0xFF8C1A, 0xFFD040);
        b("cofhcore:soulbound", FxKind.SOUL, 0x66E0FF, 0x1A6F8F);
        b("cofhcore:vorpal", FxKind.BLOOD, 0xFF2E4C, 0x7A0018);
        b("enderio:soulbound", FxKind.SOUL, 0x66E0FF, 0x1A6F8F);
        b("enderio:repellent", FxKind.RUNE, 0xB070FF, 0x2E6F5A);
        b("enderio:shimmer", FxKind.SPARKLE, 0xFFFFFF, 0xFFE6FF);
        b("enderio:witherarrow", FxKind.VOID, 0x3A3A3A, 0x101010);
        b("enderio:witherweapon", FxKind.VOID, 0x3A3A3A, 0x101010);
        b("enderio:xpboost", FxKind.GOLD, 0xB6FF3B, 0x5FA000);
        b("enderio:autosmelt", FxKind.FLAME, 0xFF8C1A, 0xFFD040);
        b("ebwizardry:magic_protection", FxKind.SHIELD, 0xC77DFF, 0x6A1FB0);
        b("ebwizardry:frost_protection", FxKind.SHIELD, 0xBDEFFF, 0x4FB8E8);
        b("ebwizardry:shock_protection", FxKind.SHIELD, 0xFFF36B, 0xC0A000);
        b("ebwizardry:flaming_weapon", FxKind.FLAME, 0xFF6A00, 0xFFC23D);
        b("ebwizardry:freezing_weapon", FxKind.FROST, 0xD4F6FF, 0x6EC6FF);
        b("ebwizardry:magic_sword", FxKind.RUNE, 0xC77DFF, 0x6A1FB0);
        b("ebwizardry:magic_bow", FxKind.RUNE, 0xC77DFF, 0x6A1FB0);
        b("cyclicmagic:enchantment.lifeleech", FxKind.BLOOD, 0xD01E3C, 0x6A0018);
        b("cyclicmagic:enchantment.autosmelt", FxKind.FLAME, 0xFF8C1A, 0xFFD040);
        b("cyclicmagic:enchantment.magnet", FxKind.SPARKLE, 0xFF5050, 0x5050FF);
        b("cyclicmagic:enchantment.venom", FxKind.POISON, 0x7CE04A, 0x2F7A1C);
        b("cyclicmagic:enchantment.beheading", FxKind.BLOOD, 0xB0102C, 0x400010);
        b("randomthings:magnetic", FxKind.SPARKLE, 0xFF5050, 0x5050FF);

        // ---- keyword rules for every other modded enchantment (first match wins) ----
        kw("curse|cursed|vanish|binding", FxKind.VOID);
        kw("fire|flame|burn|blaze|smelt|lava|ember|inferno|heat|scorch|magma|cinder|ignit", FxKind.FLAME);
        kw("frost|ice|icy|freez|cold|snow|chill|glaci|winter|frozen", FxKind.FROST);
        kw("holy|smite|divin|bless|radian|sacred|angel|celest|solar|sun|purif|light", FxKind.HOLY);
        kw("arthropod|spider|web|insect", FxKind.WEB);
        kw("venom|poison|toxic|plague|blight", FxKind.POISON);
        kw("leech|vamp|steal|blood|bleed|drain|crimson|behead|vorpal|reap", FxKind.BLOOD);
        kw("heal|mend|regen|repair|vital|restor|gourmand|life", FxKind.MENDING);
        kw("loot|fortune|luck|treasure|gold|midas|gambl|greed|wealth|xp|exp|insight|wisdom", FxKind.GOLD);
        kw("protect|guard|shield|armou?r|ward|defen|resist|barrier|bulwark|aegis|cushion|dampen|stance|brace", FxKind.SHIELD);
        kw("thorn|spike|retali|reflect|barb|spine", FxKind.THORNS);
        kw("water|aqua|swim|depth|tide|sea|ocean|breath|respir|drown|lure|fish|angl|salin", FxKind.BUBBLE);
        kw("feather|fall|glide|float|levit", FxKind.FEATHER);
        kw("wind|knock|punch|push|gust|sweep|launch|jump|leap|air|dash|swift|speed|haste|quick|agil|step", FxKind.WIND);
        kw("thunder|lightn|shock|storm|electr|spark|volt|static|charge", FxKind.ELECTRIC);
        kw("wither|void|soul|shadow|dark|death|necro|ender|abyss|night|doom|demon|grave", FxKind.VOID);
        kw("sharp|edge|blade|sever|cut|slash|pierc|crit|precis|keen|breach|apex|bullseye|archer|aim|cull", FxKind.SPARKLE);
        kw("efficien|dig|mine|excavat|drill|tunnel|break|chainsaw|vein|harvest|smash|crush|demolish|autofire|overdrive", FxKind.SPEED);
        kw("unbreak|durab|reinforc|steel|harden|sturdy|tough|anchor|gargoyle", FxKind.STEEL);
        kw("silk|gentle|soft|careful", FxKind.SILK);
        kw("magic|arcane|rune|mana|spell|mystic|enchant|ally|summon", FxKind.RUNE);
    }

    /** Reads enchantments.json (writes a commented default first time) and enchantments_detected.txt. */
    public static synchronized void reload() {
        RESOLVED.clear(); STACK_CACHE.clear(); OVERRIDES.clear();
        File f = new File(ArcaneAuras.configDir, "enchantments.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
        try {
            if (!f.exists()) {
                JsonObject root = new JsonObject();
                root.addProperty("_help", "Per-enchantment looks. Key = enchantment id. effect = one of "
                        + kindList() + ". color/color2 = #RRGGBB (main + accent/outer outline). rate = particle amount (1 = normal). "
                        + "enabled = false hides that enchantment. Unlisted enchantments use built-in, keyword or automatic looks; "
                        + "see enchantments_detected.txt for every enchantment in your pack and its current look. /arcaneauras reload applies edits.");
                JsonObject en = new JsonObject();
                for (Map.Entry<String, AuraStyle> e : BUILTIN.entrySet()) en.add(e.getKey(), toJson(e.getValue()));
                root.add("enchantments", en);
                try (Writer w = Files.newBufferedWriter(f.toPath(), StandardCharsets.UTF_8)) { gson.toJson(root, w); }
            }
            try (Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                JsonElement el = new JsonParser().parse(r);
                if (el.isJsonObject() && el.getAsJsonObject().has("enchantments")) {
                    for (Map.Entry<String, JsonElement> e : el.getAsJsonObject().getAsJsonObject("enchantments").entrySet()) {
                        AuraStyle s = fromJson(e.getKey(), e.getValue().getAsJsonObject());
                        if (s != null) OVERRIDES.put(e.getKey().toLowerCase(Locale.ROOT), s);
                    }
                }
            }
        } catch (Exception ex) {
            ArcaneAuras.LOG.error("Could not read {} - using built-in looks", f, ex);
        }
        writeDetected();
    }

    private static String kindList() {
        StringBuilder sb = new StringBuilder();
        for (FxKind k : FxKind.values()) if (k != FxKind.RING && k != FxKind.GLOW) sb.append(sb.length() > 0 ? ", " : "").append(k.name().toLowerCase(Locale.ROOT));
        return sb.toString();
    }

    private static JsonObject toJson(AuraStyle s) {
        JsonObject o = new JsonObject();
        o.addProperty("effect", s.kind.name().toLowerCase(Locale.ROOT));
        o.addProperty("color", String.format("#%06X", s.color));
        o.addProperty("color2", String.format("#%06X", s.color2));
        o.addProperty("rate", s.rate);
        o.addProperty("enabled", s.enabled);
        return o;
    }

    private static AuraStyle fromJson(String id, JsonObject o) {
        AuraStyle base = BUILTIN.containsKey(id) ? BUILTIN.get(id) : guess(id);
        FxKind k = o.has("effect") ? FxKind.byName(o.get("effect").getAsString()) : base.kind;
        if (k == null) { ArcaneAuras.LOG.warn("{}: unknown effect '{}'", id, o.get("effect")); k = base.kind; }
        int c = o.has("color") ? parseColor(o.get("color").getAsString(), base.color) : base.color;
        int c2 = o.has("color2") ? parseColor(o.get("color2").getAsString(), base.color2) : base.color2;
        float rate = o.has("rate") ? o.get("rate").getAsFloat() : 1f;
        boolean en = !o.has("enabled") || o.get("enabled").getAsBoolean();
        return new AuraStyle(k, c, c2, rate, en, "config");
    }

    static int parseColor(String s, int def) {
        try { return Integer.parseInt(s.trim().replace("#", "").replace("0x", ""), 16) & 0xFFFFFF; }
        catch (NumberFormatException e) { return def; }
    }

    /** Keyword match on the id path, else an automatic colour from the id hash. */
    static AuraStyle guess(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        path = path.toLowerCase(Locale.ROOT);
        int h = id.hashCode();
        for (Object[] rule : KEYWORDS) {
            if (((java.util.regex.Pattern) rule[0]).matcher(path).find()) {
                FxKind k = (FxKind) rule[1];
                // small hue nudge per id so two "fire" enchants are not identical
                return new AuraStyle(k, nudge(k.color, h), nudge(k.color2, h >> 8), 1f, true, "keyword");
            }
        }
        float hue = ((h >>> 8) & 0xFFFF) / 65536f;
        int c = java.awt.Color.HSBtoRGB(hue, 0.55f, 1f);
        int c2 = java.awt.Color.HSBtoRGB((hue + 0.08f) % 1f, 0.8f, 0.75f);
        FxKind[] pool = {FxKind.RUNE, FxKind.SPARKLE, FxKind.SILK, FxKind.SOUL};
        return new AuraStyle(pool[Math.floorMod(h, pool.length)], c, c2, 1f, true, "auto");
    }

    private static int nudge(int rgb, int h) {
        int d = (h & 7) - 3;
        int r = clamp(((rgb >> 16) & 255) + d * 6), g = clamp(((rgb >> 8) & 255) - d * 4), b = clamp((rgb & 255) + d * 5);
        return (r << 16) | (g << 8) | b;
    }
    private static int clamp(int v) { return v < 0 ? 0 : Math.min(255, v); }

    public static synchronized AuraStyle styleOf(Enchantment e) {
        AuraStyle s = RESOLVED.get(e);
        if (s == null) {
            ResourceLocation rl = e.getRegistryName();
            String id = rl == null ? "unknown:" + e.getName() : rl.toString();
            s = OVERRIDES.get(id);
            if (s == null) s = BUILTIN.get(id);
            if (s == null) s = e.isCurse() ? new AuraStyle(FxKind.VOID, 0x7A1A5A, 0x1A0014, 1f, true, "keyword") : guess(id);
            RESOLVED.put(e, s);
        }
        return s;
    }

    /** The enabled looks of all enchantments on a stack (cached per NBT list). Never null. */
    public static AuraStyle[] stylesOf(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTagCompound()) return NONE;
        NBTTagCompound tag = stack.getTagCompound();
        String key;
        if (tag.hasKey("ench", 9)) key = "ench";
        else if (tag.hasKey("StoredEnchantments", 9) && stack.getItem() == Items.ENCHANTED_BOOK && ArcaneConfig.includeEnchantedBooks) key = "StoredEnchantments";
        else return NONE;
        NBTTagList list = tag.getTagList(key, 10);
        synchronized (StyleRegistry.class) {
            AuraStyle[] cached = STACK_CACHE.get(list);
            if (cached != null) return cached;
            List<AuraStyle> out = new ArrayList<>(list.tagCount());
            for (int i = 0; i < list.tagCount(); i++) {
                Enchantment en = Enchantment.getEnchantmentByID(list.getCompoundTagAt(i).getShort("id"));
                if (en == null) continue;
                AuraStyle s = styleOf(en);
                if (s.enabled) out.add(s);
            }
            AuraStyle[] arr = out.isEmpty() ? NONE : out.toArray(new AuraStyle[0]);
            if (STACK_CACHE.size() > 1024) STACK_CACHE.clear(); // ponytail: crude bound, items rarely exceed it
            STACK_CACHE.put(list, arr);
            return arr;
        }
    }

    private static void writeDetected() {
        Map<String, String> lines = new TreeMap<>();
        for (Enchantment e : ForgeRegistries.ENCHANTMENTS) {
            AuraStyle s = styleOf(e);
            lines.put(String.valueOf(e.getRegistryName()), String.format("%-10s %-8s #%06X #%06X%s", s.source, s.kind.name().toLowerCase(Locale.ROOT), s.color, s.color2, s.enabled ? "" : "  (disabled)"));
        }
        StringBuilder sb = new StringBuilder("# Every enchantment in this pack and the look Arcane Auras gives it.\n# source: config = enchantments.json, builtin, keyword (matched its name), auto (colour from its id)\n# Copy an id into enchantments.json to change it.\n\n");
        for (Map.Entry<String, String> e : lines.entrySet()) sb.append(String.format("%-50s %s%n", e.getKey(), e.getValue()));
        try { Files.write(new File(ArcaneAuras.configDir, "enchantments_detected.txt").toPath(), sb.toString().getBytes(StandardCharsets.UTF_8)); }
        catch (Exception ex) { ArcaneAuras.LOG.warn("Could not write enchantments_detected.txt", ex); }
        ArcaneAuras.LOG.info("Arcane Auras: {} enchantments styled ({} overrides from enchantments.json)", lines.size(), OVERRIDES.size());
    }
}
