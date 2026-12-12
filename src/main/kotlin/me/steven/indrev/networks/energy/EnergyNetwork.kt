package me.steven.indrev.networks.energy

import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.blocks.machine.pipes.CableBlock
import me.steven.indrev.config.IRConfig
import me.steven.indrev.networks.Network
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.insert
import me.steven.indrev.utils.isLoaded
import me.steven.indrev.utils.transaction
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction
import net.minecraft.world.level.block.Block
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import team.reborn.energy.api.EnergyStorage
import java.util.*

open class EnergyNetwork(
    world: ServerLevel,
    val cables: MutableSet<BlockPos> = ObjectOpenHashSet(),
    val machines: MutableMap<BlockPos, EnumSet<Direction>> = Object2ObjectOpenHashMap()
) : Network(Type.ENERGY, world, cables, machines) {

    var tier = Tier.MK1

    val maxCableTransfer: Long
        get() = when (tier) {
            Tier.MK1 -> IRConfig.cables.cableMk1
            Tier.MK2 -> IRConfig.cables.cableMk2
            Tier.MK3 -> IRConfig.cables.cableMk3
            else -> IRConfig.cables.cableMk4
        }.toLong()

    val insertables = ObjectOpenHashSet<BlockPos>()

    var energy = 0L
    val capacity: Long get() = pipes.size * maxCableTransfer


    private val maxInputs = Object2LongOpenHashMap<EnergyStorage>()
    private val storages = mutableListOf<EnergyStorage>()

    override fun tick(world: ServerLevel) {
        var flow = 0L
        try {
            if (energy <= 0) return

            maxInputs.clear()
            storages.clear()

            insertables.forEach { pos ->
                if (world.isLoaded(pos)) {
                    machines[pos]?.forEach { dir ->
                        val storage = energyOf(world, pos, dir)
                        if (storage != null)
                            storages.add(storage)
                    }
                }
            }

            val totalInput = transaction { tx ->
                storages.sumOf { energyStorage ->
                    val maxInput = energyStorage.insert(MAX_VALUE, tx)
                    if (maxInput > 0)
                        maxInputs[energyStorage] = maxInput
                    maxInput
                }.toDouble()
            }

            if (totalInput <= 0) return

            transaction { tx ->
                storages.forEach { energyStorage ->
                    val maxInput = maxInputs.getLong(energyStorage)
                    if (maxInput <= 0) return@forEach

                    val toTransfer = ((maxInput / totalInput) * energy).toLong().coerceAtMost(maxCableTransfer).coerceAtMost(energy)

                    val transferred = energyStorage.insert(toTransfer, tx)
                    energy -= transferred
                    flow += transferred

                    if (energy <= 0) {
                        tx.commit()
                        return
                    }
                }

                tx.commit()
            }
        } finally {
            // Glow reflects recent energy FLOW (delivered to machines), not buffer content:
            // cables light up while charging a device, not when the buffer sits full/idle.
            updateGlowState(flow)
        }
    }

    // Last glow level synced to the cable BEs (quantized); only changes push an update.
    private var lastLevel: Float? = null

    /**
     * 26.2: cable glow brightness is proportional to the network's energy FLOW this tick
     * (energy delivered to machines), normalized against the cable tier's transfer capacity and
     * clamped to 0..1 — 0 is the cutoff (no glow). Quantized to 1/32 steps so a steady flow
     * syncs once instead of every tick. Flow is per-tick delivery, so charging devices light the
     * cables while full/idle buffers stay dark.
     */
    fun updateGlowState(flow: Long) {
        val quantized = if (IRConfig.cables.glowBinaryQuantization) {
            // Binary mode: no flow = 0, any flow = 1 — syncs only on on/off transitions, so
            // fluctuating flow never re-marks chunk sections every tick.
            if (flow > 0) 1f else 0f
        } else {
            Math.round((flow.toFloat() / maxCableTransfer).coerceIn(0f, 1f) * 32) / 32f
        }
        if (lastLevel == quantized) return
        lastLevel = quantized
        pipes.forEach { pos ->
            (world.getBlockEntity(pos) as? BasePipeBlockEntity)?.let { be ->
                be.energyFlow = quantized
                be.sync()
            }
        }
    }

    override fun appendPipe(block: Block, blockPos: BlockPos) {
        val cable = block as? CableBlock ?: return
        this.tier = cable.tier
        super.appendPipe(block, blockPos)
        // Force a re-sync next tick so a cable joining an already-active network picks up the glow.
        lastLevel = null
    }

    companion object {
        private const val MAX_VALUE = Long.MAX_VALUE - 1L
    }
}