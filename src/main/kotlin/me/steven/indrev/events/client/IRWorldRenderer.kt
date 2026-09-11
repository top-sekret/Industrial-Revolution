package me.steven.indrev.events.client

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import me.steven.indrev.utils.component3
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.nbt.LongTag
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB

object IRWorldRenderer : WorldRenderEvents.BeforeBlockOutline {

    override fun beforeBlockOutline(context: WorldRenderContext, hitResult: HitResult?): Boolean {
        val player = Minecraft.getInstance().player ?: return true
        val stack = player.mainHandItem ?: return true
        if (!stack.`is`(IndustrialRevolution.SCREWDRIVER_TAG) || stack.tag?.contains("SelectedHeliostats") != true) return true

        val positions = stack.tag?.getList("SelectedHeliostats", 4)?.map { BlockPos.of((it as LongTag).getAsLong()) } ?: return true
        val vcp = context.consumers() as MultiBufferSource.BufferSource
        val vc = vcp.getBuffer(RenderType.lines()) ?: return true
        val (cX, cY, cZ) = Minecraft.getInstance().gameRenderer.mainCamera.position
        context.matrixStack().run {
            positions.forEach { (x, y, z) ->
                pushPose()
                translate(x.toDouble() - cX, y.toDouble() - cY, z.toDouble() - cZ)
                LevelRenderer.renderLineBox(this, vc, AABB(BlockPos.ZERO), 1f, 0.6f, 1f, 1f)
                popPose()
            }
        }
        vcp.endBatch()
        return !positions.contains((hitResult as? BlockHitResult)?.blockPos)
    }
}