package me.steven.indrev.blocks.models

import me.steven.indrev.blockentities.miningrig.MiningRigBlockEntity
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.utils.blockSpriteId
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter
import net.minecraft.client.renderer.block.BlockAndTintGetter
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.client.resources.model.sprite.Material
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.block.state.BlockState
import java.util.function.Predicate

class MinerBlockStateModel(id: String) : MachineBlockStateModel(id) {

    private val screenSpriteId = blockSpriteId("block/mining_rig_screen_emissive")
    var screenSprite: TextureAtlasSprite? = null

    override fun bakeSprites(baker: ModelBaker) {
        super.bakeSprites(baker)
        screenSprite = baker.materials().get(Material(screenSpriteId), this).sprite()
        emissives.add(screenSprite!!)
    }

    override fun emitQuads(
        emitter: QuadEmitter,
        level: BlockAndTintGetter,
        pos: BlockPos,
        state: BlockState,
        random: RandomSource,
        cull: Predicate<Direction?>
    ) {
        super.emitQuads(emitter, level, pos, state, random, cull)
        val block = state.block as? MachineBlock ?: return
        val direction = block.getFacing(state)
        val blockEntity = level.getBlockEntity(pos) as? MiningRigBlockEntity ?: return

        if (blockEntity.workingState)
            emitter.draw(direction, screenSprite!!)
    }
}
