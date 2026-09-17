package me.steven.indrev.blockentities.farms

import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.state.level.CameraRenderState
import com.mojang.blaze3d.vertex.PoseStack

class BiomassComposterBlockEntityRenderer : BlockEntityRenderer<BiomassComposterBlockEntity, BlockEntityRenderState> {
    override fun createRenderState(): BlockEntityRenderState = BlockEntityRenderState()

    override fun submit(state: BlockEntityRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        // the composting model never existed in the resources (missing model before the 26.2 port as well)
    }
}
