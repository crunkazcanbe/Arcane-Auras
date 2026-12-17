package com.crunkazcanbe.arcaneauras.client;

import com.crunkazcanbe.arcaneauras.ArcaneConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import org.lwjgl.opengl.GL11;

/**
 * Glowing silhouette lines around enchanted armor pieces: the armor model is drawn again as wide lines with
 * front faces culled, so only the edges that stick out past the real armor stay visible (classic toon outline).
 */
public final class ArmorOutline {
    private ArmorOutline() {}

    /** Set by the LayerArmorBase mixin to the model it is about to draw; consumed at the end of that layer. */
    public static ModelBase pending;

    public static void render(EntityLivingBase e, EntityEquipmentSlot slot, float limbSwing, float limbSwingAmount,
                              float age, float yaw, float pitch, float scale) {
        ModelBase model = pending;
        pending = null;
        if (model == null || !ArcaneConfig.armorOutline || ArcaneConfig.intensity <= 0) return;
        AuraStyle[] st = StyleRegistry.stylesOf(e.getItemStackFromSlot(slot));
        if (st.length == 0) return;
        if (e.isInvisible() || ItemOutline.shaderActive()) return;

        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        double dist = view == null ? 8 : Math.max(1.0, view.getDistance(e));
        float width = (float) Math.max(1.0, Math.min(ArcaneConfig.armorOutlineWidth, ArcaneConfig.armorOutlineWidth * 6.0 / dist));
        float t = ItemOutline.time();
        int c = ItemOutline.cycleColor(st, false, t + slot.ordinal() * 0.4f);
        float a = (float) Math.min(1.0, (0.55 + 0.25 * Math.sin(t * 2.6 + slot.ordinal())) * Math.min(1.3, ArcaneConfig.intensity) * ArcaneConfig.outlineOpacity);

        float plx = OpenGlHelper.lastBrightnessX, ply = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_POLYGON_BIT
                | GL11.GL_LINE_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glCullFace(GL11.GL_FRONT);
        GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_LINE);
        GL11.glLineWidth(width);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
        GL11.glColor4f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, a);
        model.render(e, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
        GL11.glPopAttrib();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, plx, ply);
    }
}
