package me.steven.indrev.gametest

import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import me.steven.indrev.components.multiblock.MultiblockMatcher
import me.steven.indrev.recipes.machines.CompressorRecipe
import me.steven.indrev.recipes.machines.InfuserRecipe
import me.steven.indrev.recipes.machines.PulverizerRecipe
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.state.properties.BlockStateProperties

/**
 * Factories: build the normal (non-inverted) factory multiblock around each factory anchor
 * (facing NORTH, duct/intake/cabinet WEST), assert it is built, then run one recipe through
 * the factory's line slots.
 */
class FactoryGameTest : MachineTestBase() {

    override fun test() {
        buildAndTest(MachineRegistry.ELECTRIC_FURNACE_FACTORY_REGISTRY, RecipeType.SMELTING)
        buildAndTest(MachineRegistry.PULVERIZER_FACTORY_REGISTRY, PulverizerRecipe.TYPE)
        buildAndTest(MachineRegistry.COMPRESSOR_FACTORY_REGISTRY, CompressorRecipe.TYPE)
        buildAndTest(MachineRegistry.SOLID_INFUSER_FACTORY_REGISTRY, InfuserRecipe.TYPE)
    }

    private fun buildAndTest(registry: MachineRegistry, type: RecipeType<*>) {
        val anchor = nextPos()
        val tier = registry.tiers.first()
        val state = registry.block(tier).defaultBlockState()
            .setValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING, Direction.NORTH)
        val be = placeMachineWithState(registry, tier, anchor, state)

        buildStructure(anchor)
        try {
            waitFor("factory structure around $anchor builds", 300) {
                compute { be.multiblockComponent?.isBuilt(level, be.blockPos, be.blockState, true) == true }
            }
        } catch (e: AssertionError) {
            throw AssertionError("factory structure around $anchor did not build; ${structureDiagnostics(be)}", e)
        }

        power(be)
        val picked = pickRecipe(type)
        feedRecipe(be, picked)
        assertOutputs(be, picked, 4000)
    }

    /** Per-offset mismatch dump for a failed structure check: expected vs actual at each position. */
    private fun structureDiagnostics(be: MachineBlockEntity<*>) = compute {
        val mc = be.multiblockComponent ?: return@compute "no multiblock component"
        val matcher = mc.getSelectedMatcher(level, be.blockPos, be.blockState)
        val def = matcher.definition
        val facing = be.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING)
        val rot = MultiblockMatcher.rotateBlock(facing)
        val rot0 = MultiblockMatcher.rotateBlock0(facing)
        "selected=${def.identifier} anchor=${be.blockPos} facing=$facing; " + def.holder.variants.entries.joinToString("|") { (id, variant) ->
            val misses = variant.entries.filter { (offset, filter) ->
                val statePos = be.blockPos.subtract(offset.rotate(rot).rotate(Rotation.CLOCKWISE_180))
                !filter(level.getBlockState(statePos).rotate(rot0))
            }.joinToString { (offset, filter) ->
                val statePos = be.blockPos.subtract(offset.rotate(rot).rotate(Rotation.CLOCKWISE_180))
                "MISS $offset expected=${filter.display} actual=${level.getBlockState(statePos)}"
            }
            "$id: ${misses.ifEmpty { "all ${variant.size} positions OK" }}"
        }
    }

    /**
     * Mirrors FactoryStructureDefinition's holder (cube(start, width=x, depth=z, height=y)).
     * MultiblockMatcher computes statePos = anchor - offset.rotate(180) = anchor + (x, -y, z)
     * for a north anchor, i.e. it MIRRORS the y axis: definition y=-1 blocks (intake/duct/strobe)
     * go above the anchor, the y=+1 frame layer below; y=0 pieces are mirror-invariant.
     * Later placements overwrite earlier ones, same order as the definition's builder chain.
     */
    private fun buildStructure(anchor: BlockPos) {
        val frame = IRBlockRegistry.FRAME.defaultBlockState()
        val silo = IRBlockRegistry.SILO.defaultBlockState()
        val west = BlockStateProperties.HORIZONTAL_FACING
        val intake = IRBlockRegistry.INTAKE.defaultBlockState().setValue(west, Direction.WEST)
        val duct = IRBlockRegistry.DUCT.defaultBlockState().setValue(west, Direction.WEST)
        val cabinet = IRBlockRegistry.CABINET.defaultBlockState().setValue(west, Direction.WEST)
        val controller = IRBlockRegistry.CONTROLLER.defaultBlockState().setValue(west, Direction.NORTH)
        val strobe = IRBlockRegistry.WARNING_STROBE.defaultBlockState()
        onServer {
            for (x in -1..1) for (z in 1..3) level.setBlock(anchor.offset(x, -1, z), frame, Block.UPDATE_ALL)
            for (x in 0..1) for (z in 1..3) level.setBlock(anchor.offset(x, 0, z), silo, Block.UPDATE_ALL)
            for (z in 1..3) level.setBlock(anchor.offset(1, 1, z), intake, Block.UPDATE_ALL)
            for (z in 1..3) level.setBlock(anchor.offset(0, 1, z), duct, Block.UPDATE_ALL)
            for (z in 2..3) level.setBlock(anchor.offset(-1, 0, z), cabinet, Block.UPDATE_ALL)
            level.setBlock(anchor.offset(-1, 0, 1), controller, Block.UPDATE_ALL)
            level.setBlock(anchor.offset(-1, 1, 1), strobe, Block.UPDATE_ALL)
        }
    }
}