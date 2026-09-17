package me.steven.indrev.blockentities.crafters

import it.unimi.dsi.fastutil.objects.Object2IntArrayMap
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.components.CraftingComponent
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.config.HeatMachineConfig
import me.steven.indrev.config.IRConfig
import me.steven.indrev.items.upgrade.Enhancer
import me.steven.indrev.recipes.IRecipeGetter
import me.steven.indrev.recipes.machines.IRRecipe
import me.steven.indrev.registry.MachineRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.item.crafting.SmeltingRecipe
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.registries.Registries
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.Vec3
import net.minecraft.world.level.Level
import java.util.function.IntBinaryOperator
import kotlin.math.floor

abstract class CraftingMachineBlockEntity<T : IRRecipe>(tier: Tier, registry: MachineRegistry, pos: BlockPos, state: BlockState) :
    MachineBlockEntity<BasicMachineConfig>(tier, registry, pos, state) {

    override val maxOutput: Long = 0

    private var currentRecipe: T? = null
    val usedRecipes = Object2IntOpenHashMap<Identifier>()
    abstract val type: IRecipeGetter<T>
    var craftingComponents = Array(1) { CraftingComponent(0, this) }
    var isSplitOn = false

    override fun machineTick() {
        ticks++
        craftingComponents.forEach { it.tick() }
        workingState = craftingComponents.any { it.isCrafting }
        if (ticks % 20 == 0 && isSplitOn) { splitStacks() }
    }

    override fun getProcessingSpeed(): Double {
        val isFullEfficiency = temperatureComponent?.isFullEfficiency() == true
        val baseSpeed = if (isFullEfficiency)
            ((config as? HeatMachineConfig)?.processTemperatureBoost ?: 1.0) * config.processSpeed
        else
            config.processSpeed
        return baseSpeed + (IRConfig.upgrades.speedUpgradeModifier * (enhancerComponent?.getCount(Enhancer.SPEED) ?: 0))
    }

    override fun getEnergyCost(): Long {
        val speedEnhancers = (enhancerComponent!!.getCount(Enhancer.SPEED) * 2).coerceAtLeast(1)
        return (if (temperatureComponent?.isFullEfficiency() == true) config.energyCost * 1.5
        else config.energyCost).toLong() * speedEnhancers
    }

    open fun getMaxCount(enhancer: Enhancer): Int {
        return when (enhancer) {
            Enhancer.SPEED -> return 1
            Enhancer.BUFFER -> 4
            else -> 1
        }
    }

    open fun splitStacks() {
        if (craftingComponents.size <= 1) return
        val inventory = inventoryComponent!!.inventory
        splitStacks(inventory.inputSlots)
    }

    fun splitStacks(inputSlots: IntArray) {
        if (craftingComponents.size <= 1) return
        val inventory = inventoryComponent!!.inventory
        val (item, sum) = inputSlots.associateStacks { inventory.getItem(it) }.maxByOrNull { it.value } ?: return
        if (sum <= 0) return

        val freeSlots = inputSlots.filter { inventory.fits(item, it) }
        var remaining = sum
        val slotsUsed = freeSlots.size.coerceAtMost(sum)
        val rem = sum % slotsUsed
        val isBelowLimit = slotsUsed > freeSlots.size
        val baseAmount = Math.floorDiv(sum, slotsUsed)
        freeSlots.forEachIndexed { index, slot ->
            if (isBelowLimit && index + 1 > slotsUsed) {
                inventory.setItem(slot, ItemStack.EMPTY)
                return@forEachIndexed
            }
            var set = baseAmount
            if (rem != 0 && rem > index && remaining > 0)
                set++
            if (index == slotsUsed - 1)
                set += remaining
            remaining -= set
            if (remaining < 0) set += remaining
            inventory.setItem(slot, ItemStack(item, set))
        }
    }

    private inline fun IntArray.associateStacks(transform: (Int) -> ItemStack): Map<Item, Int> {
        return associateToStacks(Object2IntArrayMap(5), transform)
    }

    private inline fun <M : Object2IntArrayMap<Item>> IntArray.associateToStacks(destination: M, transform: (Int) -> ItemStack): M {
        for (element in this) {
            val stack = transform(element)
            if (!stack.isEmpty && stack.components.isEmpty)
                destination.mergeInt(stack.item, stack.count, IntBinaryOperator { old, new -> old + new })
        }
        return destination
    }

    override fun fromTag(tag: CompoundTag) {
        val craftTags = tag.getList("craftingComponents").orElseGet { ListTag() }
        for (craftTag in craftTags) {
            val craft = craftTag as CompoundTag
            val index = craft.getInt("index").orElse(0)
            craftingComponents[index].readNbt(craft)
        }
        isSplitOn = tag.getBoolean("split").orElse(false)
        super.fromTag(tag)
    }

    override fun toTag(tag: CompoundTag) {
        val craftTags = ListTag()
        craftingComponents.forEachIndexed { index, crafting ->
            val craftTag = CompoundTag()
            craftTags.add(crafting.writeNbt(craftTag))
            craftTag.putInt("index", index)
        }
        tag.put("craftingComponents", craftTags)
        tag.putBoolean("split", isSplitOn)
        return super.toTag(tag)
    }

    @Suppress("UNCHECKED_CAST")
    fun dropExperience(player: Player) {
        val serverLevel = level as? ServerLevel ?: return
        val holders = mutableListOf<RecipeHolder<*>>()

        usedRecipes.forEach { (id, amount) ->
            val holder = serverLevel.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, id)).orElse(null) ?: return@forEach
            holders.add(holder)
            val recipe = holder.value()
            if (recipe is SmeltingRecipe)
                spawnOrbs(serverLevel, player.position(), amount, recipe.experience())
        }

        player.awardRecipes(holders)
        usedRecipes.clear()
    }

    private fun spawnOrbs(world: Level, pos: Vec3, amount: Int, experience: Float) {
        val xp = amount.toFloat() * experience
        var n = floor(xp).toInt()
        val decimal = xp % 1
        if (decimal != 0.0f && Math.random() < decimal.toDouble()) {
            ++n
        }
        ExperienceOrb.award(world as ServerLevel, pos, n)
    }
}