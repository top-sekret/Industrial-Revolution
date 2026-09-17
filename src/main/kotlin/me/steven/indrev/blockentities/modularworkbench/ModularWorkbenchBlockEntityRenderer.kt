package me.steven.indrev.blockentities.modularworkbench

import me.steven.indrev.items.armor.IRModularArmorItem
import me.steven.indrev.tools.modular.IRModularItem
import me.steven.indrev.utils.identifier
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.player.PlayerModel
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.entity.ArmorModelSet
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.Vec3

class WorkbenchRenderState : BlockEntityRenderState() {
        var armorStack: ItemStack? = null
        var moduleItem: ItemStackRenderState? = null
        var gameTime: Long = 0
        var tickDelta: Float = 0f
    }

class ModularWorkbenchBlockEntityRenderer(private val context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<ModularWorkbenchBlockEntity, WorkbenchRenderState> {

    private val armorModels = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.entityModelSet) { part -> PlayerModel(part, false) }
    private val itemModelResolver = context.itemModelResolver

    override fun createRenderState(): WorkbenchRenderState = WorkbenchRenderState()

    override fun extractRenderState(
        entity: ModularWorkbenchBlockEntity,
        state: WorkbenchRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        val itemStack = entity.inventoryComponent?.inventory?.getItem(2)
        state.armorStack = if (itemStack?.item is IRModularArmorItem) itemStack else null
        state.moduleItem = if (itemStack != null && itemStack.item is IRModularItem<*> && itemStack.item !is IRModularArmorItem) {
            ItemStackRenderState().also {
                itemModelResolver.updateForTopItem(it, itemStack, ItemDisplayContext.GROUND, entity.level, null, 0)
            }
        } else null
        state.gameTime = entity.level?.gameTime ?: 1
        state.tickDelta = tickDelta
    }

    override fun submit(state: WorkbenchRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val armorStack = state.armorStack
        if (armorStack != null) {
            val item = armorStack.item as IRModularArmorItem
            val slotType = item.equipmentSlot
            @Suppress("UNCHECKED_CAST")
            val model = armorModels.get(slotType) as HumanoidModel<*>
            val yOffset = when (slotType) {
                EquipmentSlot.HEAD -> 1.0
                EquipmentSlot.CHEST -> 1.5
                EquipmentSlot.LEGS -> 1.7
                EquipmentSlot.FEET -> 2.0
                else -> -1.0
            }
            poseStack.pushPose()
            poseStack.translate(0.5, yOffset, 0.5)
            poseStack.mulPose(Axis.YP.rotationDegrees((state.gameTime + state.tickDelta) * 4))
            poseStack.mulPose(Axis.ZP.rotationDegrees(180f))
            val rgb = item.getColor(armorStack)
            val color = 0xFF000000.toInt() or (rgb and 0xFFFFFF)
            renderModel(model, poseStack, collector, state.lightCoords, armorStack, color, getBaseTexture(slotType))
            item.getInstalled(armorStack).filter { it.slots.contains(slotType) }.forEach { module ->
                if (module.hasTexture) {
                    renderModel(model, poseStack, collector, state.lightCoords, armorStack, color, getModuleTexture(slotType, module.key))
                    if (module.hasOverlay) {
                        renderModel(model, poseStack, collector, EMISSIVE_LIGHT, armorStack, color, getModuleTexture(slotType, "${module.key}_overlay"))
                    }
                }
            }
            poseStack.popPose()
        } else state.moduleItem?.let { item ->
            poseStack.pushPose()
            poseStack.translate(0.5, 0.35, 0.5)
            poseStack.mulPose(Axis.YP.rotationDegrees((state.gameTime + state.tickDelta) * 4))
            item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, -1)
            poseStack.popPose()
        }
    }

    private fun renderModel(model: HumanoidModel<*>, poseStack: PoseStack, collector: SubmitNodeCollector, light: Int, stack: ItemStack, color: Int, texture: Identifier) {
        collector.submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(texture), { pose, buffer ->
            model.renderToBuffer(poseStackFrom(pose), buffer, light, OverlayTexture.NO_OVERLAY, color)
        })
        if (stack.hasFoil()) {
            collector.submitCustomGeometry(poseStack, RenderTypes.armorEntityGlint(), { pose, buffer ->
                model.renderToBuffer(poseStackFrom(pose), buffer, light, OverlayTexture.NO_OVERLAY, color)
            })
        }
    }

    private fun poseStackFrom(pose: PoseStack.Pose): PoseStack {
        val wrapper = PoseStack()
        wrapper.mulPose(pose.pose())
        return wrapper
    }

    private fun getBaseTexture(slot: EquipmentSlot): Identifier {
        val path = if (usesSecondLayer(slot)) "textures/entity/equipment/humanoid_leggings/modular.png" else "textures/entity/equipment/humanoid/modular.png"
        return BASE_TEXTURE_CACHE.computeIfAbsent(path) { id -> Identifier.parse(id) }
    }

    private fun getModuleTexture(slot: EquipmentSlot, overlay: String): Identifier {
        val path = "textures/models/armor/modular_layer_" + (if (usesSecondLayer(slot)) 2 else 1) + "_$overlay" + ".png"
        return MODULE_TEXTURE_CACHE.computeIfAbsent(path) { id -> identifier(id) }
    }

    private fun usesSecondLayer(slot: EquipmentSlot): Boolean = slot == EquipmentSlot.LEGS

    companion object {
        private const val EMISSIVE_LIGHT = 15728880
        private val BASE_TEXTURE_CACHE = mutableMapOf<String, Identifier>()
        private val MODULE_TEXTURE_CACHE = mutableMapOf<String, Identifier>()
    }
}
