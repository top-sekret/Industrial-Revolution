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
import net.minecraft.client.gui.screens.Screen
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
import net.minecraft.world.item.AxeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.tags.BlockTags
import net.minecraft.world.InteractionResult
import net.minecraft.ChatFormatting
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB
import net.minecraft.core.Direction
import net.minecraft.world.level.Level
import team.reborn.energy.api.EnergyStorage
import team.reborn.energy.api.base.SimpleBatteryItem
import team.reborn.energy.impl.SimpleItemEnergyStorageImpl
import java.util.*

class IRGamerAxeItem(
    material: net.minecraft.world.item.Tier,
    maxStored: Long,
    tier: Tier,
    attackDamage: Float,
    attackSpeed: Float,
    settings: Properties
) : AxeItem(material, attackDamage, attackSpeed, settings), IREnergyItem, IRModularItem<Module>, AttributeModifierProvider, CustomEnchantmentProvider {

    init {
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, maxStored, tier.io, tier.io) }, this)
    }

    override fun appendHoverText(
        stack: ItemStack,
        world: Level?,
        tooltip: MutableList<Component>,
        context: TooltipFlag?
    ) {
        if (Screen.hasShiftDown())
            getInstalledTooltip(getInstalled(stack), stack, tooltip)
        val active = stack.tag?.getBoolean("Active") ?: false
        tooltip.add(translatable("item.indrev.gamer_axe.tooltip.$active", literal("").append(IndustrialRevolutionClient.GAMER_AXE_TOGGLE_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY))
        tooltip.add(translatable("item.indrev.modular_item.tooltip", literal("").append(IndustrialRevolutionClient.MODULAR_CONTROLLER_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY))
    }

    override fun getBarColor(stack: ItemStack?): Int = getDurabilityBarColor(stack)

    override fun isBarVisible(stack: ItemStack?): Boolean = hasDurabilityBar(stack)

    override fun getBarWidth(stack: ItemStack?): Int = getDurabilityBarProgress(stack)

    override fun isEnchantable(stack: ItemStack?): Boolean = false

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        val modules = getInstalled(stack)
        return Optional.of(ModularTooltipData(handler.amount, handler.capacity, modules) { it.getLevel(stack) })
    }

    override fun useOn(context: UseOnContext?): InteractionResult {
        return InteractionResult.PASS
    }

    override fun getDestroySpeed(stack: ItemStack, state: BlockState?): Float {
        val speedMultiplier = MiningToolModule.EFFICIENCY.getLevel(stack) + 1
        return if (!isActive(stack) || (energyOf(stack)?.amount ?: 0) <= 0) 0f
        else 8f * speedMultiplier
    }

    override fun isFoil(stack: ItemStack?): Boolean {
        return stack?.tag?.getBoolean("Active") == true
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

    override fun hurtEnemy(stack: ItemStack, target: LivingEntity?, attacker: LivingEntity): Boolean {
        if (attacker !is Player) return false
        val level = GamerAxeModule.REACH.getLevel(stack)
        if (isActive(stack) && level > 0) {
            target?.level()?.getEntitiesOfClass(LivingEntity::class.java, AABB(target.blockPosition()).inflate(level.toDouble())) { true }?.forEach { entity ->
                if (unsafeUse(stack, 1)) {
                    attacker.resetAttackStrengthTicker()
                    attacker.attack(entity)
                }
            }
        }
        return unsafeUse(stack, 1)
    }

    override fun isValidRepairItem(stack: ItemStack?, ingredient: ItemStack?): Boolean = false

    override fun getCompatibleModules(itemStack: ItemStack): Array<Module> = GamerAxeModule.COMPATIBLE

    fun isActive(stack: ItemStack): Boolean {
        val tag = stack.orCreateTag ?: return false
        return tag.contains("Active") && tag.getBoolean("Active")
    }

    override fun inventoryTick(stack: ItemStack?, world: Level?, entity: Entity, slot: Int, selected: Boolean) {
        val tag = stack?.orCreateTag ?: return

        tickAnimations(stack)

        if (isActive(stack) && !unsafeUse(stack, 5)) {
            tag.putBoolean("Active", false)
        }
    }

    fun unsafeUse(stack: ItemStack, amount: Long): Boolean {
        val itemIo = energyOf(stack)!!
        if (itemIo.amount > amount) {
            SimpleBatteryItem.setStoredEnergyUnchecked(stack, itemIo.amount - amount)
            return true
        }
        return false
    }

    private fun tickAnimations(stack: ItemStack) {
        val tag = stack.orCreateTag
        if (!tag.contains("Active") || !tag.contains("Progress")) return
        val active = tag.getBoolean("Active")
        var progress = tag.getFloat("Progress")
        if (active && progress < 1) {
            progress += 0.12f
            if (progress >= 1)
                tag.putBoolean("Active", true)
        } else if (!active && progress > 0) {
            progress -= 0.12f
            if (progress <= 0)
                tag.putBoolean("Active", false)
        }
        tag.putFloat("Progress", progress.coerceIn(0f, 1f))
    }

    override fun getAttributeModifiers(
        itemStack: ItemStack,
        equipmentSlot: EquipmentSlot
    ): Multimap<Attribute, AttributeModifier> {
        val itemIo = energyOf(itemStack)
        if (!isActive(itemStack) || itemIo == null || itemIo.amount <= 0)
            return ImmutableMultimap.of()
        else if (equipmentSlot == EquipmentSlot.MAINHAND) {
            val builder = ImmutableMultimap.builder<Attribute, AttributeModifier>()
            builder.put(
                Attributes.ATTACK_DAMAGE,
                AttributeModifier(
                    ATTACK_DAMAGE_MODIFIER_ID,
                    "Tool modifier",
                    (itemStack.item as IRGamerAxeItem).attackDamage * (GamerAxeModule.SHARPNESS.getLevel(itemStack) / 2.0 + 1),
                    AttributeModifier.Operation.ADDITION
                )
            )
            builder.put(
                Attributes.ATTACK_SPEED,
                AttributeModifier(
                    ATTACK_SPEED_MODIFIER_ID,
                    "Tool modifier",
                    1.0,
                    AttributeModifier.Operation.ADDITION
                )
            )
            return builder.build()
        }
        return getDefaultAttributeModifiers(equipmentSlot)
    }

    override fun getLevel(enchantment: Enchantment, itemStack: ItemStack): Int {
        val module =
            when {
                Enchantments.MOB_LOOTING == enchantment -> GamerAxeModule.LOOTING
                Enchantments.FIRE_ASPECT == enchantment -> GamerAxeModule.FIRE_ASPECT
                else -> return 0
            }
        return module.getLevel(itemStack)
    }

    companion object {
        private val ATTACK_DAMAGE_MODIFIER_ID = UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF")
        private val ATTACK_SPEED_MODIFIER_ID = UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3")
    }

}