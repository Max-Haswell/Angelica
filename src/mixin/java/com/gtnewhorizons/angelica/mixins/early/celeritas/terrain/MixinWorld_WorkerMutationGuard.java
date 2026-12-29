package com.gtnewhorizons.angelica.mixins.early.celeritas.terrain;

import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizons.angelica.rendering.RenderThreadContext;
import com.gtnewhorizons.angelica.rendering.WorkerWorldAccess;
import com.gtnewhorizons.angelica.rendering.celeritas.world.WorldSlice;

@Mixin(World.class)
public abstract class MixinWorld_WorkerMutationGuard {

    @Shadow public boolean isRemote;

    @Inject(method = "setTileEntity", at = @At("HEAD"), cancellable = true)
    private void angelica$blockWorkerSetTileEntity(int x, int y, int z, TileEntity tileEntity, CallbackInfo ci) {
        // Only the client world is ever touched off-thread by meshing; the integrated
        // server must always be able to register tile entities, otherwise container
        // blocks get no server-side tile entity: chest/beacon/furnace GUIs never open
        // and S35 description packets are never sent.
        // Do NOT fall back to TessellatorManager.isOnMainThread() as a worker test:
        // its "main" thread is whoever first touched the class (in singleplayer often
        // the integrated server thread), which made it block world mutations on the
        // other side entirely.
        if (!this.isRemote) return;

        final WorldSlice slice = RenderThreadContext.workerSlice();
        // isCallingFromMinecraftThread() (func_152345_ab) is not mapped in the MCP set
        // this build uses, so it is only reachable under its SRG name.
        if (slice == null && Minecraft.getMinecraft().func_152345_ab()) return;

        WorkerWorldAccess.blockedWrite("setTileEntity", x, y, z, slice == null ? null : slice.getRenderingBlock());
        ci.cancel();
    }
}
