package me.steven.indrev.gametest

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.farms.AOEMachineBlockEntity
import me.steven.indrev.blockentities.farms.DirtOxygenatorBlockEntity
import me.steven.indrev.blockentities.farms.RancherBlockEntity
import me.steven.indrev.blocks.machine.FacingMachineBlock
import me.steven.indrev.registry.IRFluidRegistry
import me.steven.indrev.registry.MachineRegistry
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.EntityTypes
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.animal.Animal
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.phys.AABB

/**
 * Farm/AOE machines and their working conditions: chopper needs a log above, farmer needs a
 * mature crop + matching seed, slaughter/rancher need a mob in the AOE and a sword, fisher
 * needs adjacent water, the dirt oxygenator consumes inserted oxygen.
 */
class FarmMachineGameTest : MachineTestBase() {

    override fun test() {
        testChopper()
        testFarmer()
        testSlaughter()
        testRancher()
        testFisher()
        testDirtOxygenator()
    }

    private fun testChopper() {
        val pos = nextPos()
        val be = placeMachine(MachineRegistry.CHOPPER_REGISTRY, pos = pos)
        power(be)
        give(be, 2, Items.IRON_AXE) // axe slot
        setBlock(pos.above(), Blocks.OAK_LOG.defaultBlockState()) // log inside the AOE
        assertAnyOutput(be, 600)
        retire(be)
    }

    private fun testFarmer() {
        val pos = nextPos()
        val be = placeMachine(MachineRegistry.FARMER_REGISTRY, pos = pos)
        power(be)
        val cropPos = pos.offset(2, 0, 0) // farmer AOE is flat at machine level
        setBlock(cropPos, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE))
        give(be, inputSlots(be).first(), Items.WHEAT_SEEDS) // matching seed required
        assertAnyOutput(be, 600)
        retire(be)
    }

    private fun testSlaughter() {
        val pos = nextPos()
        val be = placeMachine(MachineRegistry.SLAUGHTER_REGISTRY, pos = pos)
        power(be)
        give(be, 1, Items.IRON_SWORD) // weapon slot
        spawnOnPlatform(EntityTypes.CHICKEN, pos)
        assertAnyOutput(be, 1200) // 4 hp, 1 dmg per 50t pass, plus spawn/wander slack
        retire(be) // a lingering slaughter AOE would reach into the rancher test
    }

    private fun testRancher() {
        val pos = nextPos()
        val be = placeMachine(MachineRegistry.RANCHER_REGISTRY, pos = pos)
        power(be)
        give(be, inputSlots(be).first(), Items.IRON_SWORD) // weapon slot drives the kill pass
        // filterAnimalsToKill keeps killAfter animals per type and kills the rest, so a lone
        // cow is never targeted; two cows with killAfter=1 kill exactly one.
        compute { (be as RancherBlockEntity).killAfter = 1 }
        spawnOnPlatform(EntityTypes.COW, pos)
        spawnOnPlatform(EntityTypes.COW, pos.offset(0, 0, 1))
        // a hurt cow panics and can leave its platform; NoAI + the re-pin below keep it in the AOE
        val mobCenter = pos.offset(2, 0, 2)
        val slots = outputSlots(be)
        try {
            server.waitFor({
                compute {
                    level.getEntitiesOfClass(Animal::class.java, AABB(pos).inflate(8.0, 12.0, 8.0))
                        .filter { it.isAlive }
                        .forEach { it.setPos(mobCenter.x + 0.5, mobCenter.y.toDouble(), mobCenter.z + 0.5) }
                    slots.any { !be.inventoryComponent!!.inventory.getItem(it).isEmpty }
                }
            }, 1500)
        } catch (e: AssertionError) {
            throw AssertionError("rancher produced no output; ${dumpMachine(be)}", e)
        }
        retire(be)
    }

    private fun testFisher() {
        val pos = nextPos()
        val be = placeMachine(MachineRegistry.FISHER_REGISTRY, pos = pos)
        power(be)
        give(be, 1, Items.FISHING_ROD) // rod slot
        setBlock(pos.offset(1, 0, 0), Blocks.WATER.defaultBlockState()) // adjacent water condition
        assertAnyOutput(be, 900) // 400t cycle
    }

    private fun testDirtOxygenator() {
        val pos = nextPos()
        val state = MachineRegistry.DIRT_OXYGENATOR_REGISTRY.block(Tier.MK1).defaultBlockState()
            .setValue(FacingMachineBlock.FACING, Direction.NORTH)
        val be = placeMachineWithState(MachineRegistry.DIRT_OXYGENATOR_REGISTRY, Tier.MK1, pos, state)
        power(be)
        // target = relative(FACING).above(): sapling on dirt survives and is bonemealable
        setBlock(pos.offset(0, 0, -1), Blocks.DIRT.defaultBlockState())
        setBlock(pos.offset(0, 1, -1), Blocks.OAK_SAPLING.defaultBlockState())
        compute {
            val oxygenator = level.getBlockEntity(pos) as? DirtOxygenatorBlockEntity
                ?: error("no DirtOxygenatorBlockEntity at $pos")
            val inserted = Transaction.openOuter().use { tx ->
                oxygenator.fluidInv.insert(FluidVariant.of(IRFluidRegistry.OXYGEN_STILL), 1000, tx).also { tx.commit() }
            }
            check(inserted > 0) { "oxygenator rejected oxygen insert" }
        }
        // the machine clears its tank on the next tick (oxygen consumed toward growth)
        waitServerTicks(5)
        check(compute { (level.getBlockEntity(pos) as DirtOxygenatorBlockEntity).fluidInv.amount } == 0L) {
            "dirt oxygenator did not consume the inserted oxygen"
        }
    }

    /** Spawns [type] on a stone platform beside the (floating) machine, slowed to a standstill
     *  so it cannot wander out of the AOE mid-test. */
    private fun spawnOnPlatform(type: EntityType<out Mob>, machinePos: BlockPos) {
        val mobPos = machinePos.offset(2, 0, 2)
        setBlock(mobPos.below(), Blocks.STONE.defaultBlockState())
        compute {
            val mob = type.create(level, EntitySpawnReason.MOB_SUMMONED)
                ?: error("cannot spawn $type (peaceful?)")
            mob.setPos(mobPos.x + 0.5, mobPos.y.toDouble(), mobPos.z + 0.5)
            mob.addEffect(MobEffectInstance(MobEffects.SLOWNESS, 100_000, 20, false, false))
            // No AI: a hurt cow panics and runs off its platform (and out of the AOE);
            // with AI disabled it just stands there until the machine kills it.
            mob.setNoAi(true)
            val added = level.addFreshEntity(mob)
            val present = level.getEntitiesOfClass(
                LivingEntity::class.java, AABB(mobPos).inflate(1.5, 1.5, 1.5)
            )
            check(added && mob in present) {
                "spawn verification failed for $type at $mobPos: addFreshEntity=$added, mobInLevel=${mob in present}"
            }
        }
    }
}