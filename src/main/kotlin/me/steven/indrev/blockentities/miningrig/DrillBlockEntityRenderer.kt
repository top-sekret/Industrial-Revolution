package me.steven.indrev.blockentities.miningrig

import me.steven.indrev.blocks.machine.DrillBlock
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.identifier
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.renderer.ItemBlockRenderTypes
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.ModelResourceLocation
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis

class DrillBlockEntityRenderer : BlockEntityRenderer<DrillBlockEntity> {
    override fun render(
        entity: DrillBlockEntity,
        tickDelta: Float,
        matrices: PoseStack?,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        val variant = when (entity.inventory[0].item) {
            IRItemRegistry.STONE_DRILL_HEAD -> "stone"
            IRItemRegistry.IRON_DRILL_HEAD -> "iron"
            IRItemRegistry.DIAMOND_DRILL_HEAD -> "diamond"
            IRItemRegistry.NETHERITE_DRILL_HEAD -> "netherite"
            else -> return
        }
        val model =
            Minecraft.getInstance().modelManager.getModel(ModelResourceLocation(identifier("drill_head"), variant))
        matrices?.run {
            pushPose()
            val entry = last()
            translate(0.5, 0.0, 0.5)
            if (entity.position <= 0.0 && entity.blockState.getValue(DrillBlock.WORKING)) {
                mulPose(Axis.YP.rotationDegrees( (entity.level!!.gameTime + tickDelta) * 12))
            }
            translate(-0.5, entity.position, -0.5)
            Minecraft.getInstance().blockRenderer.modelRenderer.renderModel(
                entry,
                vertexConsumers.getBuffer(ItemBlockRenderTypes.getChunkRenderType(entity.blockState)),
                null,
                model,
                -1f,
                -1f,
                -1f,
                LevelRenderer.getLightColor(entity.level, entity.blockPos),
                OverlayTexture.NO_OVERLAY
            )
            popPose()
        }
    }

    override fun shouldRenderOffScreen(blockEntity: DrillBlockEntity?): Boolean = true
}