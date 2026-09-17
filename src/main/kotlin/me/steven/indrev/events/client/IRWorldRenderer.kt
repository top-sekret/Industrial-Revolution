package me.steven.indrev.events.client

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.blockentities.farms.AOEMachineBlockEntityRenderer
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.utils.isItem
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.LongTag
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB

object IRWorldRenderer : LevelRenderEvents.BeforeBlockOutline {

    override fun beforeBlockOutline(context: LevelRenderContext, outlineState: BlockOutlineRenderState): Boolean {
        val player = Minecraft.getInstance().player ?: return true
        val stack = player.mainHandItem
        if (stack.isEmpty) return true
        val selected = stack.components.getOrDefault(IRDataComponents.SELECTED_HELIOSTATS, ListTag())
        if (!stack.isItem(IndustrialRevolution.SCREWDRIVER_TAG) || selected.isEmpty) return true

        val positions = selected.map { BlockPos.of((it as LongTag).value) }
        val camPos = context.levelState().cameraRenderState.pos
        val cX = camPos.x
        val cY = camPos.y
        val cZ = camPos.z
        context.poseStack().run {
            positions.forEach { pos ->
                pushPose()
                translate(pos.x.toDouble() - cX, pos.y.toDouble() - cY, pos.z.toDouble() - cZ)
                AOEMachineBlockEntityRenderer.drawLineBox(this, context.submitNodeCollector(), AABB(BlockPos.ZERO), 0xFFFF99FF.toInt())
                popPose()
            }
        }
        return !positions.contains(outlineState.pos())
    }
}
