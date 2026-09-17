package me.steven.indrev.mixin.client;

import me.steven.indrev.blockentities.GlobalStateController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class MixinBuiltChunk {
    @Shadow public abstract BlockPos getRenderOrigin();

    @Inject(method = "compileSync", at = @At("INVOKE"))
    private void indrev_removeBuiltChunk(CallbackInfo ci) {
        BlockPos origin = getRenderOrigin();
        long chunkPos = new ChunkPos(origin.getX() >> 4, origin.getZ() >> 4).pack();
        Minecraft.getInstance().execute(() -> GlobalStateController.INSTANCE.getChunksToUpdate().remove(chunkPos));
    }
}
