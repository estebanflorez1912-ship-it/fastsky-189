package com.fastsky.mixin;

import com.fastsky.FastSkyBootstrap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.world.WorldRenderer;
import net.minecraft.resource.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class SkyRenderMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "reload", at = @At("TAIL"))
    private void fastsky$onReload(CallbackInfo ci) {
        FastSkyBootstrap.reload(path -> {
            try {
                return this.minecraft.getResourceManager().getResource(new Identifier(path)).getInputStream();
            } catch (Exception e) {
                return null;
            }
        });
    }

    @Inject(method = "renderSky(FI)V", at = @At("HEAD"), cancellable = true)
    private void fastsky$renderFastSky(float tickDelta, int anaglyphFilter, CallbackInfo ci) {
        if (this.minecraft.world != null) {
            int timeOfDay = (int) (this.minecraft.world.getTimeOfDay() % 24000L);
            FastSkyBootstrap.draw(timeOfDay, tickDelta);
            ci.cancel();
        }
    }
}
