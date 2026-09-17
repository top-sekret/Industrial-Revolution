package me.steven.indrev.components.multiblock

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.block.MovingBlockRenderState
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.core.Vec3i
import net.minecraft.world.phys.Vec3

class MultiblockRenderState : BlockEntityRenderState() {
        var ghosts: List<Pair<Vec3i, MovingBlockRenderState>> = emptyList()
    }

class MultiblockBlockEntityRenderer<T : BlockEntity>(val provider: (T) -> MultiBlockComponent) : BlockEntityRenderer<T, MultiblockRenderState> {

    override fun createRenderState(): MultiblockRenderState = MultiblockRenderState()

    override fun extractRenderState(
        entity: T,
        state: MultiblockRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        val multiblock = provider(entity)
        if (!multiblock.shouldRenderHologram) {
            state.ghosts = emptyList()
            return
        }
        val level = entity.level as? ClientLevel ?: run {
            state.ghosts = emptyList()
            return
        }
        val rotation = MultiblockMatcher.rotateBlock(entity.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING).opposite)
        val def = multiblock.getSelectedMatcher(level, entity.blockPos, entity.blockState).definition
        state.ghosts = def.holder.variants.values.toList()[multiblock.variant % def.holder.variants.size]
            .mapNotNull { (offset, filter) ->
                val rotated = offset.rotate(rotation)
                val ghostPos = entity.blockPos.subtract(rotated)
                if (!level.getBlockState(ghostPos).canBeReplaced()) return@mapNotNull null
                val display = filter.display.rotate(rotation.getRotated(Rotation.CLOCKWISE_180))
                rotated to createMovingBlock(ghostPos, display, level)
            }
    }

    override fun submit(state: MultiblockRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        for ((offset, ghost) in state.ghosts) {
            poseStack.pushPose()
            poseStack.translate(-offset.getX() + 0.25, -offset.getY() + 0.25, -offset.getZ() + 0.25)
            poseStack.scale(0.5f, 0.5f, 0.5f)
            collector.submitMovingBlock(poseStack, ghost, 15728880)
            poseStack.popPose()
        }
    }

    override fun shouldRenderOffScreen(): Boolean = true

    private fun createMovingBlock(pos: BlockPos, blockState: BlockState, level: ClientLevel): MovingBlockRenderState {
        val movingBlock = MovingBlockRenderState()
        movingBlock.randomSeedPos = pos
        movingBlock.blockPos = pos
        movingBlock.blockState = blockState
        movingBlock.biome = level.getBiome(pos)
        movingBlock.cardinalLighting = level.cardinalLighting()
        movingBlock.lightEngine = level.lightEngine
        return movingBlock
    }
}
