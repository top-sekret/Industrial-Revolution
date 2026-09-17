package me.steven.indrev.blocks.machine

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.config.IRConfig
import me.steven.indrev.gui.screenhandlers.machines.LaserEmitterScreenHandler
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import me.steven.indrev.utils.component3
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.sounds.SoundSource
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.core.BlockPos
import net.minecraft.util.RandomSource
import net.minecraft.world.level.Level

class LaserBlock(registry: MachineRegistry, settings: Properties) : FacingMachineBlock(
    registry, settings, Tier.MK4, IRConfig.machines.laser, ::LaserEmitterScreenHandler
) {

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        return super.getStateForPlacement(ctx)?.setValue(POWERED, false)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(POWERED)
    }

    override fun neighborChanged(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        block: Block,
        orientation: net.minecraft.world.level.redstone.Orientation?,
        movedByPiston: Boolean
    ) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston)

        level.setBlockAndUpdate(pos, state.setValue(POWERED, level.hasNeighborSignal(pos)))
    }

    override fun animateTick(state: BlockState, world: Level, pos: BlockPos, random: RandomSource) {
        if (state.getValue(POWERED) && random.nextDouble() > 0.9) {
            val (x, y, z) = pos
            world.playLocalSound(x.toDouble() + 0.5, y.toDouble(), z.toDouble() + 0.5,
                IndustrialRevolution.LASER_SOUND_EVENT, SoundSource.BLOCKS, 0.4f, 1f, false
            )
        }
    }


    companion object {
        val POWERED: BooleanProperty = BlockStateProperties.POWERED
        /*val LASER_DAMAGE_SOURCE = object : DamageSource("laser") {
            init {
                setFire()
                setBypassesArmor()
            }
        }*/
    }
}