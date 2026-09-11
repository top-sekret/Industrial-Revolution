package me.steven.indrev.armor

import me.steven.indrev.items.armor.IRModularArmorItem
import me.steven.indrev.utils.identifier
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer
import net.minecraft.client.renderer.entity.RenderLayerParent
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.model.geom.EntityModelSet
import net.minecraft.client.renderer.entity.ItemRenderer
import net.minecraft.client.resources.model.ModelManager
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ArmorItem
import net.minecraft.resources.ResourceLocation

class ModuleFeatureRenderer<T : LivingEntity, M : HumanoidModel<T>, A : HumanoidModel<T>>(
    context: RenderLayerParent<T, M>,
    private val leggingsModel: A,
    private val bodyModel: A,
    modelLoader: ModelManager
) : HumanoidArmorLayer<T, M, A>(context, leggingsModel, bodyModel, modelLoader) {

    override fun render(matrixStack: PoseStack, vertexConsumerProvider: MultiBufferSource, i: Int, livingEntity: T, f: Float, g: Float, h: Float, j: Float, k: Float, l: Float) {
        renderArmor(matrixStack, vertexConsumerProvider, livingEntity, EquipmentSlot.CHEST, i, getArmor(EquipmentSlot.CHEST))
        renderArmor(matrixStack, vertexConsumerProvider, livingEntity, EquipmentSlot.LEGS, i, getArmor(EquipmentSlot.LEGS))
        renderArmor(matrixStack, vertexConsumerProvider, livingEntity, EquipmentSlot.FEET, i, getArmor(EquipmentSlot.FEET))
        renderArmor(matrixStack, vertexConsumerProvider, livingEntity, EquipmentSlot.HEAD, i, getArmor(EquipmentSlot.HEAD))
    }

    private fun renderArmor(matrices: PoseStack, vertexConsumers: MultiBufferSource, livingEntity: T, equipmentSlot: EquipmentSlot, light: Int, bipedEntityModel: A) {
        val itemStack = livingEntity.getItemBySlot(equipmentSlot)
        val item = itemStack.item as? IRModularArmorItem ?: return
        if (item.equipmentSlot == equipmentSlot) {
            (this.parentModel as? HumanoidModel<T>)?.copyPropertiesTo(bipedEntityModel) ?: return
            setPartVisibility(bipedEntityModel, equipmentSlot)
            val rgb = item.getColor(itemStack)
            val r = (rgb and 0xFF0000 shr 16) / 255f
            val g = (rgb and 0xFF00 shr 8) / 255f
            val b = (rgb and 0xFF) / 255f
            item.getInstalled(itemStack).filter { it.slots.contains(equipmentSlot) }.forEach { module ->
                if (module.hasTexture) {
                    renderArmorParts(
                        matrices, vertexConsumers, light, item, itemStack.hasFoil(), bipedEntityModel, usesSecondLayer(equipmentSlot), r, g, b, module.key
                    )
                    if (module.hasOverlay) {
                        renderArmorParts(
                            matrices, vertexConsumers, 15728880, item, itemStack.hasFoil(), bipedEntityModel, usesSecondLayer(equipmentSlot), r, g, b, "${module.key}_overlay"
                        )
                    }
                }
            }
        }
    }

    private fun renderArmorParts(
        matrixStack: PoseStack,
        vertexConsumerProvider: MultiBufferSource,
        light: Int,
        armorItem: ArmorItem,
        hasGlint: Boolean,
        bipedEntityModel: A,
        secondLayer: Boolean,
        r: Float, g: Float, b: Float,
        overlay: String?) {
        val vertexConsumer = ItemRenderer.getArmorFoilBuffer(vertexConsumerProvider, RenderType.armorCutoutNoCull(getArmorTexture(armorItem, secondLayer, overlay)), false, hasGlint)
        bipedEntityModel.renderToBuffer(matrixStack, vertexConsumer, light, OverlayTexture.NO_OVERLAY, r, g, b, 1.0f)
    }

    private fun getArmor(slot: EquipmentSlot): A {
        return if (usesSecondLayer(slot)) leggingsModel else bodyModel
    }

    private fun usesSecondLayer(slot: EquipmentSlot): Boolean {
        return slot == EquipmentSlot.LEGS
    }

    private fun getArmorTexture(armorItem: ArmorItem, secondLayer: Boolean, overlay: String?): ResourceLocation {
        val path = "textures/models/armor/" + armorItem.material.name + "_layer_" + (if (secondLayer) 2 else 1) + (if (overlay == null) "" else "_$overlay") + ".png"
        return MODULAR_ARMOR_TEXTURE_CACHE.computeIfAbsent(path) { id -> identifier(id) }
    }

    companion object {
        val MODULAR_ARMOR_TEXTURE_CACHE = mutableMapOf<String, ResourceLocation>()
    }
}