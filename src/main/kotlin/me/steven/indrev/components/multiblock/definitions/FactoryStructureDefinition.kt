package me.steven.indrev.components.multiblock.definitions

import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import me.steven.indrev.components.multiblock.MultiblockMatcher
import me.steven.indrev.components.multiblock.StructureDefinition
import me.steven.indrev.components.multiblock.StructureHolder
import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level

/**
 * Multiple definitions rather than Structure variations were used here to avoid useless block state calls
 */
object FactoryStructureDefinition : StructureDefinition {

    private val CONTROLLER_STATE = IRBlockRegistry.CONTROLLER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
    private val DUCT_STATE = IRBlockRegistry.DUCT.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
    private val CABINET_STATE = IRBlockRegistry.CABINET.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
    private val INTAKE_STATE = IRBlockRegistry.INTAKE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)

    override val identifier: String = "factory"
    override val isOptional: Boolean = false
    override val holder: StructureHolder =
        StructureHolder.Builder(this)
            .cube(BlockPos(-1, 1, 1), 3, 3, 1, IRBlockRegistry.FRAME.defaultBlockState())
            .cube(BlockPos(0, 0, 1), 2, 3, 1, IRBlockRegistry.SILO.defaultBlockState())
            .cube(BlockPos(1, -1, 1), 1, 3, 1, INTAKE_STATE)
            .cube(BlockPos(0, -1, 1), 1, 3, 1, DUCT_STATE)
            .cube(BlockPos(-1, 0, 2), 1, 2, 1, CABINET_STATE)
            .add(BlockPos(-1, 0, 1), CONTROLLER_STATE)
            .add(BlockPos(-1, -1, 1), IRBlockRegistry.WARNING_STROBE.defaultBlockState())
            .create("factory")
            .build()

    object Inverted : StructureDefinition {

        private val DUCT_STATE_INVERTED = IRBlockRegistry.DUCT.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
        private val CABINET_STATE_INVERTED = IRBlockRegistry.CABINET.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
        private val INTAKE_STATE_INVERTED = IRBlockRegistry.INTAKE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)

        override val identifier: String = "factory_inverted"
        override val isOptional: Boolean = false
        override val holder: StructureHolder =
            StructureHolder.Builder(this)
                .cube(BlockPos(-1, 1, 1), 3, 3, 1, IRBlockRegistry.FRAME.defaultBlockState())
                .cube(BlockPos(-1, 0, 1), 2, 3, 1, IRBlockRegistry.SILO.defaultBlockState())
                .cube(BlockPos(-1, -1, 1), 1, 3, 1, INTAKE_STATE_INVERTED)
                .cube(BlockPos(0, -1, 1), 1, 3, 1, DUCT_STATE_INVERTED)
                .cube(BlockPos(1, 0, 2), 1, 2, 1, CABINET_STATE_INVERTED)
                .add(BlockPos(1, 0, 1), CONTROLLER_STATE)
                .add(BlockPos(1, -1, 1), IRBlockRegistry.WARNING_STROBE.defaultBlockState())
                .create("factory")
                .build()
    }

    val SELECTOR: (BlockState, Level, BlockPos) -> StructureDefinition = { state, world, pos ->
        val rotation =
            MultiblockMatcher.rotateBlock(state.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING).opposite)
        val ductState = world.getBlockState(pos.subtract(BlockPos(0, -1, 1).rotate(rotation)))
        if (!ductState.`is`(IRBlockRegistry.DUCT)) FactoryStructureDefinition
        else {
            val ductFacing = ductState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING)
            if (ductFacing == DUCT_STATE.rotate(rotation).getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING).opposite)
                FactoryStructureDefinition
            else
                Inverted
        }
    }
}