package com.reggarf.mods.orevision.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import com.reggarf.mods.orevision.config.ModSettings;
import com.reggarf.mods.orevision.config.OreVisionConfig;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies OreVision's configurable brightness / fullbright boost directly to the final
 * 16x16 lightmap pixels right before upload. Injecting here avoids conflicts with mods
 * that redirect {@code Options.gamma()} and works identically under Vanilla and Sodium.
 */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {

    @Shadow
    @Final
    private NativeImage lightPixels;

    @Inject(
            method = "updateLightTexture",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"
            )
    )
    private void orevision$applyBrightnessBoost(float partialTicks, CallbackInfo ci) {
        if (OreVisionConfig.isKilled()) {
            return;
        }
        ModSettings s = OreVisionConfig.settings();
        if (!s.brightnessEnabled || s.brightnessLevel <= 0.001f || this.lightPixels == null) {
            return;
        }

        float boost = Math.max(0.0f, Math.min(1.0f, s.brightnessLevel));
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                // NativeImage RGBA pixels are stored in little-endian ABGR order.
                int abgr = this.lightPixels.getPixelRGBA(x, y);
                int a = (abgr >>> 24) & 0xFF;
                int b = (abgr >> 16) & 0xFF;
                int g = (abgr >> 8) & 0xFF;
                int r = abgr & 0xFF;

                r = Math.min(255, r + Math.round((255 - r) * boost));
                g = Math.min(255, g + Math.round((255 - g) * boost));
                b = Math.min(255, b + Math.round((255 - b) * boost));

                this.lightPixels.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
            }
        }
    }
}
