package me.steven.indrev.blockentities.farms

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.EnhancerComponent
import me.steven.indrev.components.autosync
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.inventories.inventory
import me.steven.indrev.items.upgrade.Enhancer
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.redirectDrops
import net.fabricmc.fabric.api.entity.FakePlayer
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.animal.Animal
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.core.BlockPos

class RancherBlockEntity(tier: Tier, pos: BlockPos, state: BlockState)
    : AOEMachineBlockEntity<BasicMachineConfig>(tier, MachineRegistry.RANCHER_REGISTRY, pos, state) {

    init {
        this.enhancerComponent = EnhancerComponent(intArrayOf(15, 16, 17, 18), Enhancer.DEFAULT, this::getMaxCount)
        this.inventoryComponent = inventory(this) {
            input { slots = intArrayOf(2, 3, 4, 5) }
            output { slots = intArrayOf(6, 7, 8, 9, 10, 11, 12, 13, 14) }
            coolerSlot = 1
        }
    }

    override val maxInput: Long = config.maxInput
    override val maxOutput: Long = 0

    var cooldown = 0.0
    override var range = 5
    var feedBabies: Boolean by autosync(FEED_BABIES_ID, true)
    var mateAdults: Boolean by autosync(MATE_ADULTS, true)
    var matingLimit: Int by autosync(MATING_LIMIT, 16)
    var killAfter: Int by autosync(KILL_AFTER, 8)

    override fun machineTick() {
        if (level?.isClientSide == true) return
        val inventory = inventoryComponent?.inventory ?: return
        cooldown += getProcessingSpeed()
        if (cooldown < config.processSpeed) return
        val animals = level?.getEntitiesOfClass(Animal::class.java, getWorkingArea()) { true } ?: emptyList()
        if (animals.isEmpty() || !canUse(getEnergyCost())) {
            workingState = false
            return
        } else workingState = true
        val swordStack = inventory.inputSlots.map { inventory.getItem(it) }.firstOrNull { it.has(DataComponents.WEAPON) }
        val fakePlayer = FakePlayer.get(level as ServerLevel)
        fakePlayer.inventory.selectedSlot = 0
        if (swordStack != null && !swordStack.isEmpty && swordStack.damageValue < swordStack.maxDamage) {
            val swordDamage = swordStack.get(DataComponents.ATTRIBUTE_MODIFIERS)?.modifiers()
                ?.firstOrNull { it.attribute().unwrapKey().orElse(null) == Attributes.ATTACK_DAMAGE.unwrapKey().orElse(null) }
                ?.modifier()?.amount()?.toFloat() ?: 1.0f
            val kill = filterAnimalsToKill(animals)
            if (kill.isNotEmpty()) use(getEnergyCost())
            kill.forEach { animal ->
                animal.redirectDrops(inventory) {
                    if (animal.isAlive && animal.hurtServer(level as ServerLevel, level!!.damageSources().playerAttack(fakePlayer), swordDamage)) {
                        swordStack.hurtAndBreak(1, fakePlayer, InteractionHand.MAIN_HAND)
                    }
                }
            }
        }
        for (animal in animals) {
            inventory.inputSlots.forEach { slot ->
                val stack = inventory.getItem(slot).copy()
                animal.redirectDrops(inventory) {
                    if (tryFeed(animals.size, animal, inventory.getItem(slot)).consumesAction()) return@redirectDrops
                    fakePlayer.inventory.selectedSlot = 8
                    fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, stack)
                    if (animal.mobInteract(fakePlayer, InteractionHand.MAIN_HAND).consumesAction())
                        use(getEnergyCost())
                    val inserted = inventory.output(fakePlayer.inventory.getItem(0))
                    val handStack = fakePlayer.getItemInHand(InteractionHand.MAIN_HAND)
                    if (!handStack.isEmpty && handStack.item != stack.item) {
                        inventory.output(handStack)
                        fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)
                    }
                    if (inserted)
                        inventory.setItem(slot, stack)
                    fakePlayer.inventory.clearContent()
                }
            }
        }
        fakePlayer.inventory.clearContent()
        cooldown = 0.0
    }

    private fun tryFeed(size: Int, animalEntity: Animal, stack: ItemStack): InteractionResult {
        val fakePlayer = FakePlayer.get(level as ServerLevel)
        if (animalEntity.isFood(stack)) {
            val breedingAge: Int = animalEntity.inLoveTime
            if (!level!!.isClientSide && breedingAge == 0 && animalEntity.canFallInLove() && size <= matingLimit && mateAdults) {
                stack.shrink(1)
                animalEntity.setInLove(fakePlayer)
            }
            if (animalEntity.isBaby && feedBabies) {
                stack.shrink(1)
                animalEntity.ageUp(((-breedingAge / 20f) * 0.1f).toInt(), true)
            }
            return InteractionResult.SUCCESS
        }
        return InteractionResult.PASS
    }

    private fun filterAnimalsToKill(entities: List<Animal>): List<Animal> {
        val adults = entities.filter { !it.isBaby }
        val types = adults.map { it.type }.associateWith { mutableListOf<Animal>() }
        adults.forEach { types[it.type]?.add(it) }
        return types.values.let { values ->
            values.map { animals -> animals.dropLast((animals.size - killAfter).coerceAtLeast(killAfter)) }
        }.flatten()
    }

    override fun getEnergyCost(): Long {
        val speedEnhancers = (enhancerComponent!!.getCount(Enhancer.SPEED) * 2).coerceAtLeast(1)
        return config.energyCost * speedEnhancers
    }

    fun getMaxCount(enhancer: Enhancer): Int {
        return when (enhancer) {
            Enhancer.SPEED -> return 1 
            Enhancer.BUFFER -> 4
            else -> 1
        }
    }

    override fun toTag(tag: CompoundTag) {
        super.toTag(tag)
        tag.putBoolean("feedBabies", feedBabies)
        tag.putBoolean("mateAdults", mateAdults)
        tag.putInt("matingLimit", matingLimit)
        tag.putInt("killAfter", killAfter)
    }

    override fun fromTag(tag: CompoundTag) {
        super.fromTag(tag)
        feedBabies = tag.getBoolean("feedBabies").orElse(true)
        mateAdults = tag.getBoolean("mateAdults").orElse(true)
        matingLimit = tag.getInt("matingLimit").orElse(16)
        killAfter = tag.getInt("killAfter").orElse(8)
    }

    companion object {
        const val FEED_BABIES_ID = 2
        const val MATE_ADULTS = 3
        const val MATING_LIMIT = 4
        const val KILL_AFTER = 5
    }
}