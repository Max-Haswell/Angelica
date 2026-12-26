package com.gtnewhorizons.angelica.mixins.early.celeritas.terrain;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.client.renderer.TessellatorManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizons.angelica.rendering.RenderThreadContext;
import com.gtnewhorizons.angelica.rendering.WorkerWorldAccess;
import com.gtnewhorizons.angelica.rendering.celeritas.world.WorldSlice;

@Mixin(World.class)
public abstract class MixinWorld_WorkerMutationGuard {

    @Inject(method = "setTileEntity", at = @At("HEAD"), cancellable = true)
    private void angelica$blockWorkerSetTileEntity(int x, int y, int z, TileEntity tileEntity, CallbackInfo ci) {
        final WorldSlice slice = RenderThreadContext.workerSlice();
        if (slice != null) {
            WorkerWorldAccess.blockedWrite("setTileEntity", x, y, z, slice.getRenderingBlock());
            ci.cancel();
        } else if (!TessellatorManager.isOnMainThread()) {
            // Worker meshing without a bound slice (ChunkCache fallback over the real
            // world): mutating the world here would fire neighbor notifications on a
            // worker thread, which mod code (e.g. EnderIO conduit bundles) recurses
            // on until StackOverflow (#1960). Meshing must stay read-only.
            WorkerWorldAccess.blockedWrite("setTileEntity", x, y, z, null);
            ci.cancel();
        }
    }
}
