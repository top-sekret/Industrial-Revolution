package me.steven.indrev.armor

import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.tools.modular.ArmorModule
import me.steven.indrev.utils.identifier
import me.steven.indrev.utils.isItem
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.geom.EntityModelSet
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.`object`.equipment.ElytraModel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.RenderLayerParent
import net.minecraft.client.renderer.entity.layers.RenderLayer
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.entity.state.HumanoidRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.texture.OverlayTexture
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.resources.Identifier

/**
 * Renders elytra wings for modular armor chestplates with an elytra module installed.
 * The reinforced elytra item itself is rendered by vanilla's WingsLayer through its equipment asset.
 */
class ModularElytraFeatureRenderer<S : HumanoidRenderState, M : EntityModel<S>>(
    context: RenderLayerParent<S, M>,
    modelSet: EntityModelSet
) : RenderLayer<S, M>(context) {

    private val elytraModel = ElytraModel(modelSet.bakeLayer(ModelLayers.ELYTRA))

    override fun submit(poseStack: PoseStack, collector: SubmitNodeCollector, lightCoords: Int, state: S, yRot: Float, xRot: Float) {
        val itemStack = state.chestEquipment
        if (!itemStack.isItem(IRItemRegistry.MODULAR_ARMOR_CHEST)) return
        if (IRItemRegistry.MODULAR_ARMOR_CHEST.getInstalled(itemStack).none { it == ArmorModule.ELYTRA }) return

        val textureId = when {
            state !is AvatarRenderState -> REINFORCED_ELYTRA_SKIN
            state.skin.elytra() != null -> state.skin.elytra()!!.texturePath()
            state.showCape && state.skin.cape() != null -> state.skin.cape()!!.texturePath()
            else -> REINFORCED_ELYTRA_SKIN
        }

        poseStack.pushPose()
        poseStack.translate(0.0f, 0.0f, 0.125f)
        collector.order(0).submitModel(elytraModel, state, poseStack, RenderTypes.armorCutoutNoCull(textureId), lightCoords, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor, null)
        poseStack.popPose()
    }

    companion object {
        private val REINFORCED_ELYTRA_SKIN = identifier("textures/entity/reinforced_elytra.png")
    }
}
