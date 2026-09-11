package me.steven.indrev.blockentities.modularworkbench

import me.steven.indrev.armor.ModuleFeatureRenderer
import me.steven.indrev.components.multiblock.MultiblockBlockEntityRenderer
import me.steven.indrev.items.armor.IRModularArmorItem
import me.steven.indrev.tools.modular.IRModularItem
import me.steven.indrev.utils.identifier
import net.minecraft.client.Minecraft
import net.minecraft.client.model.geom.builders.CubeDeformation
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.player.AbstractClientPlayer
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.model.ElytraModel
import net.minecraft.client.model.PlayerModel
import net.minecraft.client.renderer.entity.ItemRenderer
import net.minecraft.client.renderer.block.model.ItemTransforms
import net.minecraft.world.item.ItemDisplayContext
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.ItemStack
import net.minecraft.resources.ResourceLocation
import com.mojang.math.Axis

class ModularWorkbenchBlockEntityRenderer : BlockEntityRenderer<ModularWorkbenchBlockEntity> {

    private val bodyModel = HumanoidModel<AbstractClientPlayer>(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).bakeRoot())
    private val leggingsModel = HumanoidModel<AbstractClientPlayer>(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).bakeRoot())

    init {
        bodyModel.setAllVisible(false)
        leggingsModel.setAllVisible(false)
    }

    override fun render(
        entity: ModularWorkbenchBlockEntity,
        tickDelta: Float,
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        light: Int,
        overlay: Int
    ) {
        ElytraModel.createLayer().bakeRoot()
        val itemStack = entity.inventoryComponent?.inventory?.getItem(2)
        if (itemStack?.item is IRModularArmorItem) {
            matrices.run {
                pushPose()
                val yOffset = if (itemStack.item is IRModularArmorItem) {
                    when ((itemStack.item as IRModularArmorItem).equipmentSlot) {
                        EquipmentSlot.HEAD -> 1.0
                        EquipmentSlot.CHEST -> 1.5
                        EquipmentSlot.LEGS -> 1.7
                        EquipmentSlot.FEET -> 2.0
                        else -> -1.0
                    }
                } else 0.0
                val time = entity.level?.gameTime ?: 1
                translate(0.5, yOffset, 0.5)
                mulPose(Axis.YP.rotationDegrees((time + tickDelta) * 4))
                mulPose(Axis.ZP.rotationDegrees(180f))
                val lightMapCoords = LevelRenderer.getLightColor(entity.level, entity.blockPos)
                renderArmor(this, vertexConsumers, itemStack, lightMapCoords)
                popPose()
            }
        } else if (itemStack?.item is IRModularItem<*>) {
            val lightCoord = LevelRenderer.getLightColor(entity.level, entity.blockPos)
            matrices.run {
                pushPose()
                val time = entity.level?.gameTime ?: 1
                translate(0.5, 0.35, 0.5)
                mulPose(Axis.YP.rotationDegrees((time + tickDelta) * 4))
                Minecraft.getInstance().itemRenderer.renderStatic(itemStack, ItemDisplayContext.GROUND, lightCoord, overlay, matrices, vertexConsumers, entity.level, 0)
                popPose()
            }
        }
    }

    private fun renderArmor(
        matrices: PoseStack,
        vertexConsumers: MultiBufferSource,
        itemStack: ItemStack,
        light: Int
    ) {
        val item = itemStack.item as? IRModularArmorItem ?: return
        val slotType = item.equipmentSlot
        val bipedEntityModel = getArmor(slotType)
        setVisible(slotType)
        val rgb = item.getColor(itemStack)
        val r = (rgb and 0xFF0000 shr 16) / 255f
        val g = (rgb and 0xFF00 shr 8) / 255f
        val b = (rgb and 0xFF) / 255f
        renderArmorParts(
            matrices, vertexConsumers, light, item, itemStack.hasFoil(), bipedEntityModel, usesSecondLayer(slotType), r, g, b, null
        )
        item.getInstalled(itemStack).filter { it.slots.contains(slotType) }.forEach { module ->
            if (module.hasTexture) {
                renderArmorParts(
                    matrices, vertexConsumers, light, item, itemStack.hasFoil(), bipedEntityModel, usesSecondLayer(slotType), r, g, b, module.key
                )
                if (module.hasOverlay) {
                    renderArmorParts(
                        matrices, vertexConsumers, 15728880, item, itemStack.hasFoil(), bipedEntityModel, usesSecondLayer(slotType), r, g, b, "${module.key}_overlay"
                    )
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
        bipedEntityModel: HumanoidModel<AbstractClientPlayer>,
        secondLayer: Boolean,
        r: Float, g: Float, b: Float,
        overlay: String?
    ) {
        val vertexConsumer = ItemRenderer.getArmorFoilBuffer(
            vertexConsumerProvider,
            RenderType.armorCutoutNoCull(getArmorTexture(armorItem, secondLayer, overlay)),
            false,
            hasGlint
        )
        bipedEntityModel.renderToBuffer(matrixStack, vertexConsumer, light, OverlayTexture.NO_OVERLAY, r, g, b, 1.0f)
    }

    private fun getArmor(slot: EquipmentSlot): HumanoidModel<AbstractClientPlayer> {
        return if (usesSecondLayer(slot)) leggingsModel else bodyModel
    }

    private fun usesSecondLayer(slot: EquipmentSlot): Boolean {
        return slot == EquipmentSlot.LEGS
    }

    private fun setVisible(slot: EquipmentSlot) {
        bodyModel.head.visible = slot == EquipmentSlot.HEAD
        bodyModel.hat.visible = slot == EquipmentSlot.HEAD

        bodyModel.body.visible = slot == EquipmentSlot.CHEST
        bodyModel.rightArm.visible = slot == EquipmentSlot.CHEST
        bodyModel.leftArm.visible = slot == EquipmentSlot.CHEST

        leggingsModel.body.visible = slot == EquipmentSlot.LEGS
        leggingsModel.rightLeg.visible = slot == EquipmentSlot.LEGS
        leggingsModel.leftLeg.visible = slot == EquipmentSlot.LEGS

        bodyModel.rightLeg.visible = slot == EquipmentSlot.FEET
        bodyModel.leftLeg.visible = slot == EquipmentSlot.FEET
    }

    private fun getArmorTexture(armorItem: ArmorItem, bl: Boolean, string: String?): ResourceLocation {
        val path = "textures/models/armor/" + armorItem.material.name + "_layer_" + (if (bl) 2 else 1) + (if (string == null) "" else "_$string") + ".png"
        return ModuleFeatureRenderer.MODULAR_ARMOR_TEXTURE_CACHE.computeIfAbsent(path) { id ->
            if (string == null) ResourceLocation(id) else identifier(id)
        }
    }
}