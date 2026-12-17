package com.crunkazcanbe.arcaneauras.client;

import com.crunkazcanbe.arcaneauras.ArcaneAuras;
import com.crunkazcanbe.arcaneauras.ArcaneConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.EnumFacing;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pixel outlines around enchanted item models, in every place an item model is drawn (hand, ground, frames,
 * armor stands, GUI). The model's silhouette is drawn 8 (or 16 for two-tone) extra times in a flat colour,
 * shifted by one item pixel, BEFORE the real item, without writing depth: the real item then covers
 * the middle and only a crisp ring stays visible. Flat colour keeps the texture's alpha via a texenv combiner.
 */
public final class ItemOutline {
    private ItemOutline() {}

    private static final ResourceLocation HALO = new ResourceLocation(ArcaneAuras.MODID, "textures/gui/halo.png");
    private static final float[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final float[] DY = {0, 0, 1, -1, 1, -1, 1, -1};
    private static final float[] DZ0 = new float[8];
    private static final float[] AX = {1, -1, 0, 0, 0, 0}, AY = {0, 0, 1, -1, 0, 0}, AZ = {0, 0, 0, 0, 1, -1};
    private static final TransformType[] CTX = new TransformType[16];
    private static int depth;


    // ---- render context (which kind of place is the item being drawn in) ----
    public static void pushContext(TransformType t) { if (depth < CTX.length) CTX[depth] = t; depth++; }
    public static void popContext() { if (depth > 0) depth--; }
    private static TransformType current() { return depth == 0 || depth > CTX.length ? null : CTX[depth - 1]; }

    private static boolean contextEnabled(TransformType t) {
        if (t == null || t == TransformType.GROUND) return ArcaneConfig.outlineGround; // RenderEntityItem draws without a context
        switch (t) {
            case GUI: return ArcaneConfig.outlineGui;
            case FIXED: return ArcaneConfig.outlineFrames;
            default: return ArcaneConfig.outlineHeld;
        }
    }

    /**
     * True when a shader program is bound (shader-pack pipelines such as AUSM/OptiFine): those ignore the
     * fixed-function combiner the outline needs, so outlines are skipped there (particles/trails still work).
     */
    public static boolean shaderActive() {
        return !ArcaneConfig.outlinesUnderShaders && GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) != 0;
    }

    public static float time() { return (Minecraft.getSystemTime() % 3_600_000L) / 1000f; }

    /** Main colour (or accent when outer) cycling smoothly through every enchantment on the stack. */
    public static int cycleColor(AuraStyle[] st, boolean accent, float t) {
        if (st.length == 1) return accent ? st[0].color2 : st[0].color;
        float pos = t / 1.6f;
        int i = (int) Math.floor(pos) % st.length;
        float f = pos - (float) Math.floor(pos);
        f = f < 0.7f ? 0f : (f - 0.7f) / 0.3f; // hold, then cross-fade
        AuraStyle a = st[i], b = st[(i + 1) % st.length];
        return lerp(accent ? a.color2 : a.color, accent ? b.color2 : b.color, f);
    }

    static int lerp(int c1, int c2, float f) {
        int r = (int) (((c1 >> 16) & 255) * (1 - f) + ((c2 >> 16) & 255) * f);
        int g = (int) (((c1 >> 8) & 255) * (1 - f) + ((c2 >> 8) & 255) * f);
        int b = (int) ((c1 & 255) * (1 - f) + (c2 & 255) * f);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Draws the outline for one item model (called by the RenderItem mixin right before the real model is drawn).
     * The model is cached as a display list of positions + UVs, so each ring pass is one glCallList.
     */
    public static void render(ItemStack stack, IBakedModel model) {
        if (ArcaneConfig.intensity <= 0 || ArcaneConfig.outlineOpacity <= 0) return;
        TransformType ctx = current();
        if (!contextEnabled(ctx)) return;
        AuraStyle[] st = StyleRegistry.stylesOf(stack);
        if (st.length == 0) return;
        if (shaderActive()) return;

        int rings = ArcaneConfig.doubleOutline ? 2 : 1;
        int list = listFor(model);
        // Offsets in model space (no glGet = no driver sync): flat item sprites shift in their own plane,
        // 3D (block-like) models shift along all three axes so the rim shows from any side.
        boolean flat = !model.isGui3d();
        float[] ox = flat ? DX : AX, oy = flat ? DY : AY, oz = flat ? DZ0 : AZ;
        float step = (float) ArcaneConfig.outlineWidth / 16f; // one item pixel
        GlStateManager.pushMatrix();
        GlStateManager.translate(-0.5F, -0.5F, -0.5F); // same space RenderItem#renderItem draws the model in

        float t = time();
        float pulse = 0.82f + 0.18f * (float) Math.sin(t * 3.1f);
        float op = (float) Math.min(1.0, ArcaneConfig.outlineOpacity * Math.min(1.25, 0.55 + 0.45 * ArcaneConfig.intensity)) * pulse;
        int inner = cycleColor(st, false, t);
        int outer = st.length > 1 ? cycleColor(st, false, t + 1.6f) : st[0].color2;

        // Raw GL inside push/pop attrib so GlStateManager's cache stays truthful afterwards.
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT
                | GL11.GL_LIGHTING_BIT | GL11.GL_CURRENT_BIT);
        float plx = OpenGlHelper.lastBrightnessX, ply = OpenGlHelper.lastBrightnessY;
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.05f);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            flatColorCombiner(true);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
            for (int ring = rings; ring >= 1; ring--) {
                int c = ring == 2 ? outer : inner;
                GL11.glColor4f(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, ring == 2 ? op * 0.6f : op);
                for (int d = 0; d < ox.length; d++) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(ox[d] * ring * step, oy[d] * ring * step, oz[d] * ring * step);
                    GL11.glCallList(list);
                    GlStateManager.popMatrix();
                }
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, plx, ply);
            flatColorCombiner(false);
            GL11.glPopAttrib();
            GlStateManager.popMatrix();
        }
    }

    // ---- display-list cache of item model silhouettes (positions + UVs only, colour comes from glColor) ----
    private static final Map<IBakedModel, Integer> LISTS = new IdentityHashMap<>();

    private static int listFor(IBakedModel model) {
        Integer id = LISTS.get(model);
        if (id != null) return id;
        if (LISTS.size() >= 768) clearCache(); // ponytail: dynamic per-stack models churn; wipe instead of LRU
        int list = GLAllocation.generateDisplayLists(1);
        GlStateManager.glNewList(list, GL11.GL_COMPILE);
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        for (EnumFacing f : EnumFacing.values()) addQuads(bb, model.getQuads(null, f, 0L));
        addQuads(bb, model.getQuads(null, null, 0L));
        Tessellator.getInstance().draw();
        GlStateManager.glEndList();
        LISTS.put(model, list);
        return list;
    }

    private static void addQuads(BufferBuilder bb, List<BakedQuad> quads) {
        for (BakedQuad q : quads) {
            VertexFormat fmt = q.getFormat();
            int posOff = -1;
            for (int i = 0; i < fmt.getElementCount(); i++)
                if (fmt.getElement(i).getUsage() == VertexFormatElement.EnumUsage.POSITION) { posOff = fmt.getOffset(i) / 4; break; }
            if (posOff < 0 || !fmt.hasUvOffset(0)) continue;
            int uvOff = fmt.getUvOffsetById(0) / 4, stride = fmt.getIntegerSize();
            int[] d = q.getVertexData();
            for (int v = 0; v < 4; v++) {
                int b = v * stride;
                bb.pos(Float.intBitsToFloat(d[b + posOff]), Float.intBitsToFloat(d[b + posOff + 1]), Float.intBitsToFloat(d[b + posOff + 2]))
                        .tex(Float.intBitsToFloat(d[b + uvOff]), Float.intBitsToFloat(d[b + uvOff + 1])).endVertex();
            }
        }
    }

    /** Called after the texture atlas is rebuilt (resource reload): UVs and models changed. */
    public static void clearCache() {
        for (int id : LISTS.values()) GLAllocation.deleteDisplayLists(id);
        LISTS.clear();
    }

    /** RGB = vertex colour, alpha = texture alpha * vertex alpha (keeps the sprite's cut-out shape). */
    private static void flatColorCombiner(boolean on) {
        if (on) {
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL13.GL_COMBINE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_RGB, GL11.GL_REPLACE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_RGB, GL13.GL_PRIMARY_COLOR);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_RGB, GL11.GL_SRC_COLOR);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_ALPHA, GL11.GL_MODULATE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_ALPHA, GL11.GL_TEXTURE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_ALPHA, GL11.GL_SRC_ALPHA);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE1_ALPHA, GL13.GL_PRIMARY_COLOR);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND1_ALPHA, GL11.GL_SRC_ALPHA);
        } else { // GL defaults, as vanilla expects them
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_RGB, GL11.GL_MODULATE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_RGB, GL11.GL_TEXTURE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_ALPHA, GL11.GL_TEXTURE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE1_ALPHA, GL13.GL_PREVIOUS);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        }
    }

    /** Soft pulsing halo behind an enchanted item in a GUI slot. Called before the item is drawn. */
    public static void drawGuiHalo(ItemStack stack, int x, int y, float zLevel) {
        if (!ArcaneConfig.guiHalo || ArcaneConfig.intensity <= 0) return;
        AuraStyle[] st = StyleRegistry.stylesOf(stack);
        if (st.length == 0) return;
        float t = time();
        int c = cycleColor(st, false, t);
        float a = (float) (0.30 + 0.12 * Math.sin(t * 2.4 + x * 0.05)) * (float) Math.min(1.5, ArcaneConfig.intensity);
        Minecraft.getMinecraft().getTextureManager().bindTexture(HALO);
        GlStateManager.disableLighting();
        GlStateManager.disableAlpha();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        GlStateManager.depthMask(false);
        float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
        float z = zLevel + 60f, s = 5f;
        Tessellator tes = Tessellator.getInstance();
        BufferBuilder bb = tes.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        bb.pos(x - s, y + 16 + s, z).tex(0, 1).color(r, g, b, a).endVertex();
        bb.pos(x + 16 + s, y + 16 + s, z).tex(1, 1).color(r, g, b, a).endVertex();
        bb.pos(x + 16 + s, y - s, z).tex(1, 0).color(r, g, b, a).endVertex();
        bb.pos(x - s, y - s, z).tex(0, 0).color(r, g, b, a).endVertex();
        tes.draw();
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableAlpha();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
