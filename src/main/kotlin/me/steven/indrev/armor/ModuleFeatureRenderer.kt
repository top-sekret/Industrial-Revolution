package me.steven.indrev.armor

import me.steven.indrev.items.armor.IRModularArmorItem
import me.steven.indrev.utils.identifier
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.entity.ArmorModelSet
import net.minecraft.client.renderer.entity.RenderLayerParent
import net.minecraft.client.renderer.entity.layers.RenderLayer
import net.minecraft.client.renderer.entity.state.HumanoidRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.texture.OverlayTexture
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemStack

/**
 * Renders the module overlay textures on top of modular armor.
 * The base armor itself is rendered by vanilla's HumanoidArmorLayer via the indrev:modular equipment asset.
 */
class ModuleFeatureRenderer<S : HumanoidRenderState, M : EntityModel<S>>(
    context: RenderLayerParent<S, M>,
    private val modelSet: ArmorModelSet<out HumanoidModel<*>>,
) : RenderLayer<S, M>(context) {

    override fun submit(poseStack: PoseStack, collector: SubmitNodeCollector, lightCoords: Int, state: S, yRot: Float, xRot: Float) {
        renderArmor(poseStack, collector, lightCoords, state, EquipmentSlot.CHEST, state.chestEquipment)
        renderArmor(poseStack, collector, lightCoords, state, EquipmentSlot.LEGS, state.legsEquipment)
        renderArmor(poseStack, collector, lightCoords, state, EquipmentSlot.FEET, state.feetEquipment)
        renderArmor(poseStack, collector, lightCoords, state, EquipmentSlot.HEAD, state.headEquipment)
    }

    private fun renderArmor(poseStack: PoseStack, collector: SubmitNodeCollector, lightCoords: Int, state: S, equipmentSlot: EquipmentSlot, itemStack: ItemStack) {
        val item = itemStack.item as? IRModularArmorItem ?: return
        if (item.equipmentSlot != equipmentSlot) return
        @Suppress("UNCHECKED_CAST")
        val model = modelSet.get(equipmentSlot) as HumanoidModel<S>
        val rgb = item.getColor(itemStack)
        val color = 0xFF000000.toInt() or (rgb and 0xFFFFFF)
        var order = 0
        item.getInstalled(itemStack).filter { it.slots.contains(equipmentSlot) }.forEach { module ->
            if (module.hasTexture) {
                renderArmorParts(poseStack, collector, lightCoords, state, itemStack, model, usesSecondLayer(equipmentSlot), color, module.key, order++)
                if (module.hasOverlay) {
                    renderArmorParts(poseStack, collector, 15728880, state, itemStack, model, usesSecondLayer(equipmentSlot), color, "${module.key}_overlay", order++)
                }
            }
        }
    }

    private fun renderArmorParts(
        poseStack: PoseStack,
        collector: SubmitNodeCollector,
        lightCoords: Int,
        state: S,
        itemStack: ItemStack,
        model: HumanoidModel<S>,
        secondLayer: Boolean,
        color: Int,
        overlay: String?,
        order: Int,
    ) {
        val texture = getArmorTexture(secondLayer, overlay)
        collector.order(order).submitModel(model, state, poseStack, RenderTypes.armorCutoutNoCull(texture), lightCoords, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor)
        if (itemStack.hasFoil()) {
            collector.order(order + 1).submitModel(model, state, poseStack, RenderTypes.armorCutoutNoCullGlint(texture), lightCoords, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor)
        }
    }

    private fun usesSecondLayer(slot: EquipmentSlot): Boolean {
        return slot == EquipmentSlot.LEGS
    }

    private fun getArmorTexture(secondLayer: Boolean, overlay: String?): Identifier {
        val path = "textures/models/armor/modular_layer_" + (if (secondLayer) 2 else 1) + (if (overlay == null) "" else "_$overlay") + ".png"
        return MODULAR_ARMOR_TEXTURE_CACHE.computeIfAbsent(path) { id -> identifier(id) }
    }

    companion object {
        val MODULAR_ARMOR_TEXTURE_CACHE = mutableMapOf<String, Identifier>()
    }
}
