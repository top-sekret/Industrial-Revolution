package me.steven.indrev.gametest

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.blockentities.storage.LazuliFluxContainerBlockEntity
import me.steven.indrev.blocks.machine.FacingMachineBlock
import me.steven.indrev.networks.energy.EnergyNetwork
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.energyNetworkState
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.block.Block

/**
 * Cable energy networks: strict conservation of flux (LazuliFluxContainer source -> cable buffer
 * -> machine sinks). The two-stage path is LFC.transferEnergy (machine-side, capped at the LFC
 * maxOutput) feeding the CableEnergyIo faces, then EnergyNetwork.tick fair-shares the cable
 * buffer into machine side storages. Every assertion checks source + sinks + residual cable
 * buffer == seeded amount, so duplication or voiding anywhere in the chain fails the test.
 */
class CableGameTest : MachineTestBase() {

    override fun test() {
        testSingleSinkConservation()
        testTwoSinkConservation()
        testNoSinkConservation()
    }

    private fun testSingleSinkConservation() {
        val base = anchor(16)
        val lfc = placeLfc(base) // faces NORTH (INPUT); cable touches the EAST (OUTPUT) side
        placeCable(base.east())
        placeCable(base.east(2))
        val machine = placeMachine(MachineRegistry.COMPRESSOR_REGISTRY, pos = base.east(3))

        val seed = minOf(5_000L, machineCapacity(machine))
        compute { machine.energy = 0 }
        compute { lfc.energy = seed }

        waitFor("compressor charges from the flux container through cables", 600) {
            energy(machine) >= seed && lfcEnergy(lfc) == 0L
        }
        val inMachine = energy(machine)
        val inLfc = lfcEnergy(lfc)
        val buffer = cableBuffer(base.east(2))
        check(inMachine == seed && inLfc == 0L && buffer == 0L) {
            "energy conservation violated: machine=$inMachine lfc=$inLfc cableBuffer=$buffer expected machine=$seed rest 0 (seeded $seed)"
        }
        me.steven.indrev.IndustrialRevolution.LOGGER.info("[gametest] CableGameTest: single sink: $seed flux conserved LFC->cable->machine (buffer drained)")
    }

    private fun testTwoSinkConservation() {
        val base = anchor(28)
        val lfc = placeLfc(base)
        val cable1 = base.east()
        placeCable(cable1)
        placeCable(base.east(2))
        placeCable(base.east(3))
        val m1 = placeMachine(MachineRegistry.COMPRESSOR_REGISTRY, pos = cable1.north())
        val m2 = placeMachine(MachineRegistry.COMPRESSOR_REGISTRY, pos = cable1.south())

        // seed = combined machine capacity: everything must end up in the sinks (buffer drains to 0)
        val seed = machineCapacity(m1) + machineCapacity(m2)
        compute { m1.energy = 0; m2.energy = 0; lfc.energy = seed }

        try {
            waitFor("flux container drains into the two-machine network", 600) { lfcEnergy(lfc) == 0L }
        } catch (e: AssertionError) {
            throw AssertionError("two-sink transfer stalled: lfc=${lfcEnergy(lfc)} m1=${energy(m1)} m2=${energy(m2)} buffer=${cableBuffer(cable1)} seeded=$seed", e)
        }
        val total = lfcEnergy(lfc) + energy(m1) + energy(m2) + cableBuffer(cable1)
        check(total == seed) {
            "energy conservation violated across two sinks: lfc=${lfcEnergy(lfc)} m1=${energy(m1)} m2=${energy(m2)} buffer=${cableBuffer(cable1)} total=$total seeded=$seed"
        }
        check(energy(m1) > 0 && energy(m2) > 0) {
            "fair-share distribution broke: m1=${energy(m1)} m2=${energy(m2)} (one sink never charged)"
        }
        me.steven.indrev.IndustrialRevolution.LOGGER.info("[gametest] CableGameTest: two sinks: $seed flux conserved (m1=${energy(m1)}, m2=${energy(m2)}, buffer=${cableBuffer(cable1)})")
    }

    private fun testNoSinkConservation() {
        val base = anchor(40)
        val lfc = placeLfc(base)
        repeat(3) { placeCable(base.east(it + 1)) }

        val seed = 5_000L
        compute { lfc.energy = seed }
        waitServerTicks(100) // LFC pushes into the dead-end cable buffer at <=128/t; nothing consumes
        val buffer = cableBuffer(base.east(3))
        val total = lfcEnergy(lfc) + buffer
        check(total == seed) {
            "energy conservation violated on a sink-less network: lfc=${lfcEnergy(lfc)} buffer=$buffer total=$total seeded=$seed"
        }
        check(buffer > 0) { "flux container never pushed into the cable network (buffer=$buffer) - conservation test would be vacuous" }
        me.steven.indrev.IndustrialRevolution.LOGGER.info("[gametest] CableGameTest: no sink: $seed flux conserved (lfc=${lfcEnergy(lfc)}, buffer=$buffer)")
    }

    // ---------- helpers ----------

    private fun anchor(z: Int): BlockPos = spawn.offset(0, 2, z)

    /** LFC facing NORTH (its INPUT side); place the cable on any other side (OUTPUT by default). */
    private fun placeLfc(pos: BlockPos): LazuliFluxContainerBlockEntity = compute {
        val state = MachineRegistry.LAZULI_FLUX_CONTAINER_REGISTRY.block(Tier.MK1).defaultBlockState()
            .setValue(FacingMachineBlock.FACING, Direction.NORTH)
        level.setBlock(pos, state, Block.UPDATE_ALL)
        val lfc = level.getBlockEntity(pos) as? LazuliFluxContainerBlockEntity
            ?: error("no LazuliFluxContainerBlockEntity at $pos")
        // setBlock bypasses setPlacedBy, so apply the side-config defaults manually
        lfc.applyDefault(level.getBlockState(pos), ConfigurationType.ENERGY, lfc.transferConfig)
        lfc
    }

    private fun placeCable(pos: BlockPos) =
        compute { level.setBlock(pos, IRBlockRegistry.CABLE_MK1.defaultBlockState(), Block.UPDATE_ALL) }

    private fun lfcEnergy(lfc: LazuliFluxContainerBlockEntity) = compute { lfc.energy }

    private fun machineCapacity(machine: me.steven.indrev.blockentities.MachineBlockEntity<*>) =
        compute { machine.energyCapacity }

    /** Residual energy sitting in the cable network buffer at [cablePos]; -1 if no network. */
    private fun cableBuffer(cablePos: BlockPos): Long = compute {
        val network = level.energyNetworkState.networksByPos[cablePos.asLong()] as? EnergyNetwork
            ?: error("no energy network at $cablePos")
        network.energy
    }
}