package me.steven.indrev.armor

import me.steven.indrev.items.armor.ReinforcedElytraItem
import me.steven.indrev.utils.identifier
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.client.player.AbstractClientPlayer
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.world.entity.player.PlayerModelPart
import net.minecraft.client.renderer.entity.layers.RenderLayer
import net.minecraft.client.renderer.entity.RenderLayerParent
import net.minecraft.client.model.ElytraModel
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.geom.EntityModelSet
import net.minecraft.client.renderer.entity.ItemRenderer
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity

@Environment(EnvType.CLIENT)
class ReinforcedElytraFeatureRenderer<T : LivingEntity, M : EntityModel<T>>(
    context: RenderLayerParent<T, M>,
    loader: EntityModelSet
) : RenderLayer<T, M>(context) {

    private val elytraModel: ElytraModel<T> = ElytraModel(loader.bakeLayer(ModelLayers.ELYTRA))

    override fun render(
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        entity: T,
        limbAngle: Float,
        limbDistance: Float,
        tickDelta: Float,
        animationProgress: Float,
        headYaw: Float,
        headPitch: Float
    ) {
        val itemStack = entity.getItemBySlot(EquipmentSlot.CHEST)
        if (ReinforcedElytraItem.hasValidElytra(itemStack)) {
            val textureId = when {
                entity !is AbstractClientPlayer -> REINFORCED_ELYTRA_SKIN
                entity.isElytraLoaded() && entity.elytraTextureLocation != null -> entity.elytraTextureLocation!!
                entity.isCapeLoaded() && entity.cloakTextureLocation != null && entity.isModelPartShown(PlayerModelPart.CAPE) -> entity.cloakTextureLocation!!
                else -> REINFORCED_ELYTRA_SKIN
            }
            matrices.pushPose()
            matrices.translate(0.0, 0.0, 0.125)
            this.parentModel.copyPropertiesTo(elytraModel)
            elytraModel.setupAnim(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch)
            val vertexConsumer = ItemRenderer.getArmorFoilBuffer(
                vertexConsumers,
                RenderType.armorCutoutNoCull(textureId),
                false,
                itemStack.hasFoil()
            )
            elytraModel.renderToBuffer(matrices, vertexConsumer, light, OverlayTexture.NO_OVERLAY, 1.0f, 1.0f, 1.0f, 1.0f)
            matrices.popPose()
        }
    }

    companion object {
        private val REINFORCED_ELYTRA_SKIN = identifier("textures/entity/reinforced_elytra.png")
    }
}
