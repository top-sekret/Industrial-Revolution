package me.steven.indrev.blocks.machine

import net.minecraft.server.level.ServerPlayer
import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.api.machines.TransferMode
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.api.sideconfigs.SideConfiguration
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blockentities.storage.LazuliFluxContainerBlockEntity
import me.steven.indrev.config.IConfig
import me.steven.indrev.gui.IRScreenHandlerFactory
import me.steven.indrev.items.misc.IRMachineUpgradeItem
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.energyOf
import me.steven.indrev.utils.isItem
import me.steven.indrev.utils.screwdriver
import me.steven.indrev.utils.wrench
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import java.util.function.Consumer
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.WorldlyContainerHolder
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.server.level.ServerLevel
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.redstone.Orientation
import net.minecraft.world.InteractionHand
import net.minecraft.world.Containers
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import java.util.EnumMap

open class MachineBlock(
    val registry: MachineRegistry,
    settings: Properties,
    val tier: Tier,
    val config: IConfig?,
    private val screenHandler: ((Int, Inventory, ContainerLevelAccess) -> AbstractContainerMenu)?,
) : Block(settings), EntityBlock, WorldlyContainerHolder {

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? = registry.blockEntityType(tier).create(pos, state)

    override fun <T : BlockEntity> getTicker(
        world: Level,
        state: BlockState,
        type: BlockEntityType<T>
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide)
            BlockEntityTicker { _, _, _, blockEntity -> (blockEntity as? MachineBlockEntity<*>)?.machineClientTick() }
        else
            BlockEntityTicker { _, _, _, blockEntity -> (blockEntity as? MachineBlockEntity<*>)?.tick() }
    }

    override fun useItemOn(
        itemStack: ItemStack,
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult
    ): InteractionResult {
        if (world.isClientSide) return InteractionResult.CONSUME
        val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return InteractionResult.FAIL
        if (blockEntity.fluidComponent != null) {
            val result = StorageUtil.move(ContainerItemContext.ofPlayerHand(player, hand).find(FluidStorage.ITEM), blockEntity.fluidComponent, { true }, Long.MAX_VALUE, null)
            if (result > 0) return InteractionResult.SUCCESS
        }
        val stack = player.getItemInHand(hand)
        val item = stack.item
        if (item is IRMachineUpgradeItem) {
            return InteractionResult.PASS
        } else if (stack.isItem(IndustrialRevolution.WRENCH_TAG)) {
            return wrench(world, pos, state, blockEntity, player, stack)
        } else if (stack.isItem(IndustrialRevolution.SCREWDRIVER_TAG)) {
            return screwdriver(world, pos, state, blockEntity, player, stack)
        } else if (blockEntity.multiblockComponent != null
            && !blockEntity.multiblockComponent!!.isBuilt(world, pos, blockEntity.blockState, true)) {
            player.sendOverlayMessage(translatable("text.multiblock.not_built"))
            blockEntity.multiblockComponent?.toggleRender(player.isShiftKeyDown)
            blockEntity.setChanged()
            blockEntity.sync()
        } else if (screenHandler != null) {
            (player as? ServerPlayer)?.openMenu(IRScreenHandlerFactory(screenHandler, pos))
        } else return InteractionResult.PASS
        return InteractionResult.SUCCESS
    }

    override fun useWithoutItem(
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hit: BlockHitResult
    ): InteractionResult {
        if (world.isClientSide) return InteractionResult.CONSUME
        val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return InteractionResult.FAIL
        if (screenHandler != null) {
            (player as? ServerPlayer)?.openMenu(IRScreenHandlerFactory(screenHandler, pos))
            return InteractionResult.SUCCESS
        }
        return InteractionResult.PASS
    }

    /** Called by the wrench utility after rotating this block in place. */
    open fun onRotated(world: Level, pos: BlockPos, oldState: BlockState, newState: BlockState, blockEntity: BlockEntity?) {
        val oldFacing = getFacing(oldState)
        val newFacing = getFacing(newState)
        if (oldFacing == newFacing) return

        val be = blockEntity as? MachineBlockEntity<*> ?: return
        val rotation = offset(oldFacing, newFacing)
        be.inventoryComponent?.run {
            update(EnumMap(itemConfig).clone(), itemConfig, rotation)
        }
        be.fluidComponent?.run {
            update(EnumMap(transferConfig).clone(), transferConfig, rotation)
        }
        if (be is LazuliFluxContainerBlockEntity) {
            update(EnumMap(be.transferConfig).clone(), be.transferConfig, rotation)
        }
        be.setChanged()
    }

    private fun update(original: EnumMap<Direction, TransferMode>, config: SideConfiguration, rotation: Rotation) {
        Direction.values().forEach { side ->
            config[side] = original[rotation.rotate(side)]!!
        }
    }

    private fun offset(old: Direction, new: Direction): Rotation {
        return when (old) {
            new.getClockWise() -> Rotation.CLOCKWISE_90
            new.getCounterClockWise() -> Rotation.COUNTERCLOCKWISE_90
            new.opposite -> Rotation.CLOCKWISE_180
            else -> Rotation.NONE
        }
    }

    override fun playerDestroy(level: ServerLevel, player: ServerPlayer, pos: BlockPos, state: BlockState, blockEntity: BlockEntity?, destroyedWith: ItemStack) {
        player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(this))
        player.causeFoodExhaustion(0.005f)
        writeNbtComponents(level, player, pos, state, blockEntity, destroyedWith)
    }

    fun writeNbtComponents(world: Level?, player: Player?, pos: BlockPos?, state: BlockState?, blockEntity: BlockEntity?, toolStack: ItemStack?) {
        if (world is ServerLevel && state != null && pos != null) {
            getDrops(state, world, pos, blockEntity, player, toolStack ?: ItemStack.EMPTY).forEach { stack ->
                val item = stack.item
                if (blockEntity is MachineBlockEntity<*> && item is BlockItem && item.block is MachineBlock) {
                    val itemIo = energyOf(stack)
                    if (itemIo != null) {
                        stack.set(team.reborn.energy.api.EnergyStorage.ENERGY_COMPONENT, blockEntity.energy)
                    }
                    val tag = CompoundTag()
                    val temperatureController = blockEntity.temperatureComponent
                    if (temperatureController != null) {
                        tag.putDouble("Temperature", temperatureController.temperature)
                        stack.set(me.steven.indrev.components.IRDataComponents.MACHINE_INFO, tag)
                    }
                }
                popResource(world, pos, stack)
            }
            state.spawnAfterBreak(world, pos, toolStack ?: ItemStack.EMPTY, true)
        }
    }

    override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, by: LivingEntity?, itemStack: ItemStack) {
        super.setPlacedBy(level, pos, state, by, itemStack)
        if (level.isClientSide) return
        val blockEntity = level.getBlockEntity(pos)
        if (blockEntity is MachineBlockEntity<*>) {
            val tag = itemStack.components[me.steven.indrev.components.IRDataComponents.MACHINE_INFO]
            val temperatureController = blockEntity.temperatureComponent
            val itemIo = energyOf(itemStack)
            if (itemIo != null) {
                blockEntity.energy = itemIo.amount
            }
            if (temperatureController != null) {
                val temperature = tag?.getDouble("Temperature")?.orElse(null)
                if (temperature != null) temperatureController.temperature = temperature
            }
            ConfigurationType.values().forEach { type ->
                if (blockEntity.isConfigurable(type))
                    blockEntity.applyDefault(state, type, blockEntity.getCurrentConfiguration(type))
            }
            level.updateNeighborsAt(pos, this)
            blockEntity.setChanged()
        }
    }

    override fun neighborChanged(
        state: BlockState,
        world: Level,
        pos: BlockPos,
        block: Block,
        orientation: Orientation?,
        movedByPiston: Boolean
    ) {
        val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return

        blockEntity.validConnections.clear()
        blockEntity.validConnections.addAll(Direction.values())
    }

    open fun getFacing(state: BlockState): Direction = Direction.UP

    /** Extra tooltip lines for this machine's block item. */
    open fun appendExtraTooltip(builder: Consumer<Component>) {}

    override fun getContainer(state: BlockState, world: LevelAccessor, pos: BlockPos): WorldlyContainer {
        val blockEntity = world.getBlockEntity(pos) as? WorldlyContainerHolder ?: error("Block at $pos has no container")
        return blockEntity.getContainer(state, world, pos)
    }

    @Environment(EnvType.CLIENT)
    override fun animateTick(state: BlockState, world: Level, pos: BlockPos, random: RandomSource) {
        val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return
        if (blockEntity.workingState) {
            val d = pos.x.toDouble() + 0.5
            val e = pos.y.toDouble() + 1.0
            val f = pos.z.toDouble() + 0.5
            world.addParticle(ParticleTypes.SMOKE, d, e, f, 0.0, 0.0, 0.0)
        }
    }
}
