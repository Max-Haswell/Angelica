package com.gtnewhorizons.angelica.mixins.early.notfine.toggle;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import jss.notfine.core.Settings;
import jss.notfine.core.SettingsManager;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.lib.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityRenderer.class)
abstract public class MixinEntityRenderer {

    @Redirect(
        method = "renderWorld(FJ)V",
        at = @At(
            value = "FIELD",
             target = "Lnet/minecraft/client/settings/GameSettings;fancyGraphics:Z",
            opcode = Opcodes.GETFIELD,
            ordinal = 0
        )
    )
    private boolean toggleWaterDetail(GameSettings settings) {
        return SettingsManager.waterDetail;
    }

    /**
     * @author Caedis
     * @reason Void fog toggle
     */
    @ModifyExpressionValue(
        method = "setupFog",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/WorldProvider;getWorldHasVoidParticles()Z"
        )
    )
    private boolean notFine$toggleVoidFog(boolean original) {
        return original && ((boolean) Settings.VOID_FOG.option.getStore());
    }

    // Water fog density (ordinal 8 = water-breathing branch, 9 = normal water):
    // with the WATER_FOG setting off, zero density disables underwater fog (#510).
    @ModifyArg(
        method = "setupFog",
        at = @At(
            value = "INVOKE",
            target = "Lorg/lwjgl/opengl/GL11;glFogf(IF)V",
            ordinal = 8,
            remap = false
        )
    )
    private float notFine$waterFogDensityBreathing(float value) {
        return (Boolean) Settings.WATER_FOG.option.getStore() ? value : 0.0F;
    }

    @ModifyArg(
        method = "setupFog",
        at = @At(
            value = "INVOKE",
            target = "Lorg/lwjgl/opengl/GL11;glFogf(IF)V",
            ordinal = 9,
            remap = false
        )
    )
    private float notFine$waterFogDensity(float value) {
        return (Boolean) Settings.WATER_FOG.option.getStore() ? value : 0.0F;
    }

    // Vanilla 1.7.10 EntityRenderer.setupFog glFogf call order (0-based):
    //   0-2: p == 999 debug branch             7: cloud fog density
    //   3-6: blindness fog                     8-9: water fog density (10: lava density)
    //  11-12: void fog (p < 0)                13-14: terrain fog (else branch)
    //  15-16: doesXZShowFog override
    // The terrain pair is ordinal 13 (GL_FOG_START) / 14 (GL_FOG_END, var6 = far plane).
    // These were 14/15, one off: the "near" hook was rewriting the fog END and the
    // "far" hook the doesXZShowFog START, so the near-distance slider and the void
    // fog toggle appeared to do nothing (upstream #665, #718).
    @ModifyArg(
        method = "setupFog",
        at = @At(
            value = "INVOKE",
            target = "Lorg/lwjgl/opengl/GL11;glFogf(IF)V",
            ordinal = 13,
            remap = false
        )
    )
    private float notFine$nearFogDistance(float value) {
        // Extremely high values cause issues, but 15 mebimeters out should be practically infinite
        if (!(Boolean) Settings.TERRAIN_FOG.option.getStore()) return 1024 * 1024 * 15;
        return farPlaneDistance * (int) Settings.FOG_NEAR_DISTANCE.option.getStore() * 0.01F - 1F;
    }

    @ModifyArg(
        method = "setupFog(IF)V",
        at = @At(
            value = "INVOKE",
            target = "Lorg/lwjgl/opengl/GL11;glFogf(IF)V",
            ordinal = 14,
            remap = false
        )
    )
    private float notFine$replaceFarFogDistance(float value) {
        if (!(Boolean) Settings.TERRAIN_FOG.option.getStore()) return 1024 * 1024 * 16;
        return value;
    }

    @Redirect(
        method = "updateRenderer()V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/EntityRenderer;updateTorchFlicker()V"
        )
    )
    private void notFine$toggleTorchFlicker(EntityRenderer instance) {
        if((boolean)Settings.MODE_LIGHT_FLICKER.option.getStore()) {
            updateTorchFlicker();
        } else {
            lightmapUpdateNeeded = true;
        }
    }

    @Shadow
    abstract void updateTorchFlicker();

    @Shadow
    private boolean lightmapUpdateNeeded;

    @Shadow
    private float farPlaneDistance;

}
