package me.steven.indrev.inventories

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.components.InventoryComponent
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.core.Direction

class IRInventory(
    dsl: IRInventoryDSL,
    size: Int,
    val inputSlots: IntArray,
    val outputSlots: IntArray,
    val slotPredicate: (Int, ItemStack?, Direction?) -> Boolean = { _, _, _ -> true }
) : SimpleContainer(size), WorldlyContainer {

    var component: InventoryComponent? = null

    private var availableSlots = inputSlots.plus(outputSlots)
    val coolerSlot = dsl.coolerSlot
    private val maxCount = dsl.maxStackCount

    init {
        if (dsl.coolerSlot != null) availableSlots = availableSlots.plus(coolerSlot!!)
        availableSlots = availableSlots.distinct().toIntArray()
    }

    val coolerStack: ItemStack get() = if (coolerSlot == null) ItemStack.EMPTY else getItem(coolerSlot)

    override fun getSlotsForFace(var1: Direction): IntArray = availableSlots

    override fun canTakeItemThroughFace(slot: Int, stack: ItemStack, direction: Direction): Boolean =
        outputSlots.contains(slot) && component?.itemConfig?.get(direction)?.output == true

    override fun canPlaceItemThroughFace(slot: Int, stack: ItemStack, direction: Direction?): Boolean =
        (if (slot == coolerSlot) stack.`is`(IndustrialRevolution.COOLERS_TAG) else !stack.`is`(IndustrialRevolution.COOLERS_TAG)) &&
        (inputSlots.contains(slot) || slot == coolerSlot) && component?.itemConfig?.get(direction)?.input == true && slotPredicate(slot, stack, direction) || stack.isEmpty

    override fun getMaxStackSize(): Int = maxCount

    override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = slotPredicate(slot, stack, null) || stack.isEmpty

    override fun setChanged() {
        super.setChanged()
        component?.syncable?.markForUpdate()
    }

    fun fits(stack: Item, outputSlot: Int): Boolean {
        val outStack = getItem(outputSlot)
        if (outStack.isEmpty || (stack == outStack.item && outStack.components.isEmpty))
            return true
        return false
    }

    fun output(stack: ItemStack): Boolean {
        for (i in 0 until getContainerSize()) {
            val itemStack = getItem(i)
            if (canCombine(itemStack, stack)) {
                transfer(stack, itemStack)
                if (stack.isEmpty) {
                    return true
                }
            }
        }
        return addToOutputSlot(stack)
    }

    private fun canCombine(one: ItemStack, two: ItemStack): Boolean
            = one.item === two.item && ItemStack.matches(one, two)

    private fun transfer(source: ItemStack, target: ItemStack) {
        val i = this.maxStackSize.coerceAtMost(target.maxStackSize)
        val j = source.count.coerceAtMost(i - target.count)
        if (j > 0) {
            target.grow(j)
            source.shrink(j)
            setChanged()
        }
    }

    private fun addToOutputSlot(stack: ItemStack): Boolean {
        for (i in outputSlots) {
            val itemStack = getItem(i)
            if (itemStack.isEmpty) {
                setItem(i, stack.copy())
                stack.count = 0
                return true
            }
        }
        return false
    }
}
