package me.steven.indrev.components.multiblock

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.level.block.Rotation

class MultiblockBlockEntityRenderer<T : BlockEntity>(val provider: (T) -> MultiBlockComponent) : BlockEntityRenderer<T> {
    override fun render(
        entity: T,
        tickDelta: Float,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        val multiblock = provider(entity)
        if (!multiblock.shouldRenderHologram) return
        val rotation = MultiblockMatcher.rotateBlock(entity.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING).opposite)
        val def = multiblock.getSelectedMatcher(entity.level!!, entity.blockPos, entity.blockState).definition
        def.holder.variants.values.toList()[multiblock.variant % def.holder.variants.size].forEach { (offset, state) ->
            matrices.pushPose()
            val rotated = offset.rotate(rotation)
            val blockPos = entity.blockPos.subtract(rotated)
            val blockState = entity.level!!.getBlockState(blockPos)
            if (blockState.canBeReplaced()) {
                matrices.translate(-rotated.x.toDouble() + 0.25, -rotated.y.toDouble() + 0.25, -rotated.z.toDouble() + 0.25)
                matrices.scale(0.5f, 0.5f, 0.5f)
                Minecraft.getInstance().blockRenderer
                    .renderSingleBlock(state.display.rotate(rotation.getRotated(Rotation.CLOCKWISE_180)), matrices, vertexConsumers, 15728880, overlay)
            }
            matrices.popPose()
        }
    }

    override fun shouldRenderOffScreen(blockEntity: T): Boolean = true
}