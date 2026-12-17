package com.crunkazcanbe.arcaneauras.client;

import com.crunkazcanbe.arcaneauras.ArcaneAuras;
import com.crunkazcanbe.arcaneauras.ArcaneConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Random;

/** Client-side spawning of every particle effect, the swing-trail ribbons and hit bursts. */
public class AuraEvents {
    private static final Random RNG = new Random();
    private static final EntityEquipmentSlot[] ARMOR = {EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET};
    private static int budget;
    private static float density;

    // ------------------------------------------------------------------ setup

    @SubscribeEvent
    public void onStitch(TextureStitchEvent.Pre e) {
        if (!"textures".equals(e.getMap().getBasePath())) return;
        for (FxKind k : FxKind.values()) {
            k.sprites = new net.minecraft.client.renderer.texture.TextureAtlasSprite[k.spriteNames.length];
            for (int i = 0; i < k.spriteNames.length; i++)
                k.sprites[i] = e.getMap().registerSprite(new ResourceLocation(ArcaneAuras.MODID, "particle/" + k.spriteNames[i]));
        }
    }

    @SubscribeEvent
    public void onStitched(TextureStitchEvent.Post e) {
        if ("textures".equals(e.getMap().getBasePath())) ItemOutline.clearCache();
    }

    @SubscribeEvent
    public void onConfig(ConfigChangedEvent.OnConfigChangedEvent e) {
        if (!ArcaneAuras.MODID.equals(e.getModID())) return;
        ConfigManager.sync(ArcaneAuras.MODID, Config.Type.INSTANCE);
        StyleRegistry.reload();
    }

    // ------------------------------------------------------------------ particles

    private static boolean emit(FxKind kind, int rgb, double x, double y, double z, double vx, double vy, double vz, float size, float alpha, boolean force) {
        if (!force && budget <= 0) return false;
        budget--;
        Minecraft.getMinecraft().effectRenderer.addEffect(new AuraParticle(Minecraft.getMinecraft().world, x, y, z, vx, vy, vz, kind, rgb, size, alpha));
        return true;
    }

    private static double rs(double r) { return (RNG.nextDouble() * 2 - 1) * r; }

    /** One particle of a style somewhere in a sphere of radius {@code spread}. */
    static void puff(AuraStyle s, double x, double y, double z, double spread, float size, boolean force) {
        int c = RNG.nextFloat() < 0.7f ? s.color : s.color2;
        double ox = rs(spread), oy = rs(spread), oz = rs(spread);
        double vx = rs(0.008), vy = rs(0.006), vz = rs(0.008);
        switch (s.kind) {
            case THORNS: vx = ox * 0.18; vy = oy * 0.18; vz = oz * 0.18; break;
            case SPEED: case WIND: double a = RNG.nextDouble() * Math.PI * 2; vx = Math.cos(a) * 0.05; vz = Math.sin(a) * 0.05; break;
            case VOID: c = RNG.nextBoolean() ? s.color : s.color2; break;
            default: break;
        }
        emit(s.kind, c, x + ox, y + oy, z + oz, vx, vy, vz, size, s.kind == FxKind.VOID ? 0.85f : 0.95f, force);
    }

    /** Ambient emission for one enchanted stack at a point. */
    private static void stackAura(ItemStack stack, double x, double y, double z, double spread, float size, float rateMul) {
        AuraStyle[] st = StyleRegistry.stylesOf(stack);
        if (st.length == 0) return;
        for (AuraStyle s : st) {
            float p = 0.22f * s.rate * density * rateMul / (float) Math.sqrt(st.length);
            while (p > 0) { if (RNG.nextFloat() < p) puff(s, x, y, z, spread, size, false); p -= 1f; }
        }
        if (RNG.nextFloat() < 0.05f * density * rateMul)
            emit(FxKind.GLOW, ItemOutline.cycleColor(st, false, ItemOutline.time()), x, y, z, 0, 0, 0, size, 0.22f, false);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.isGamePaused() || mc.getRenderViewEntity() == null) return;
        float setting = mc.gameSettings.particleSetting == 0 ? 1f : mc.gameSettings.particleSetting == 1 ? 0.5f : 0.2f;
        density = (float) ArcaneConfig.intensity * setting;
        budget = (int) (ArcaneConfig.maxParticlesPerTick * setting);
        if (density <= 0 || budget <= 0) return;

        Entity view = mc.getRenderViewEntity();
        boolean firstPerson = mc.gameSettings.thirdPersonView == 0;
        double r2 = ArcaneConfig.effectRange * (double) ArcaneConfig.effectRange;
        List<Entity> list = mc.world.loadedEntityList;
        for (int i = 0; i < list.size() && budget > 0; i++) {
            Entity en = list.get(i);
            if (en.getDistanceSq(view) > r2 || en.isInvisible()) continue;
            if (en instanceof EntityItem) {
                if (ArcaneConfig.groundParticles) stackAura(((EntityItem) en).getItem(), en.posX, en.posY + 0.3, en.posZ, 0.22, 0.8f, 1f);
            } else if (en instanceof EntityItemFrame) {
                if (ArcaneConfig.frameParticles) {
                    AxisAlignedBB bb = en.getEntityBoundingBox();
                    stackAura(((EntityItemFrame) en).getDisplayedItem(), (bb.minX + bb.maxX) / 2, (bb.minY + bb.maxY) / 2, (bb.minZ + bb.maxZ) / 2, 0.28, 0.8f, 0.8f);
                }
            } else if (en instanceof EntityLivingBase) {
                living((EntityLivingBase) en, en == view && firstPerson);
            } else if (en instanceof EntityArrow) {
                arrow((EntityArrow) en);
            } else if (en instanceof EntityFishHook) {
                hook((EntityFishHook) en);
            }
        }
    }

    private static void living(EntityLivingBase e, boolean fp) {
        if (ArcaneConfig.heldParticles && (!fp || ArcaneConfig.firstPersonParticles)) {
            for (int h = 0; h < 2; h++) {
                ItemStack s = h == 0 ? e.getHeldItemMainhand() : e.getHeldItemOffhand();
                if (s.isEmpty()) continue;
                Vec3d p = handPos(e, h == 0, fp);
                stackAura(s, p.x, p.y, p.z, fp ? 0.14 : 0.2, fp ? 0.45f : 0.75f, fp ? 0.6f : 1f);
            }
        }
        if (ArcaneConfig.armorParticles) {
            for (EntityEquipmentSlot slot : ARMOR) {
                if (fp && (slot == EntityEquipmentSlot.HEAD || slot == EntityEquipmentSlot.CHEST)) continue;
                ItemStack s = e.getItemStackFromSlot(slot);
                AuraStyle[] st = StyleRegistry.stylesOf(s);
                if (st.length == 0) continue;
                double lo, hi;
                switch (slot) {
                    case HEAD: lo = 0.78; hi = 1.02; break;
                    case CHEST: lo = 0.42; hi = 0.8; break;
                    case LEGS: lo = 0.18; hi = 0.52; break;
                    default: lo = 0.0; hi = 0.14; break;
                }
                for (AuraStyle a : st) {
                    if (RNG.nextFloat() >= 0.13f * a.rate * density / (float) Math.sqrt(st.length)) continue;
                    double ang = RNG.nextDouble() * Math.PI * 2, rad = e.width * 0.62;
                    double y = e.posY + e.height * (lo + RNG.nextDouble() * (hi - lo));
                    puff(a, e.posX + Math.cos(ang) * rad, y, e.posZ + Math.sin(ang) * rad, 0.04, 0.7f, false);
                }
            }
        }
        // live swing sparks at the blade tip
        if (ArcaneConfig.swingTrails && e.isSwingInProgress) {
            AuraStyle[] st = StyleRegistry.stylesOf(e.getHeldItemMainhand());
            if (st.length > 0) {
                Vec3d tip = swingPoint(e, 1f, e.getSwingProgress(1f), 1.25);
                if (tip != null) for (int k = 0; k < 2; k++) puff(st[RNG.nextInt(st.length)], tip.x, tip.y, tip.z, 0.12, 0.6f, false);
            }
        }
        // bow being drawn: energy gathers at the bow
        if (ArcaneConfig.bowCharge && e.isHandActive() && e.getActiveItemStack().getItem() instanceof ItemBow) {
            AuraStyle[] st = StyleRegistry.stylesOf(e.getActiveItemStack());
            if (st.length > 0) {
                Vec3d c = handPos(e, e.getActiveHand() == net.minecraft.util.EnumHand.MAIN_HAND, fp);
                float charge = Math.min(1f, e.getItemInUseMaxCount() / 20f);
                for (int k = 0; k < 1 + (int) (charge * 2 * density); k++) {
                    AuraStyle s = st[RNG.nextInt(st.length)];
                    double ox = rs(0.7), oy = rs(0.7), oz = rs(0.7);
                    emit(s.kind, RNG.nextBoolean() ? s.color : s.color2, c.x + ox, c.y + oy, c.z + oz, -ox / 7, -oy / 7 - s.kind.rise, -oz / 7, fp ? 0.45f : 0.7f, 0.9f, false);
                }
            }
        }
    }

    private static void arrow(EntityArrow a) {
        if (!ArcaneConfig.arrowTrails || !(a.shootingEntity instanceof EntityLivingBase)) return;
        double v2 = a.motionX * a.motionX + a.motionY * a.motionY + a.motionZ * a.motionZ;
        if (v2 < 0.04 || a.ticksExisted > 200) return; // stuck or old
        EntityLivingBase shooter = (EntityLivingBase) a.shootingEntity;
        ItemStack bow = shooter.getHeldItemMainhand().getItem() instanceof ItemBow ? shooter.getHeldItemMainhand() : shooter.getHeldItemOffhand();
        AuraStyle[] st = StyleRegistry.stylesOf(bow);
        if (st.length == 0) return;
        for (int k = 0; k < 3; k++) {
            double f = RNG.nextDouble();
            AuraStyle s = st[RNG.nextInt(st.length)];
            puff(s, a.prevPosX + (a.posX - a.prevPosX) * f, a.prevPosY + (a.posY - a.prevPosY) * f, a.prevPosZ + (a.posZ - a.prevPosZ) * f, 0.05, 0.6f, false);
        }
    }

    private static void hook(EntityFishHook h) {
        if (!ArcaneConfig.fishingEffects || h.getAngler() == null) return;
        ItemStack rod = h.getAngler().getHeldItemMainhand().getItem() instanceof ItemFishingRod ? h.getAngler().getHeldItemMainhand() : h.getAngler().getHeldItemOffhand();
        stackAura(rod, h.posX, h.posY + 0.15, h.posZ, 0.25, 0.6f, 1.2f);
    }

    /** Where a hand is in the world (first person: in front of the camera, matching the view model). */
    static Vec3d handPos(EntityLivingBase e, boolean main, boolean fp) {
        EnumHandSide side = main ? e.getPrimaryHand() : e.getPrimaryHand().opposite();
        double s = side == EnumHandSide.RIGHT ? 1 : -1;
        if (fp) {
            Vec3d eye = e.getPositionEyes(1f), look = e.getLook(1f);
            Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
            if (right.lengthSquared() < 1e-4) right = new Vec3d(1, 0, 0);
            right = right.normalize();
            Vec3d up = right.crossProduct(look);
            return eye.add(look.scale(0.8)).add(right.scale(s * 0.42)).add(up.scale(-0.36));
        }
        double yaw = Math.toRadians(e.renderYawOffset);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double y = e.posY + e.height * (e.isSneaking() ? 0.36 : 0.42);
        return new Vec3d(e.posX + rx * s * e.width * 0.62 + fx * 0.22, y, e.posZ + rz * s * e.width * 0.62 + fz * 0.22);
    }

    /** A point on the swing arc of an entity's main-hand weapon at swing progress p, at the given radius. */
    static Vec3d swingPoint(EntityLivingBase e, float pt, float p, double radius) {
        double s = e.getPrimaryHand() == EnumHandSide.RIGHT ? 1 : -1;
        float yawDeg = e.prevRotationYawHead + (e.rotationYawHead - e.prevRotationYawHead) * pt;
        float pitchDeg = e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * pt;
        double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(pitchDeg);
        Vec3d f = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d r = f.crossProduct(new Vec3d(0, 1, 0));
        if (r.lengthSquared() < 1e-4) return null;
        r = r.normalize();
        Vec3d u = r.crossProduct(f);
        double tilt = Math.toRadians(28);
        Vec3d axis = r.scale(s * Math.cos(tilt)).add(u.scale(Math.sin(tilt)));
        double ease = 1 - (1 - p) * (1 - p);
        double th = Math.toRadians(85 - 170 * ease);
        Vec3d eye = e.getPositionEyes(pt);
        Vec3d pivot = eye.add(u.scale(-0.25)).add(r.scale(s * 0.1));
        return pivot.add(f.scale(Math.cos(th) * radius)).add(axis.scale(Math.sin(th) * radius));
    }

    // ------------------------------------------------------------------ swing ribbons

    @SubscribeEvent
    public void onRenderLast(RenderWorldLastEvent e) {
        if (!ArcaneConfig.swingTrails || ArcaneConfig.intensity <= 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.getRenderViewEntity() == null) return;
        float pt = e.getPartialTicks();
        double cx = mc.getRenderManager().viewerPosX, cy = mc.getRenderManager().viewerPosY, cz = mc.getRenderManager().viewerPosZ;
        double r2 = ArcaneConfig.effectRange * (double) ArcaneConfig.effectRange;
        boolean started = false;
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder bb = tes.getBuffer();
        List<Entity> list = mc.world.loadedEntityList;
        for (int i = 0; i < list.size(); i++) {
            Entity en = list.get(i);
            if (!(en instanceof EntityLivingBase)) continue;
            EntityLivingBase le = (EntityLivingBase) en;
            if (!le.isSwingInProgress || le.getDistanceSq(mc.getRenderViewEntity()) > r2) continue;
            AuraStyle[] st = StyleRegistry.stylesOf(le.getHeldItemMainhand());
            if (st.length == 0) continue;
            float p = le.getSwingProgress(pt);
            if (p <= 0.01f) continue;
            if (!started) {
                started = true;
                mc.entityRenderer.disableLightmap();
                GlStateManager.disableTexture2D();
                GlStateManager.disableLighting();
                GlStateManager.enableBlend();
                GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
                GlStateManager.disableCull();
                GlStateManager.depthMask(false);
                GlStateManager.shadeModel(GL11.GL_SMOOTH);
                GlStateManager.disableAlpha();
            }
            float t = ItemOutline.time();
            int ci = ItemOutline.cycleColor(st, false, t), co = ItemOutline.cycleColor(st, true, t);
            boolean wide = false;
            for (AuraStyle s : st) if (s.kind == FxKind.WIND) wide = true;
            double inner = wide ? 0.35 : 0.55, outer = wide ? 1.65 : 1.45;
            float fade = p > 0.75f ? (1f - p) / 0.25f : 1f;
            float amax = (float) Math.min(1.0, 0.75 * ArcaneConfig.intensity) * fade;
            int seg = 16;
            float tail = Math.max(0f, p - 0.45f);
            bb.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int k = 0; k <= seg; k++) {
                float q = tail + (p - tail) * k / seg;
                float a = amax * (float) Math.pow(k / (float) seg, 1.6);
                Vec3d o = swingPoint(le, pt, q, outer), n = swingPoint(le, pt, q, inner);
                if (o == null || n == null) break;
                bb.pos(o.x - cx, o.y - cy, o.z - cz).color(((co >> 16) & 255) / 255f, ((co >> 8) & 255) / 255f, (co & 255) / 255f, a).endVertex();
                bb.pos(n.x - cx, n.y - cy, n.z - cz).color(((ci >> 16) & 255) / 255f, ((ci >> 8) & 255) / 255f, (ci & 255) / 255f, a * 0.15f).endVertex();
            }
            tes.draw();
            // bright leading edge
            bb.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int k = 0; k <= seg; k++) {
                float q = tail + (p - tail) * k / seg;
                float a = amax * (float) Math.pow(k / (float) seg, 2.2);
                Vec3d o = swingPoint(le, pt, q, outer + 0.04), n = swingPoint(le, pt, q, outer - 0.12);
                if (o == null || n == null) break;
                bb.pos(o.x - cx, o.y - cy, o.z - cz).color(1f, 1f, 1f, a * 0.2f).endVertex();
                bb.pos(n.x - cx, n.y - cy, n.z - cz).color(((ci >> 16) & 255) / 255f, ((ci >> 8) & 255) / 255f, (ci & 255) / 255f, a).endVertex();
            }
            tes.draw();
        }
        if (started) {
            GlStateManager.enableAlpha();
            GlStateManager.shadeModel(GL11.GL_FLAT);
            GlStateManager.depthMask(true);
            GlStateManager.enableCull();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
            GlStateManager.enableTexture2D();
            mc.entityRenderer.enableLightmap();
        }
    }

    // ------------------------------------------------------------------ hit bursts

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (!ArcaneConfig.hitImpacts || ArcaneConfig.intensity <= 0 || !e.getEntityPlayer().world.isRemote) return;
        AuraStyle[] st = StyleRegistry.stylesOf(e.getEntityPlayer().getHeldItemMainhand());
        if (st.length == 0) return;
        Entity t = e.getTarget();
        double x = t.posX, y = t.posY + t.height * 0.6, z = t.posZ;
        float dens = (float) Math.min(2.0, ArcaneConfig.intensity);
        for (AuraStyle s : st) {
            int n = (int) (10 * dens * s.rate / Math.sqrt(st.length)) + 2;
            for (int k = 0; k < n; k++) {
                double vx = rs(0.18), vy = rs(0.14) + 0.04, vz = rs(0.18);
                if (s.kind == FxKind.HOLY) { vx *= 0.3; vz *= 0.3; vy = 0.08 + RNG.nextDouble() * 0.12; }
                if (s.kind == FxKind.FLAME) vy += 0.05;
                emit(s.kind, RNG.nextFloat() < 0.6f ? s.color : s.color2, x + rs(0.25), y + rs(0.3), z + rs(0.25), vx, vy, vz, 0.9f, 1f, true);
            }
            if (s.kind == FxKind.WIND || s.kind == FxKind.SPARKLE)
                emit(FxKind.RING, s.color2, x, y, z, 0, 0, 0, 2.2f, 0.7f, true);
        }
        emit(FxKind.RING, st[0].color, x, y, z, 0, 0, 0, 1.6f, 0.9f, true);
        emit(FxKind.GLOW, st[0].color, x, y, z, 0, 0, 0, 2.5f, 0.5f, true);
    }
}
