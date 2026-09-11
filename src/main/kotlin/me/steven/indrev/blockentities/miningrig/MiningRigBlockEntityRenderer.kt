package me.steven.indrev.blockentities.miningrig

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.block.model.ItemTransforms
import net.minecraft.world.item.ItemDisplayContext
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.core.Direction
import com.mojang.math.Axis

class MiningRigBlockEntityRenderer : BlockEntityRenderer<MiningRigBlockEntity> {
    override fun render(
        entity: MiningRigBlockEntity?,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource?,
        light: Int,
        overlay: Int
    ) {
        if (entity == null || !entity.workingState) return
        matrices?.run {
            pushPose()
            val direction = entity.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING)
            when (direction) {
                Direction.NORTH -> translate(0.34, 0.6, -0.01)
                Direction.SOUTH -> translate(0.66, 0.6, 1.01)
                Direction.WEST -> translate(-0.01, 0.6, 0.66)
                Direction.EAST -> translate(1.01, 0.6, 0.34)
                else -> {
                    popPose()
                    return
                }
            }
            mulPose(Axis.YN.rotationDegrees(direction.toYRot()))
            scale(0.3f, 0.3f, 0.01f)
            Minecraft.getInstance().itemRenderer.renderStatic(entity.lastMinedItem, ItemDisplayContext.GUI, 15728880, overlay, this, vertexConsumers, entity.level, 0)
            popPose()
        }
    }
}