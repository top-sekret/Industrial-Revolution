package me.steven.indrev.items.energy

import com.google.common.collect.ImmutableMultimap
import com.google.common.collect.Multimap
import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.api.AttributeModifierProvider
import me.steven.indrev.api.CustomEnchantmentProvider
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.gui.tooltip.modular.ModularTooltipData
import me.steven.indrev.tools.modular.GamerAxeModule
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
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.AxeItem
import net.minecraft.core.Holder
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ToolMaterial
import net.minecraft.world.item.component.CustomModelData
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.item.context.UseOnContext
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.tags.BlockTags
import net.minecraft.world.InteractionResult
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB
import net.minecraft.core.Direction
import net.minecraft.world.level.Level
import team.reborn.energy.api.EnergyStorage
import team.reborn.energy.api.base.SimpleEnergyItem
import team.reborn.energy.impl.SimpleItemEnergyStorageImpl
import java.util.*
import java.util.function.Consumer

class IRGamerAxeItem(
    material: ToolMaterial,
    maxStored: Long,
    tier: Tier,
    val attackDamage: Float,
    attackSpeed: Float,
    settings: Properties
) : AxeItem(material, attackDamage, attackSpeed, settings), IREnergyItem, IRModularItem<Module>, AttributeModifierProvider, CustomEnchantmentProvider {

    init {
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, maxStored, tier.io, tier.io) }, this)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: TooltipDisplay,
        builder: Consumer<Component>,
        tooltipFlag: TooltipFlag
    ) {
        val lines = mutableListOf<Component>()
        if (Minecraft.getInstance().hasShiftDown())
            getInstalledTooltip(getInstalled(stack), stack, lines)
        lines.add(translatable("item.indrev.gamer_axe.tooltip.${stack.components.getOrDefault(me.steven.indrev.components.IRDataComponents.GAMER_AXE_ACTIVE, false)}", literal("").append(IndustrialRevolutionClient.GAMER_AXE_TOGGLE_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY))
        lines.add(translatable("item.indrev.modular_item.tooltip", literal("").append(IndustrialRevolutionClient.MODULAR_CONTROLLER_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY))
        lines.forEach { builder.accept(it) }
    }

    override fun getBarColor(stack: ItemStack): Int {
        val remaining = stack.maxDamage - stack.damageValue
        return (remaining * 14 / stack.maxDamage).coerceIn(0, 13)
    }

    override fun isBarVisible(stack: ItemStack): Boolean = stack.isDamaged

    override fun getBarWidth(stack: ItemStack): Int {
        val remaining = stack.maxDamage - stack.damageValue
        return (remaining * 13 / stack.maxDamage).coerceAtMost(13)
    }

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        val modules = getInstalled(stack)
        return Optional.of(ModularTooltipData(handler.amount, handler.capacity, modules) { it.getLevel(stack) })
    }

    override fun useOn(context: UseOnContext): InteractionResult {
        return InteractionResult.PASS
    }

    override fun getDestroySpeed(stack: ItemStack, state: BlockState): Float {
        val speedMultiplier = MiningToolModule.EFFICIENCY.getLevel(stack) + 1
        return if (!isActive(stack) || (energyOf(stack)?.amount ?: 0) <= 0) 0f
        else 8f * speedMultiplier
    }

    override fun isFoil(stack: ItemStack): Boolean {
        return stack.components.getOrDefault(me.steven.indrev.components.IRDataComponents.GAMER_AXE_ACTIVE, false)
    }

    override fun mineBlock(
        stack: ItemStack,
        world: Level,
        state: BlockState,
        pos: BlockPos,
        miner: LivingEntity
    ): Boolean {
        if (!isActive(stack) || miner !is Player) return false
        val canStart = unsafeUse(stack, 1)
        if (canStart && !miner.isShiftKeyDown && state.`is`(BlockTags.LOGS)) {
            val scanned = mutableSetOf<BlockPos>()
            Direction.values().forEach { dir ->
                scanTree(scanned, world, stack, pos.relative(dir))
            }
        }
        return canStart
    }

    fun scanTree(scanned: MutableSet<BlockPos>, world: Level, stack: ItemStack, pos: BlockPos) {
        if (!scanned.add(pos)) return
        val state = world.getBlockState(pos)
        if (state.`is`(BlockTags.LOGS) || state.`is`(BlockTags.LEAVES)) {
            if (unsafeUse(stack, 1)) {
                world.destroyBlock(pos, true)
                if (scanned.size < 40)
                    Direction.values().forEach { dir ->
                        scanTree(scanned, world, stack, pos.relative(dir))
                    }
            }
        }
    }

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity, attacker: LivingEntity) {
        if (attacker !is Player) return
        val level = GamerAxeModule.REACH.getLevel(stack)
        if (isActive(stack) && level > 0) {
            target.level().getEntitiesOfClass(LivingEntity::class.java, AABB(target.blockPosition()).inflate(level.toDouble())) { true }.forEach { entity ->
                if (unsafeUse(stack, 1)) {
                    attacker.resetAttackStrengthTicker()
                    attacker.attack(entity)
                }
            }
        }
        unsafeUse(stack, 1)
    }

    override fun getCompatibleModules(itemStack: ItemStack): Array<Module> = GamerAxeModule.COMPATIBLE

    fun isActive(stack: ItemStack): Boolean {
        return stack.components.getOrDefault(me.steven.indrev.components.IRDataComponents.GAMER_AXE_ACTIVE, false)
    }

    override fun inventoryTick(stack: ItemStack, level: ServerLevel, entity: Entity, slot: EquipmentSlot?) {
        tickAnimations(stack)

        if (isActive(stack) && !unsafeUse(stack, 5)) {
            stack.set(me.steven.indrev.components.IRDataComponents.GAMER_AXE_ACTIVE, false)
        }
    }

    fun unsafeUse(stack: ItemStack, amount: Long): Boolean {
        val itemIo = energyOf(stack)!!
        if (itemIo.amount > amount) {
            SimpleEnergyItem.setStoredEnergyUnchecked(stack, itemIo.amount - amount)
            return true
        }
        return false
    }

    private fun tickAnimations(stack: ItemStack) {
        val active = stack.components.getOrDefault(me.steven.indrev.components.IRDataComponents.GAMER_AXE_ACTIVE, false)
        var progress = stack.components.getOrDefault(me.steven.indrev.components.IRDataComponents.GAMER_AXE_PROGRESS, 0f)
        if (active && progress < 1) {
            progress += 0.12f
            if (progress >= 1)
                stack.set(me.steven.indrev.components.IRDataComponents.GAMER_AXE_ACTIVE, true)
        } else if (!active && progress > 0) {
            progress -= 0.12f
            if (progress <= 0)
                stack.set(me.steven.indrev.components.IRDataComponents.GAMER_AXE_ACTIVE, false)
        }
        val clamped = progress.coerceIn(0f, 1f)
        stack.set(me.steven.indrev.components.IRDataComponents.GAMER_AXE_PROGRESS, clamped)
        // drives the range_dispatch item model override (assets/indrev/items/gamer_axe.json)
        stack.set(DataComponents.CUSTOM_MODEL_DATA, CustomModelData(listOf(clamped), emptyList(), emptyList(), emptyList()))
    }

    override fun getAttributeModifiers(
        itemStack: ItemStack,
        equipmentSlot: EquipmentSlot
    ): Multimap<Holder<Attribute>, AttributeModifier> {
        val itemIo = energyOf(itemStack)
        if (!isActive(itemStack) || itemIo == null || itemIo.amount <= 0)
            return ImmutableMultimap.of()
        else if (equipmentSlot == EquipmentSlot.MAINHAND) {
            val builder = ImmutableMultimap.builder<Holder<Attribute>, AttributeModifier>()
            builder.put(
                Attributes.ATTACK_DAMAGE,
                AttributeModifier(
                    Item.BASE_ATTACK_DAMAGE_ID,
                    attackDamage * (GamerAxeModule.SHARPNESS.getLevel(itemStack) / 2.0 + 1),
                    AttributeModifier.Operation.ADD_VALUE
                )
            )
            builder.put(
                Attributes.ATTACK_SPEED,
                AttributeModifier(
                    Item.BASE_ATTACK_SPEED_ID,
                    1.0,
                    AttributeModifier.Operation.ADD_VALUE
                )
            )
            return builder.build()
        }
        return ImmutableMultimap.of()
    }

    override fun getLevel(enchantment: Enchantment, itemStack: ItemStack): Int {
        val module =
            when {
                Enchantments.LOOTING == enchantment -> GamerAxeModule.LOOTING
                Enchantments.FIRE_ASPECT == enchantment -> GamerAxeModule.FIRE_ASPECT
                else -> return 0
            }
        return module.getLevel(itemStack)
    }

}
