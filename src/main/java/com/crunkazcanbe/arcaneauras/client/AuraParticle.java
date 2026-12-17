package com.crunkazcanbe.arcaneauras.client;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/** One full-bright, tinted particle of a {@link FxKind}. Uses sprites stitched into the block atlas (vanilla layer 1). */
public class AuraParticle extends Particle {
    private final FxKind kind;
    private final float baseScale, baseAlpha, phase;
    private final int frame0;

    public AuraParticle(World w, double x, double y, double z, double vx, double vy, double vz,
                        FxKind kind, int rgb, float sizeMul, float alpha) {
        super(w, x, y, z, 0, 0, 0);
        this.kind = kind;
        this.motionX = vx; this.motionY = vy + kind.rise; this.motionZ = vz;
        this.particleGravity = kind.gravity / 0.04f;
        this.particleMaxAge = (int) (kind.life * (0.75f + rand.nextFloat() * 0.5f));
        this.baseScale = kind.size * 10f * sizeMul * (0.8f + rand.nextFloat() * 0.4f);
        this.particleScale = baseScale;
        this.baseAlpha = alpha;
        this.particleAlpha = alpha;
        this.phase = rand.nextFloat() * 6.283f;
        this.canCollide = false;
        setRBGColorF(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f);
        int n = kind.sprites.length;
        frame0 = n == 0 || kind.animate ? 0 : rand.nextInt(n);
        if (n > 0) setParticleTexture(kind.sprites[frame0]);
        if (kind == FxKind.SPEED || kind == FxKind.WIND || kind == FxKind.RING) this.particleAngle = 0;
        else this.particleAngle = rand.nextFloat() * 0.6f - 0.3f;
        this.prevParticleAngle = this.particleAngle;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX; prevPosY = posY; prevPosZ = posZ;
        prevParticleAngle = particleAngle;
        if (particleAge++ >= particleMaxAge) { setExpired(); return; }
        float t = particleAge / (float) particleMaxAge;
        motionY -= 0.04 * particleGravity;
        if (kind.wobble > 0) {
            motionX += MathHelper.sin(phase + particleAge * 0.45f) * kind.wobble * 0.25;
            motionZ += MathHelper.cos(phase + particleAge * 0.45f) * kind.wobble * 0.25;
        }
        move(motionX, motionY, motionZ);
        motionX *= 0.9; motionY *= 0.94; motionZ *= 0.9;
        if (kind == FxKind.FROST || kind == FxKind.FEATHER) particleAngle += 0.08f;
        // fade in fast, out slow; rings grow, the rest shrink a little
        float fade = t < 0.15f ? t / 0.15f : 1f - (t - 0.15f) / 0.85f;
        particleAlpha = baseAlpha * fade;
        if (kind.flicker) particleAlpha *= 0.55f + 0.45f * MathHelper.abs(MathHelper.sin(phase + particleAge * 1.3f));
        particleScale = kind == FxKind.RING ? baseScale * (0.3f + 1.7f * t) : baseScale * (1f - 0.45f * t);
        if (kind.animate && kind.sprites.length > 1) setParticleTexture(kind.sprites[(frame0 + particleAge / 3) % kind.sprites.length]);
    }

    @Override
    public void renderParticle(BufferBuilder buffer, Entity entity, float partialTicks, float rx, float rz, float ryz, float rxy, float rxz) {
        if (particleAlpha <= 0.01f) return;
        super.renderParticle(buffer, entity, partialTicks, rx, rz, ryz, rxy, rxz);
    }

    @Override
    public int getFXLayer() { return 1; }

    @Override
    public int getBrightnessForRender(float partialTick) { return 0xF000F0; }

    @Override
    public boolean shouldDisableDepth() { return false; }
}
