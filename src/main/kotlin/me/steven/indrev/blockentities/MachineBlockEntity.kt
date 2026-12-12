package me.steven.indrev.blockentities

import me.steven.indrev.IREnergyStorage
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.api.machines.TransferMode
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.api.sideconfigs.SideConfiguration
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.components.*
import me.steven.indrev.components.multiblock.MultiBlockComponent
import me.steven.indrev.config.IConfig
import me.steven.indrev.config.IRConfig
import me.steven.indrev.items.upgrade.Enhancer
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.bucket
import me.steven.indrev.utils.transferEnergy
import me.steven.indrev.utils.transferFluids
import me.steven.indrev.utils.transferItems
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.client.Minecraft
import net.minecraft.world.WorldlyContainer
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.storage.ValueInput
import kotlin.collections.set

abstract class MachineBlockEntity<T : IConfig>(val tier: Tier, val registry: MachineRegistry, pos: BlockPos, state: BlockState)
    : BaseMachineBlockEntity(registry.blockEntityType(tier), pos, state) {

    val validConnections = Direction.values().toMutableList()

    override var guiSyncableComponent: GuiSyncableComponent? = GuiSyncableComponent()

    var energy: Long by autosync(ENERGY_ID, 0L) { value ->
        when (tier) {
            Tier.CREATIVE -> energyCapacity
            else -> value.coerceIn(0, energyCapacity)
        }
    }

    var inventoryComponent: InventoryComponent? = null
    var temperatureComponent: TemperatureComponent? = null
    var fluidComponent: FluidComponent? = null
    var multiblockComponent: MultiBlockComponent? = null
    var enhancerComponent: EnhancerComponent? = null

    var itemTransferCooldown = 0

    var workingState: Boolean = false
        set(value) {
            val update = value != field
            field = value
            if (update && level?.isClientSide == false)
                GlobalStateController.update(level!!, worldPosition, value)
        }
        get() {
            if (level?.isClientSide == true && GlobalStateController.workingStateTracker.contains(worldPosition.asLong())) {
                Minecraft.getInstance().execute { field = GlobalStateController.workingStateTracker.remove(worldPosition.asLong()) }
            }
            return field
        }

    var ticks = 0

    @Suppress("UNCHECKED_CAST")
    val config: T by lazy { registry.config(tier) as T }

    open val maxInput: Long = tier.io
    open val maxOutput: Long = tier.io
    open val energyCapacity: Long get() = config.maxEnergyStored + (IRConfig.upgrades.bufferUpgradeModifier * (enhancerComponent?.getCount(Enhancer.BUFFER) ?: 0))

    init {
        trackLong(MAX_ENERGY_ID) { energyCapacity }
    }

    open val storage = MachineEnergyStorage()

    protected open fun machineTick() {}

    @Environment(EnvType.CLIENT)
    open fun machineClientTick() {}

    fun tick() {
        inventoryComponent?.run { enhancerComponent?.updateEnhancers(inventory) }
        ticks++
        multiblockComponent?.tick(level!!, worldPosition, blockState)
        if (multiblockComponent?.isBuilt(level!!, worldPosition, blockState) == false) return

        transferEnergy()
        transferItems()
        transferFluids()

        machineTick()
        if (isMarkedForUpdate) {
            setChanged()
            if (syncToWorld) sync()
            isMarkedForUpdate = false
        }
    }

    open fun getProcessingSpeed(): Double {
        return 1.0 + (IRConfig.upgrades.speedUpgradeModifier * (enhancerComponent?.getCount(Enhancer.SPEED) ?: 0))
    }

    open fun getEnergyCost(): Long = 0

    // internal consumption
    fun use(amount: Long): Boolean {
        val extracted = amount.coerceAtMost(energy)
        if (extracted == amount) {
            this.energy -= extracted
            return true
        }
        return false
    }

    fun canUse(amount: Long): Boolean {
        val extracted = amount.coerceAtMost(energy)
        return extracted == amount
    }

    override fun getContainer(state: BlockState, world: LevelAccessor, pos: BlockPos): WorldlyContainer =
        inventoryComponent?.inventory ?: error("$this has no inventory component")

    override fun isConfigurable(type: ConfigurationType): Boolean {
        return when (type) {
            ConfigurationType.ITEM -> inventoryComponent != null
                    && (inventoryComponent?.inventory?.inputSlots?.isNotEmpty() == true
                    || inventoryComponent?.inventory?.outputSlots?.isNotEmpty() == true)
            ConfigurationType.FLUID -> fluidComponent != null
            ConfigurationType.ENERGY -> false
        }
    }

    override fun applyDefault(state: BlockState, type: ConfigurationType, configuration: MutableMap<Direction, TransferMode>) {
        val direction = (state.block as MachineBlock).getFacing(state)
        when (type) {
            ConfigurationType.ITEM -> {
                configuration[direction.getClockWise()] = TransferMode.INPUT
                configuration[direction.getCounterClockWise()] = TransferMode.OUTPUT
            }
            ConfigurationType.ENERGY -> throw IllegalArgumentException("cannot apply energy configuration to $this")
            else -> return
        }
    }

    override fun getValidConfigurations(type: ConfigurationType): Array<TransferMode> {
        return when (type) {
            ConfigurationType.ITEM -> TransferMode.DEFAULT
            ConfigurationType.FLUID, ConfigurationType.ENERGY -> arrayOf(TransferMode.INPUT, TransferMode.OUTPUT, TransferMode.NONE)
        }
    }

    override fun getCurrentConfiguration(type: ConfigurationType): SideConfiguration {
        return when (type) {
            ConfigurationType.ITEM -> inventoryComponent!!.itemConfig
            ConfigurationType.FLUID -> fluidComponent!!.transferConfig
            ConfigurationType.ENERGY -> error("nope")
        }
    }

    override fun isFixed(type: ConfigurationType): Boolean = false

    open fun getFluidTransferRate(): Long = when (tier) {
        Tier.MK1 -> bucket / 3
        Tier.MK2 -> bucket * 2 / 3
        else -> bucket
    }

    override fun fromTag(tag: CompoundTag) {
        inventoryComponent?.readNbt(tag)
        inventoryComponent?.run { enhancerComponent?.updateEnhancers(inventory) }
        temperatureComponent?.readNbt(tag)
        fluidComponent?.fromTag(tag)
        multiblockComponent?.readNbt(tag)
        energy = tag.getLong("Energy").orElse(0L)
        // Persist the working state: the change-only state packet can miss the first server tick
        // after a world load (the server ticks before the client is ready and never re-sends
        // while the state stays true), so a client loading a chunk with an already-running
        // machine (mining rig screen, machine glows) would show it as idle forever.
        workingState = tag.getBoolean("WorkingState").orElse(false)
    }

    override fun toTag(tag: CompoundTag) {
        tag.putLong("Energy", energy)
        inventoryComponent?.writeNbt(tag)
        temperatureComponent?.writeNbt(tag)
        fluidComponent?.toTag(tag)
        multiblockComponent?.writeNbt(tag)
        tag.putBoolean("WorkingState", workingState)
    }

    override fun fromClientTag(tag: CompoundTag) {
        // Chunk packets and BE update packets serialize via getUpdateTag ("#c"), NOT the full
        // world-save tag, so the client only ever runs fromClientTag. Sync workingState here:
        // the change-only state packet is never re-sent while the state stays true, so a client
        // loading a chunk with an already-running machine would show it idle forever otherwise.
        workingState = tag.getBoolean("WorkingState").orElse(false)
    }

    override fun toClientTag(tag: CompoundTag) {
        tag.putBoolean("WorkingState", workingState)
    }

    // Subclasses frequently override toClientTag/fromClientTag without calling super, so also
    // write/read WorkingState at the getUpdateTag/loadAdditional level to cover every machine.
    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag {
        val tag = super.getUpdateTag(registries)
        tag.getCompoundOrEmpty("indrev_data").putBoolean("WorkingState", workingState)
        return tag
    }

    override fun loadAdditional(input: ValueInput) {
        super.loadAdditional(input)
        if (level?.isClientSide == true) {
            input.read("indrev_data", CompoundTag.CODEC).ifPresent {
                workingState = it.getBoolean("WorkingState").orElse(false)
            }
        }
    }

    open inner class MachineEnergyStorage : IREnergyStorage() {

        override fun getAmount(): Long = energy

        override fun setAmount(v: Long) {
            energy = v
        }

        override fun getCapacity(): Long = energyCapacity

        override fun getMaxExtract(side: Direction?): Long = maxOutput

        override fun getMaxInsert(side: Direction?): Long = maxInput

        override fun onFinalCommit() {
            super.onFinalCommit()
            markForUpdate()
        }
    }

    companion object {
        const val ENERGY_ID = 0
        const val MAX_ENERGY_ID = 1
        const val TEMPERATURE_ID = 2
        const val MAX_TEMPERATURE_ID = 3
    }
}