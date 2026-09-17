package me.steven.indrev.events.client

import me.steven.indrev.armor.ModularElytraFeatureRenderer
import me.steven.indrev.armor.ModuleFeatureRenderer
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.RegistrationHelper
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.player.PlayerModel
import net.minecraft.client.renderer.entity.ArmorModelSet
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.LivingEntityRenderer
import net.minecraft.client.renderer.entity.RenderLayerParent
import net.minecraft.client.renderer.entity.state.HumanoidRenderState
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity

object IRLivingEntityFeatureRendererCallback : LivingEntityRenderLayerRegistrationCallback {
    override fun registerLayers(
        entityType: EntityType<out LivingEntity>,
        renderer: LivingEntityRenderer<*, *, *>,
        helper: RegistrationHelper,
        ctx: EntityRendererProvider.Context
    ) {
        if (renderer.model !is HumanoidModel<*>) return

        @Suppress("UNCHECKED_CAST")
        val parent = renderer as RenderLayerParent<HumanoidRenderState, HumanoidModel<HumanoidRenderState>>
        val modelSet = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, ctx.modelSet) { part -> PlayerModel(part, false) }

        helper.register(ModuleFeatureRenderer(parent, modelSet))
        helper.register(ModularElytraFeatureRenderer(parent, ctx.modelSet))
    }
}
