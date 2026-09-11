package me.steven.indrev.blocks.machine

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
import me.steven.indrev.utils.screwdriver
import me.steven.indrev.utils.wrench
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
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
import net.minecraft.stats.Stats
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.world.level.block.Rotation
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
) : Block(settings), EntityBlock, WorldlyContainerHolder{

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? = registry.blockEntityType(tier).create(pos, state)

    override fun <T : BlockEntity?> getTicker(
        world: Level,
        state: BlockState?,
        type: BlockEntityType<T>?
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide)
            BlockEntityTicker { _, _, _, blockEntity -> (blockEntity as? MachineBlockEntity<*>)?.machineClientTick() }
        else
            BlockEntityTicker { _, _, _, blockEntity -> (blockEntity as? MachineBlockEntity<*>)?.tick() }
    }

    override fun use(
        state: BlockState?,
        world: Level,
        pos: BlockPos?,
        player: Player?,
        hand: InteractionHand?,
        hit: BlockHitResult?
    ): InteractionResult? {
        if (world.isClientSide) return InteractionResult.CONSUME
        val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return InteractionResult.FAIL
        if (blockEntity.fluidComponent != null) {
            val result = StorageUtil.move(ContainerItemContext.ofPlayerHand(player, hand).find(FluidStorage.ITEM), blockEntity.fluidComponent, { true }, Long.MAX_VALUE, null)
            if (result > 0) return InteractionResult.SUCCESS
        }
        val stack = player?.mainHandItem!!
        val item = stack.item
        if (item is IRMachineUpgradeItem) {
            return InteractionResult.PASS
        } else if (stack.`is`(IndustrialRevolution.WRENCH_TAG)) {
            return wrench(world, pos!!, state!!, blockEntity, player, stack)
        } else if (stack.`is`(IndustrialRevolution.SCREWDRIVER_TAG)) {
            return screwdriver(world, pos!!, state!!, blockEntity, player, stack)
        } else if (blockEntity.multiblockComponent != null
            && !blockEntity.multiblockComponent!!.isBuilt(world, pos!!, blockEntity.blockState, true)) {
            player.displayClientMessage(translatable("text.multiblock.not_built"), true)
            blockEntity.multiblockComponent?.toggleRender(player.isShiftKeyDown)
            blockEntity.setChanged()
            blockEntity.sync()
        } else if (screenHandler != null) {
            player.openMenu(IRScreenHandlerFactory(screenHandler, pos!!))
        } else return InteractionResult.PASS
        return InteractionResult.SUCCESS
    }

    @Suppress("DEPRECATION")
    override fun onRemove(state: BlockState, world: Level, pos: BlockPos, newState: BlockState, moved: Boolean) {
        val oldBlockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*>
        super.onRemove(state, world, pos, newState, moved)
        if (world.isClientSide) return

        if (newState.`is`(this)) {
            val oldFacing = getFacing(state)
            val newFacing = getFacing(newState)
            if (oldFacing == newFacing) return

            val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return
            val rotation = offset(oldFacing, newFacing)
            blockEntity.inventoryComponent?.run {
                update(EnumMap(itemConfig).clone(), itemConfig, rotation)
            }
            blockEntity.fluidComponent?.run {
                update(EnumMap(transferConfig).clone(), transferConfig, rotation)
            }
            if (blockEntity is LazuliFluxContainerBlockEntity) {
                update(EnumMap(blockEntity.transferConfig).clone(), blockEntity.transferConfig, rotation)
            }
            blockEntity.setChanged()
        } else if (oldBlockEntity?.inventoryComponent != null) {
            Containers.dropContents(world, pos, oldBlockEntity.inventoryComponent!!.inventory)
            world.updateNeighbourForOutputSignal(pos, this)
        }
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

    override fun playerDestroy(world: Level?, player: Player?, pos: BlockPos?, state: BlockState?, blockEntity: BlockEntity?, toolStack: ItemStack?) {
        player?.awardStat(Stats.BLOCK_MINED.get(this))
        player?.causeFoodExhaustion(0.005f)
        writeNbtComponents(world, player, pos, state, blockEntity, toolStack)
    }

    fun writeNbtComponents(world: Level?, player: Player?, pos: BlockPos?, state: BlockState?, blockEntity: BlockEntity?, toolStack: ItemStack?) {
        if (world is ServerLevel) {
            getDrops(state, world, pos, blockEntity, player, toolStack).forEach { stack ->
                val item = stack.item
                if (blockEntity is MachineBlockEntity<*> && item is BlockItem && item.block is MachineBlock) {
                    val itemIo = energyOf(stack)
                    if (itemIo != null) {
                        stack.orCreateTag.putLong("energy", blockEntity.energy)
                    }
                    val tag = stack.getOrCreateTagElement("MachineInfo")
                    val temperatureController = blockEntity.temperatureComponent
                    if (temperatureController != null)
                        tag.putDouble("Temperature", temperatureController.temperature)
                }
                popResource(world, pos, stack)
            }
            state!!.spawnAfterBreak(world, pos, toolStack, true)
        }
    }

    override fun setPlacedBy(world: Level?, pos: BlockPos, state: BlockState, placer: LivingEntity?, itemStack: ItemStack?) {
        super.setPlacedBy(world, pos, state, placer, itemStack)
        if (world?.isClientSide == true) return
        val blockEntity = world?.getBlockEntity(pos)
        if (blockEntity is MachineBlockEntity<*>) {
            val tag = itemStack?.getTagElement("MachineInfo")
            val temperatureController = blockEntity.temperatureComponent
            val itemIo = energyOf(itemStack)
            if (itemIo != null) {
                blockEntity.energy = itemIo.amount
            }
            if (temperatureController != null) {
                val temperature = tag?.getDouble("Temperature")
                if (temperature != null) temperatureController.temperature = temperature
            }
            ConfigurationType.values().forEach { type ->
                if (blockEntity.isConfigurable(type))
                    blockEntity.applyDefault(state, type, blockEntity.getCurrentConfiguration(type))
            }
            world.blockUpdated(pos, this)
            blockEntity.setChanged()
        }
    }

    override fun neighborChanged(
        state: BlockState?,
        world: Level?,
        pos: BlockPos?,
        block: Block?,
        fromPos: BlockPos?,
        notify: Boolean
    ) {
        val blockEntity = world?.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return

        blockEntity.validConnections.clear()
        blockEntity.validConnections.addAll(Direction.values())
    }

    open fun getFacing(state: BlockState): Direction = Direction.UP

    override fun getContainer(state: BlockState?, world: LevelAccessor?, pos: BlockPos?): WorldlyContainer? {
        val blockEntity = world?.getBlockEntity(pos) as? WorldlyContainerHolder ?: return null
        return blockEntity.getContainer(state, world, pos)
    }

    @Environment(EnvType.CLIENT)
    override fun animateTick(state: BlockState?, world: Level, pos: BlockPos, random: RandomSource?) {
        val blockEntity = world.getBlockEntity(pos) as? MachineBlockEntity<*> ?: return
        if (blockEntity.workingState) {
            val d = pos.x.toDouble() + 0.5
            val e = pos.y.toDouble() + 1.0
            val f = pos.z.toDouble() + 0.5
            world.addParticle(ParticleTypes.SMOKE, d, e, f, 0.0, 0.0, 0.0)
        }
    }
}
