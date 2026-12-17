package com.crunkazcanbe.arcaneauras.mixin;

import com.crunkazcanbe.arcaneauras.client.ItemOutline;
import net.minecraft.client.renderer.RenderItem;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hooks every item-model draw: remembers where the item is drawn (hand/frame/GUI) and draws the outline first. */
@Mixin(RenderItem.class)
public abstract class MixinRenderItem {
    @Shadow public float zLevel;

    @Inject(method = "renderItemModel", at = @At("HEAD"))
    private void arcaneauras$ctxStart(ItemStack stack, IBakedModel model, ItemCameraTransforms.TransformType transform, boolean leftHanded, CallbackInfo ci) {
        ItemOutline.pushContext(transform);
    }

    @Inject(method = "renderItemModel", at = @At("RETURN"))
    private void arcaneauras$ctxEnd(ItemStack stack, IBakedModel model, ItemCameraTransforms.TransformType transform, boolean leftHanded, CallbackInfo ci) {
        ItemOutline.popContext();
    }

    @Inject(method = "renderItemModelIntoGUI", at = @At("HEAD"))
    private void arcaneauras$guiStart(ItemStack stack, int x, int y, IBakedModel model, CallbackInfo ci) {
        ItemOutline.pushContext(ItemCameraTransforms.TransformType.GUI);
        ItemOutline.drawGuiHalo(stack, x, y, this.zLevel);
    }

    @Inject(method = "renderItemModelIntoGUI", at = @At("RETURN"))
    private void arcaneauras$guiEnd(ItemStack stack, int x, int y, IBakedModel model, CallbackInfo ci) {
        ItemOutline.popContext();
    }

    @Inject(method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/renderer/block/model/IBakedModel;)V", at = @At("HEAD"))
    private void arcaneauras$outline(ItemStack stack, IBakedModel model, CallbackInfo ci) {
        if (!stack.isEmpty() && !model.isBuiltInRenderer()) ItemOutline.render(stack, model);
    }
}
