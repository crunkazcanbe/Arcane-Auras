package com.crunkazcanbe.arcaneauras.mixin;

import com.crunkazcanbe.arcaneauras.client.ArmorOutline;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures the armor model being drawn (vanilla or a mod's custom model) and adds the glowing silhouette after it. */
@Mixin(LayerArmorBase.class)
public abstract class MixinLayerArmorBase {
    @ModifyArg(method = "renderArmorLayer", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/LayerArmorBase;setModelSlotVisible(Lnet/minecraft/client/model/ModelBase;Lnet/minecraft/inventory/EntityEquipmentSlot;)V"))
    private ModelBase arcaneauras$grabModel(ModelBase model) {
        ArmorOutline.pending = model;
        return model;
    }

    @Inject(method = "renderArmorLayer", at = @At("TAIL"))
    private void arcaneauras$outline(EntityLivingBase e, float limbSwing, float limbSwingAmount, float partialTicks, float age,
                                     float yaw, float pitch, float scale, EntityEquipmentSlot slot, CallbackInfo ci) {
        ArmorOutline.render(e, slot, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
    }
}
