package me.steven.indrev.blocks.models

import me.steven.indrev.blockentities.miningrig.MiningRigBlockEntity
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.utils.blockSpriteId
import net.fabricmc.fabric.api.client.renderer.v1.Renderer
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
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

    // 26.2: the emissive screen can't be fullbright in the chunk mesh (per-quad emissive is
    // write-only), so MiningRigBlockEntityRenderer draws it via BER. One mesh per horizontal face
    // (emitQuads draws the screen unrotated on the facing side), selected by the BE's facing.
    val screenMeshes = arrayOfNulls<Mesh>(Direction.values().size)

    override fun bakeSprites(baker: ModelBaker) {
        super.bakeSprites(baker)
        screenSprite = baker.materials().get(Material(screenSpriteId), this).sprite()
        emissives.add(screenSprite!!)
        for (dir in listOf(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            val builder = Renderer.get().mutableMesh()
            builder.emitter().draw(dir, screenSprite!!, -1)
            screenMeshes[dir.ordinal] = builder.immutableCopy()
        }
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
