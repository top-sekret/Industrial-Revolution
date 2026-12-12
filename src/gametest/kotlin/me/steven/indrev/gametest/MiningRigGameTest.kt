package me.steven.indrev.gametest

import me.steven.indrev.api.OreDataCards
import me.steven.indrev.blockentities.miningrig.DataCardWriterBlockEntity
import me.steven.indrev.blockentities.miningrig.DrillBlockEntity
import me.steven.indrev.blockentities.miningrig.MiningRigBlockEntity
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.core.BlockPos
import net.minecraft.world.item.Items
import net.minecraft.world.item.ItemStack

/**
 * Mining rig chain: the data card writer engraves ore stacks into a blank card, and the rig
 * with an armed drill head mines stacks virtually (no real blocks) into its output.
 */
class MiningRigGameTest : MachineTestBase() {

    override fun test() {
        testDataCardWriter()
        testMiningRig()
    }

    private fun testDataCardWriter() {
        val be = placeMachine(MachineRegistry.DATA_CARD_WRITER_REGISTRY)
        give(be, 0, ItemStack(IRItemRegistry.ORE_DATA_CARD)) // blank card
        give(be, 1, Items.RAW_IRON, 64) // exactly 64 required per ore slot
        power(be)
        compute {
            (level.getBlockEntity(be.blockPos) as? DataCardWriterBlockEntity)
                ?: error("no DataCardWriterBlockEntity")
        }.start()
        // capacity 2500 < total process cost, so re-power while it grinds through ~200 ticks
        val wrote = powerLoop(be, 60, 10) {
            compute {
                val data = OreDataCards.readNbt(itemIn(be, 0))
                data != null && data.entries.isNotEmpty() && data.maxCycles > 0
            }
        }
        check(wrote) { "data card writer did not finish writing the card" }
    }

    private fun testMiningRig() {
        val rigPos = nextPos()
        val rig = placeMachine(MachineRegistry.MINING_RIG_REGISTRY, pos = rigPos)

        // drill 3-block at (-1,0,0); place TOP, BOTTOM, MIDDLE so updateShape never pops a valid stack
        val bottom = rigPos.offset(-1, 0, 0)
        setBlock(bottom.above(2), IRBlockRegistry.DRILL_TOP.defaultBlockState())
        setBlock(bottom, IRBlockRegistry.DRILL_BOTTOM.defaultBlockState())
        setBlock(bottom.above(), IRBlockRegistry.DRILL_MIDDLE.defaultBlockState())
        compute {
            val drill = level.getBlockEntity(bottom) as? DrillBlockEntity ?: error("no drill BE at $bottom")
            drill.inventory[0] = ItemStack(IRItemRegistry.STONE_DRILL_HEAD)
        }

        // fast card: raw iron, speed 10 -> first stack ~100t (drill arming) + ~10t
        val card = ItemStack(IRItemRegistry.ORE_DATA_CARD)
        OreDataCards.writeNbt(card, OreDataCards.Data(
            entries = listOf(OreDataCards.OreEntry(Items.RAW_IRON, 1)),
            modifiersUsed = mutableMapOf(),
            richness = 1.0,
            speed = 10,
            rng = 0,
            energyRequired = 32,
            maxCycles = 100,
            used = 0,
        ))
        give(rig, 0, card)

        val mined = powerLoop(rig, 8, 60) {
            compute {
                val be = level.getBlockEntity(rigPos) as? MiningRigBlockEntity ?: return@compute false
                !be.lastMinedItem.isEmpty
            }
        }
        check(mined) { "mining rig never produced a mined stack" }
    }
}