package me.steven.indrev.blockentities.storage

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.block.model.ItemTransforms
import net.minecraft.world.item.ItemDisplayContext
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.core.Direction
import com.mojang.math.Axis
import kotlin.math.abs
import kotlin.math.sin

class ChargePadBlockEntityRenderer : BlockEntityRenderer<ChargePadBlockEntity> {
    override fun render(
        entity: ChargePadBlockEntity?,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource?,
        light: Int,
        overlay: Int
    ) {
        val inventory = entity?.inventoryComponent?.inventory
        val stack = inventory?.getItem(0)
        if (stack?.isEmpty == false) {
            val facing = entity.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING).getClockWise()
            var x = abs(facing.stepX.toFloat()) * 0.5
            var z = abs(facing.stepZ.toFloat()) * 0.5
            if (facing.stepX == -1)
                z = x
            else if (facing.stepZ == 1) x = z
            when (facing.axis) {
                Direction.Axis.X -> z += 0.2
                Direction.Axis.Z -> x += 0.2
                else -> return
            }
            matrices?.run {
                pushPose()
                val time = entity.level?.gameTime ?: 1
                val offset = sin((time + tickDelta) / 16.0) / 32.0
                translate(x, 1.1 + offset, z)
                mulPose(Axis.YP.rotationDegrees((time + tickDelta) * 4))
                scale(0.5f, 0.5f, 0.5f)
                val lightAbove = LevelRenderer.getLightColor(entity.level, entity.blockPos.above())
                Minecraft.getInstance().itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, lightAbove, overlay, this, vertexConsumers, entity.level, 0)
                popPose()
            }
        }
    }
}