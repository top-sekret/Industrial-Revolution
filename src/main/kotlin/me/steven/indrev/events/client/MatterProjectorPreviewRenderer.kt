package me.steven.indrev.events.client

import dev.draylar.magna.api.MagnaTool
import me.steven.indrev.tools.modular.DrillModule
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.block.MovingBlockRenderState
import net.minecraft.world.phys.BlockHitResult


object MatterProjectorPreviewRenderer : LevelRenderEvents.AfterSolidFeatures {
    override fun afterSolidFeatures(context: LevelRenderContext) {
        val player = Minecraft.getInstance().player ?: return
        val world = Minecraft.getInstance().level as? ClientLevel ?: return
        val target = Minecraft.getInstance().hitResult
        val stack = player.mainHandItem
        val item = stack.item
        if (player.isShiftKeyDown && DrillModule.MATTER_PROJECTOR.isInstalled(stack) && item is MagnaTool && target is BlockHitResult) {
            val blockState = world.getBlockState(target.blockPos)
            item.blockFinder.findPositions(world, player, item.getRadius(stack)).forEach { pos ->

                val offset = pos.relative(target.direction)
                if (world.getBlockState(offset).canBeReplaced()) {
                    val cameraPos = context.levelState().cameraRenderState.pos
                    val x = offset.x - cameraPos.x
                    val y = offset.y - cameraPos.y
                    val z = offset.z - cameraPos.z

                    val movingBlock = MovingBlockRenderState()
                    movingBlock.randomSeedPos = offset
                    movingBlock.blockPos = offset
                    movingBlock.blockState = blockState
                    movingBlock.biome = world.getBiome(offset)
                    movingBlock.cardinalLighting = world.cardinalLighting()
                    movingBlock.lightEngine = world.lightEngine

                    context.poseStack().pushPose()
                    context.poseStack().translate(x + 0.2, y, z + 0.2)
                    context.poseStack().scale(0.6f, 0.6f, 0.6f)
                    context.submitNodeCollector().submitMovingBlock(context.poseStack(), movingBlock, 0xFF)
                    context.poseStack().popPose()
                }
            }
        }
    }
}
