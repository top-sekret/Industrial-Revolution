package me.steven.indrev.gametest

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.blockentities.laser.CapsuleBlockEntity
import me.steven.indrev.blockentities.laser.LaserBlockEntity
import me.steven.indrev.blockentities.storage.LazuliFluxContainerBlockEntity
import me.steven.indrev.blocks.machine.FacingMachineBlock
import me.steven.indrev.blocks.machine.LaserBlock
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.registry.IRFluidRegistry
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.energyOf
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction
import net.minecraft.core.Direction
import net.minecraft.world.item.Items
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.material.Fluids
import team.reborn.energy.api.EnergyStorage

/**
 * Generators and energy infrastructure: each test asserts the machine's working condition
 * (fuel present, day vs night, lava/methane in tank, multiblock state, sided energy IO).
 */
class GeneratorGameTest : MachineTestBase() {

    override fun test() {
        testCoalGenerator()
        testSolarGenerator()
        testBiomassGenerator()
        testHeatGenerator()
        testGasGenerator()
        testSteamTurbine()
        testLazuliFluxContainer()
        testChargePad()
        testLaser()
    }

    private fun testCoalGenerator() {
        val be = placeMachine(MachineRegistry.COAL_GENERATOR_REGISTRY)
        give(be, 2, Items.COAL, 8)
        waitFor("coal generator produces energy from coal", 200) { energy(be) > 0 }

        // condition: no fuel -> no generation
        val idle = placeMachine(MachineRegistry.COAL_GENERATOR_REGISTRY)
        waitServerTicks(100)
        check(energy(idle) == 0L) { "coal generator generated energy without fuel" }
    }

    private fun testSolarGenerator() {
        // condition: night -> no generation
        command("time set night")
        val mk1 = placeMachine(MachineRegistry.SOLAR_GENERATOR_REGISTRY, Tier.MK1)
        waitServerTicks(120) // let skyDarken settle
        check(energy(mk1) == 0L) { "solar generator produced energy at night" }

        // condition: day -> generation
        command("time set day")
        waitFor("solar mk1 generates during the day", 400) { energy(mk1) > 0 }

        val mk3 = placeMachine(MachineRegistry.SOLAR_GENERATOR_REGISTRY, Tier.MK3)
        waitFor("solar mk3 generates during the day", 400) { energy(mk3) > 0 }
    }

    private fun testBiomassGenerator() {
        val be = placeMachine(MachineRegistry.BIOMASS_GENERATOR_REGISTRY)
        give(be, 2, IRItemRegistry.BIOMASS, 8)
        waitFor("biomass generator produces energy from biomass", 200) { energy(be) > 0 }

        val idle = placeMachine(MachineRegistry.BIOMASS_GENERATOR_REGISTRY)
        waitServerTicks(100)
        check(energy(idle) == 0L) { "biomass generator generated energy without fuel" }
    }

    private fun testHeatGenerator() {
        val be = placeMachine(MachineRegistry.HEAT_GENERATOR_REGISTRY)
        // condition: lava in the tank ignites the generator; output ramps with temperature
        insertFluid(be, 0, FluidVariant.of(Fluids.LAVA), 81_000)
        waitFor("heat generator produces energy from lava", 800) { energy(be) > 0 }

        val idle = placeMachine(MachineRegistry.HEAT_GENERATOR_REGISTRY)
        waitServerTicks(100)
        check(energy(idle) == 0L) { "heat generator generated energy without lava" }
    }

    private fun testGasGenerator() {
        val be = placeMachine(MachineRegistry.GAS_BURNING_GENERATOR_REGISTRY)
        // methane: 20 250 per ignition (250 buckets), 60 ticks burn, ratio 128/t
        insertFluid(be, 0, FluidVariant.of(IRFluidRegistry.METHANE_STILL), 40_500)
        waitFor("gas generator produces energy from methane", 200) { energy(be) > 0 }

        val idle = placeMachine(MachineRegistry.GAS_BURNING_GENERATOR_REGISTRY)
        waitServerTicks(100)
        check(energy(idle) == 0L) { "gas generator generated energy without fuel" }
    }

    private fun testSteamTurbine() {
        // condition: the steam turbine only generates once its (huge) multiblock is built -
        // unbuilt, its tank is zeroed and tick() bails before generation. Full structure
        // coverage lives in the manual test world; here we assert the negative condition.
        val be = placeMachine(MachineRegistry.STEAM_TURBINE_REGISTRY)
        waitServerTicks(100)
        check(energy(be) == 0L) { "steam turbine generated energy without a built multiblock" }
    }

    private fun testLazuliFluxContainer() {
        val pos = nextPos()
        val state = MachineRegistry.LAZULI_FLUX_CONTAINER_REGISTRY.block(Tier.MK1).defaultBlockState()
            .setValue(FacingMachineBlock.FACING, Direction.NORTH) // the block defines FacingMachineBlock.FACING, not HORIZONTAL_FACING
        val be = placeMachineWithState(MachineRegistry.LAZULI_FLUX_CONTAINER_REGISTRY, Tier.MK1, pos, state)
        // setBlock bypasses setPlacedBy, so apply the side-config defaults manually (facing side = INPUT)
        compute {
            val lfc = level.getBlockEntity(pos) as? LazuliFluxContainerBlockEntity
                ?: error("no LazuliFluxContainerBlockEntity at $pos")
            lfc.applyDefault(level.getBlockState(pos), ConfigurationType.ENERGY, lfc.transferConfig)
        }

        val amount = compute { be.maxInput.coerceAtMost(1000L) } // MK1 caps inserts at 128/op
        val inserted = compute {
            val io = EnergyStorage.SIDED.find(level, be.blockPos, Direction.NORTH)
                ?: error("no sided energy storage on the NORTH face of the flux container")
            Transaction.openOuter().use { tx -> io.insert(amount, tx).also { tx.commit() } }
        }
        check(inserted > 0) { "flux container rejected the energy insert (inserted $inserted)" }
        waitFor("flux container stores inserted energy", 100) { energy(be) >= inserted }
    }

    private fun testChargePad() {
        val be = placeMachine(MachineRegistry.CHARGE_PAD_REGISTRY)
        give(be, 0, ItemStack(IRItemRegistry.BATTERY)) // 4096 capacity battery
        // sided exposure is DOWN-only, insert-only
        val inserted = compute {
            val io = EnergyStorage.SIDED.find(level, be.blockPos, Direction.DOWN)
                ?: error("no sided energy storage on the DOWN face of the charge pad")
            Transaction.openOuter().use { tx -> io.insert(1000L, tx).also { tx.commit() } }
        }
        check(inserted > 0) { "charge pad rejected the energy insert (inserted $inserted)" }
        waitFor("battery charges on the pad", 200) { (energyOf(itemIn(be, 0))?.amount ?: 0) > 0 }
    }

    private fun testLaser() {
        val laserPos = nextPos()
        val baseState: BlockState = MachineRegistry.LASER_EMITTER_REGISTRY.block(Tier.MK4).defaultBlockState()
            .setValue(FacingMachineBlock.FACING, Direction.NORTH)
        setBlock(laserPos, baseState)
        val be = compute { level.getBlockEntity(laserPos) as LaserBlockEntity }

        // capsule receiver 4 blocks ahead, holding the recipe input (indrev:modular_core)
        val capsulePos = laserPos.relative(Direction.NORTH, 4)
        setBlock(capsulePos, IRBlockRegistry.CAPSULE_BLOCK.defaultBlockState())
        compute {
            val capsule = level.getBlockEntity(capsulePos) as? CapsuleBlockEntity
                ?: error("no capsule BE at $capsulePos")
            capsule.inventory[0] = ItemStack(IRItemRegistry.MODULAR_CORE)
        }
        // power last: neighbor updates reset POWERED from redstone
        setBlock(laserPos, baseState.setValue(LaserBlock.POWERED, true))
        power(be)

        val laserCost = compute { be.energy }
        check(laserCost > 0) { "laser not powered" }
        waitFor("laser burns energy into capsule progress", 200) {
            compute {
                val stack = (level.getBlockEntity(capsulePos) as? CapsuleBlockEntity)?.inventory?.get(0)
                    ?: return@compute false
                val progress = stack.components.getOrDefault(IRDataComponents.LASER_PROGRESS, 0.0) ?: 0.0
                progress > 0.0 && energy(be) < laserCost
            }
        }
    }
}