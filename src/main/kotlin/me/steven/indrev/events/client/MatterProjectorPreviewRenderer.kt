package me.steven.indrev.events.client

import dev.draylar.magna.api.MagnaTool
import me.steven.indrev.tools.modular.DrillModule
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.world.phys.BlockHitResult


object MatterProjectorPreviewRenderer : WorldRenderEvents.BeforeEntities {
    override fun beforeEntities(context: WorldRenderContext) {
        val player = Minecraft.getInstance().player ?: return
        val target = Minecraft.getInstance().hitResult
        val stack = player.mainHandItem
        val item = stack.item
        if (player.isShiftKeyDown && DrillModule.MATTER_PROJECTOR.isInstalled(stack) && item is MagnaTool && target is BlockHitResult) {
            val blockState = context.world().getBlockState(target.blockPos)
            item.blockFinder.findPositions(context.world(), player, item.getRadius(stack)).forEach { pos ->

                val offset = pos.relative(target.direction)
                if (context.world().getBlockState(offset).canBeReplaced()) {
                    val cameraPos = Minecraft.getInstance().gameRenderer.mainCamera.position
                    val x = offset.x - cameraPos.x
                    val y = offset.y - cameraPos.y
                    val z = offset.z - cameraPos.z
                    context.matrixStack().pushPose()
                    context.matrixStack().translate(x+0.2, y, z+0.2)
                    context.matrixStack().scale(0.6f, 0.6f, 0.6f)
                    Minecraft.getInstance().blockRenderer.renderSingleBlock(blockState, context.matrixStack(), context.consumers(), 0xFF, OverlayTexture.NO_OVERLAY)
                    context.matrixStack().popPose()
                }
            }
        }
    }
}