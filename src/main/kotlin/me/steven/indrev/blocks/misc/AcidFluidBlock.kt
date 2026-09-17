package me.steven.indrev.blocks.misc

import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.LiquidBlock
import net.minecraft.world.entity.Entity
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.level.material.FlowingFluid
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.Level

class AcidFluidBlock(fluid: FlowingFluid, settings: Properties) : LiquidBlock(fluid, settings) {
    override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        Direction.values().forEach { dir ->
            val neighbor = pos.relative(dir)
            val blockState = level.getBlockState(neighbor)
            val block = blockState.block
            if (block == Blocks.DIRT || block == Blocks.GRASS_BLOCK || block == Blocks.FARMLAND || block == Blocks.DIRT_PATH)
                level.setBlockAndUpdate(pos, Blocks.COARSE_DIRT.defaultBlockState())
        }
    }

    override fun animateTick(state: BlockState, world: Level, pos: BlockPos, random: RandomSource) {
        if (!world.isEmptyBlock(pos.above()) || random.nextInt(10) < 5) return
        (0..1).forEach { a ->
            (0..1).forEach { b ->
                world.addParticle(
                    ParticleTypes.SNEEZE, pos.x + a / 2.0 + (random.nextFloat() / 5), pos.y + 1.0, pos.z + b / 2.0 + (random.nextFloat() / 5), 0.0, 0.005, 0.0)
            }
        }
    }

    override fun entityInside(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        entity: Entity,
        effectApplier: net.minecraft.world.entity.InsideBlockEffectApplier,
        isPrecise: Boolean
    ) {
      //  if (level.time % 15 == 0L)
           // entity.damage(ACID_DAMAGE_SOURCE, 4f)
    }

    companion object {
       /* val ACID_DAMAGE_SOURCE = object : DamageSource("acid") {
            init {
                setBypassesArmor()
                setUnblockable()
            }
        }*/
    }
}