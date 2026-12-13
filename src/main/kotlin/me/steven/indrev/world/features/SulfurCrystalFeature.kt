package me.steven.indrev.world.features

import com.mojang.serialization.MapCodec
import me.steven.indrev.blocks.misc.SulfurCrystalBlock
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.utils.any
import me.steven.indrev.utils.forEach
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.tags.BlockTags
import net.minecraft.util.RandomSource
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.phys.AABB
import kotlin.random.Random

/**
 * 26.3: Feature is a stateless interface; the instance is self-contained (no configuration).
 * Registered as the "indrev:sulfur_crystal" feature type and used by the
 * data/indrev/worldgen/feature/sulfur_crystal_*.json datapack entries.
 */
class SulfurCrystalFeature : Feature {

    private val random = Random(1)

    override fun place(
        level: WorldGenLevel,
        chunkGenerator: ChunkGenerator,
        randomSource: RandomSource,
        pos: BlockPos
    ): Boolean {
        val blockPos = pos
        val world = level
        val mutablePos = BlockPos.MutableBlockPos()
        val coveredArea = AABB(blockPos).inflate(8.0, 8.0, 8.0)
        val isNearLava = coveredArea.any { x, y, z ->
            if (level.isOutsideBuildHeight(y)) return@any false
            mutablePos.set(x, y, z)
            world.getBlockState(mutablePos).`is`(Blocks.LAVA)
        }
        if (!isNearLava) return false
        coveredArea.forEach { x, y, z ->
            if (level.isOutsideBuildHeight(y)) return@forEach
            mutablePos.set(x, y, z)
            DIRECTIONS_LIST.shuffled(random).forEach { dir ->
                val blockState = world.getBlockState(mutablePos)
                val placePos = mutablePos.relative(dir)
                val airState = world.getBlockState(placePos)
                val state = IRBlockRegistry.SULFUR_CRYSTAL_CLUSTER.defaultBlockState().setValue(SulfurCrystalBlock.FACING, dir)
                if ((blockState.`is`(BlockTags.STONE_ORE_REPLACEABLES) || blockState.`is`(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) && airState.isAir && state.canSurvive(world, placePos)) {
                    world.setBlock(placePos, state, 3)
                    return true
                }
            }
        }

        return false
    }

    override fun codec(): MapCodec<out Feature> = CODEC

    companion object {
        val CODEC: MapCodec<SulfurCrystalFeature> = MapCodec.unit(SulfurCrystalFeature())
        private val DIRECTIONS_LIST = Direction.values().toMutableList()
    }
}