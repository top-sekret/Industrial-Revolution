package me.steven.indrev.mixin.client;

import me.steven.indrev.blockentities.GlobalStateController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkRenderDispatcher.RenderChunk.class)
public abstract class MixinBuiltChunk {
    @Shadow public abstract BlockPos getOrigin();

    @Inject(method = "compileSync", at = @At("INVOKE"))
    private void indrev_removeBuiltChunk(CallbackInfo ci) {
        long chunkPos = ChunkPos.asLong(getOrigin().getX() >> 4, getOrigin().getZ() >> 4);
        Minecraft.getInstance().execute(() -> GlobalStateController.INSTANCE.getChunksToUpdate().remove(chunkPos));
    }
}
