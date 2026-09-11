package me.steven.indrev.events.client

import me.steven.indrev.armor.ModuleFeatureRenderer
import me.steven.indrev.armor.ReinforcedElytraFeatureRenderer
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback
import net.minecraft.client.renderer.entity.EntityRendererProvider
import net.minecraft.client.renderer.entity.LivingEntityRenderer
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity

object IRLivingEntityFeatureRendererCallback : LivingEntityFeatureRendererRegistrationCallback {
    override fun registerRenderers(
        entityType: EntityType<out LivingEntity>,
        renderer: LivingEntityRenderer<*, *>,
        helper: LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper,
        ctx: EntityRendererProvider.Context
    ) {
        val slim = false
        helper.register(
            ModuleFeatureRenderer(
                renderer as LivingEntityRenderer<LivingEntity, HumanoidModel<LivingEntity>>,
                HumanoidModel(ctx.bakeLayer(if (slim) ModelLayers.PLAYER_SLIM_INNER_ARMOR else ModelLayers.PLAYER_INNER_ARMOR)),
                HumanoidModel(ctx.bakeLayer(if (slim) ModelLayers.PLAYER_SLIM_OUTER_ARMOR else ModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.modelManager
            )
        )

        helper.register(ReinforcedElytraFeatureRenderer(renderer, ctx.modelSet))
    }
}