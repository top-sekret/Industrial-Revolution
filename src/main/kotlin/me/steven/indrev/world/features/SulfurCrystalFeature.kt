package me.steven.indrev.world.features

import com.mojang.serialization.Codec
import me.steven.indrev.blocks.misc.SulfurCrystalBlock
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.utils.any
import me.steven.indrev.utils.forEach
import net.minecraft.world.level.block.Blocks
import net.minecraft.tags.BlockTags
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB
import net.minecraft.core.Direction
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import kotlin.random.Random

class SulfurCrystalFeature(codec: Codec<NoneFeatureConfiguration>) : Feature<NoneFeatureConfiguration>(codec) {

    private val RANDOM = Random(1)

    override fun place(
        context: FeaturePlaceContext<NoneFeatureConfiguration>
    ): Boolean {
        val blockPos = context.origin()
        val world = context.level()
        val random = context.random()
        val mutablePos = BlockPos.MutableBlockPos()
        val coveredArea = AABB(blockPos).inflate(8.0, 8.0, 8.0)
        val isNearLava = coveredArea.any { x, y, z ->
            if (context.level().isOutsideBuildHeight(y)) return@any false
            mutablePos.set(x, y, z)
            world?.getBlockState(mutablePos)?.`is`(Blocks.LAVA) == true
        }
        if (!isNearLava) return false
        coveredArea.forEach { x, y, z ->
            if (context.level().isOutsideBuildHeight(y)) return@forEach
            mutablePos.set(x, y, z)
            DIRECTIONS_LIST.shuffled(RANDOM).forEach { dir ->
                val blockState = world?.getBlockState(mutablePos)
                val pos = mutablePos.relative(dir)
                val airState = world?.getBlockState(pos)
                val state = IRBlockRegistry.SULFUR_CRYSTAL_CLUSTER.defaultBlockState().setValue(SulfurCrystalBlock.FACING, dir)
                if ((blockState?.`is`(BlockTags.STONE_ORE_REPLACEABLES) == true || blockState?.`is`(BlockTags.DEEPSLATE_ORE_REPLACEABLES) == true) && airState?.isAir == true && state.canSurvive(world, pos)) {
                    world.setBlock(pos, state, 2)
                    return true
                }
            }
        }

        return false
    }

    companion object {
        private val DIRECTIONS_LIST = Direction.values().toMutableList()
    }
}