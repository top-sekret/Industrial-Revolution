package me.steven.indrev.items.energy

import me.steven.indrev.utils.sidedSuccess
import dev.draylar.magna.api.BlockFinder
import dev.draylar.magna.api.BlockProcessor
import dev.draylar.magna.api.MagnaTool
import dev.draylar.magna.api.reach.ReachDistanceHelper
import io.github.cottonmc.cotton.gui.client.CottonClientScreen
import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.api.CustomEnchantmentProvider
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.gui.screenhandlers.blockblacklister.BlockBlacklisterScreenHandler
import me.steven.indrev.gui.tooltip.modular.ModularTooltipData
import me.steven.indrev.tools.modular.DrillModule
import me.steven.indrev.tools.modular.IRModularItem
import me.steven.indrev.tools.modular.MiningToolModule
import me.steven.indrev.tools.modular.Module
import me.steven.indrev.utils.energyOf
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.client.Minecraft
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ToolMaterial
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.item.context.UseOnContext
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.ChatFormatting
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import java.util.*
import java.util.function.Consumer

class IRModularDrillItem(
    toolMaterial: ToolMaterial,
    tier: Tier,
    maxStored: Double,
    baseMiningSpeed: Float,
    settings: Properties
) : IRMiningDrillItem(toolMaterial, tier, maxStored, baseMiningSpeed, settings), MagnaTool, IRModularItem<Module>, CustomEnchantmentProvider {


    override fun getDestroySpeed(stack: ItemStack, state: BlockState): Float {
        val hasEnergy = (energyOf(stack)?.amount ?: 0) > 0
        val level = MiningToolModule.EFFICIENCY.getLevel(stack)
        var speedMultiplier = (level + 1) * 2
        if (level == 5) speedMultiplier *= 50
        return when {
            state.`is`(SUPPORTED_MATERIALS) && hasEnergy -> baseMiningSpeed + speedMultiplier.toFloat()
            !hasEnergy -> 0F
            else -> super.getDestroySpeed(stack, state)
        }
    }

    override fun appendHoverText(stack: ItemStack, context: Item.TooltipContext, display: TooltipDisplay, builder: Consumer<Component>, tooltipFlag: TooltipFlag) {
        val lines = mutableListOf<Component>()
        if (Minecraft.getInstance().hasShiftDown())
            getInstalledTooltip(getInstalled(stack), stack, lines)
        lines.add(
            translatable("item.indrev.modular_item.tooltip", literal("").append(
                IndustrialRevolutionClient.MODULAR_CONTROLLER_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(
                ChatFormatting.GRAY))
        lines.forEach { builder.accept(it) }
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand) ?: return InteractionResult.FAIL
        if (level.isClientSide && (DrillModule.CONTROLLED_DESTRUCTION.getLevel(stack) > 0 || DrillModule.MATTER_PROJECTOR.getLevel(stack) > 0)) {
            Minecraft.getInstance().gui.setScreen(object : CottonClientScreen(BlockBlacklisterScreenHandler()) {
                override fun isPauseScreen(): Boolean = false
            })
            return InteractionResult.SUCCESS
        }
        return InteractionResult.PASS
    }

    override fun useOn(context: UseOnContext): InteractionResult {
        if (DrillModule.MATTER_PROJECTOR.getLevel(context.itemInHand) <= 0) return InteractionResult.PASS

        val world = context.level
        val player = context.player!!
        val blockState = world.getBlockState(context.clickedPos)
        blockFinder.findPositions(world, context.player, getRadius(context.itemInHand)).forEach { pos ->

            val offset = pos.relative(context.clickedFace)
            if (world.getBlockState(offset).canBeReplaced()) {
                val stackToRemove = ItemStack(blockState.block)
                val slot = player.inventory.findSlotMatchingItem(stackToRemove)
                if (slot >= 0) {
                    val removed = player.inventory.removeItem(slot, 1)
                    if (removed.item == stackToRemove.item && removed.count == 1) {
                        world.setBlockAndUpdate(offset, blockState)
                    }
                } else if (player.isCreative) {
                    world.setBlockAndUpdate(offset, blockState)
                }
            }
        }
        return sidedSuccess(world.isClientSide)
    }

    override fun getBlockFinder(): BlockFinder {
        return object : BlockFinder {
            override fun findPositions(
                world: Level,
                playerEntity: Player,
                radius: Int,
                depth: Int
            ): MutableList<BlockPos> {
                val cameraPos = playerEntity.getEyePosition(1f)
                val rotation = playerEntity.getViewVector(1f)
                val reachDistance = ReachDistanceHelper.getReachDistance(playerEntity)
                val combined = cameraPos.add(rotation.x * reachDistance, rotation.y * reachDistance, rotation.z * reachDistance)
                val blockHitResult = world.clip(ClipContext(cameraPos, combined, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, playerEntity))

                val handStack = playerEntity.getItemInHand(InteractionHand.MAIN_HAND)

                val blocks = super.findPositions(world, playerEntity, radius, depth)

                val center = getCenterPosition(world, playerEntity, blockHitResult, handStack)

                filterBlacklistedBlocks(center, blockHitResult, playerEntity, handStack, blocks)

                return blocks
            }
        }
    }

    override fun getCompatibleModules(itemStack: ItemStack): Array<Module> = DrillModule.COMPATIBLE

    override fun getLevel(enchantment: Enchantment, itemStack: ItemStack): Int {
        val module =
            when {
                Enchantments.FORTUNE == enchantment -> DrillModule.FORTUNE
                Enchantments.SILK_TOUCH == enchantment -> DrillModule.SILK_TOUCH
                else -> return -1
            }
        return module.getLevel(itemStack)
    }

    override fun getRadius(stack: ItemStack): Int = DrillModule.RANGE.getLevel(stack)

    override fun playBreakEffects(): Boolean = false

    override fun getCenterPosition(
        world: Level,
        player: Player,
        blockHitResult: BlockHitResult,
        toolStack: ItemStack
    ): BlockPos {
        val pos = blockHitResult.blockPos
        val radius = getRadius(toolStack)
        return if (blockHitResult.direction.axis == Direction.Axis.Y || radius < 1) pos
        else pos.above(radius - 1)
    }

    override fun attemptBreak(
        world: Level?,
        pos: BlockPos?,
        player: Player,
        breakRadius: Int,
        processor: BlockProcessor?
    ): Boolean {
        val mainHandStack = player.mainHandItem
        return if (getRadius(mainHandStack) > 0)
            super.attemptBreak(world, pos, player, breakRadius, processor)
        else false
    }

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        val modules = getInstalled(stack)
        return Optional.of(ModularTooltipData(handler.amount, handler.capacity, modules) { it.getLevel(stack) })
    }

    companion object {
        fun filterBlacklistedBlocks(center: BlockPos, blockHitResult: BlockHitResult, playerEntity: Player, stack: ItemStack, blocks: MutableList<BlockPos>) {
            val blacklistedPositions = DrillModule.getBlacklistedPositions(stack)
            blocks.removeIf { pos ->

                var offset = pos.subtract(center)
                if (blockHitResult.direction.axis.isVertical) {
                    offset = BlockPos(offset.x, offset.z, offset.y)
                    if (playerEntity.direction.axis == Direction.Axis.Z) {
                        offset = BlockPos(offset.x * -playerEntity.direction.stepZ, offset.y * playerEntity.direction.stepZ, offset.z)
                    }
                    else if (playerEntity.direction.axis == Direction.Axis.X) {
                        offset = BlockPos(offset.y * playerEntity.direction.stepX, offset.x * playerEntity.direction.stepX, offset.z)
                    }
                } else if (blockHitResult.direction.axis == Direction.Axis.X) {
                    offset = BlockPos(offset.z * -blockHitResult.direction.stepX, offset.y, offset.x)
                } else if (blockHitResult.direction.axis == Direction.Axis.Z) {
                    offset = BlockPos(offset.x * blockHitResult.direction.stepZ, offset.y, offset.z)
                }

                blacklistedPositions.contains(offset)
            }

        }
    }
}