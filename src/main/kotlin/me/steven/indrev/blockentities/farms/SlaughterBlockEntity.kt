package me.steven.indrev.blockentities.farms

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.components.EnhancerComponent
import me.steven.indrev.config.BasicMachineConfig
import me.steven.indrev.inventories.inventory
import me.steven.indrev.items.upgrade.Enhancer
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.redirectDrops
import net.fabricmc.fabric.api.entity.FakePlayer
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.boss.wither.WitherBoss
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.entity.player.Player
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos

class SlaughterBlockEntity(tier: Tier, pos: BlockPos, state: BlockState) : AOEMachineBlockEntity<BasicMachineConfig>(tier, MachineRegistry.SLAUGHTER_REGISTRY, pos, state) {

    init {
        this.enhancerComponent = EnhancerComponent(
            intArrayOf(11, 12, 13, 14),
            arrayOf(Enhancer.SPEED, Enhancer.BUFFER, Enhancer.DAMAGE),
            this::getMaxCount
        )
        this.inventoryComponent = inventory(this) {
            input { slot = 1 }
            output { slots = intArrayOf(2, 3, 4, 5, 6, 7, 8, 9, 10) }
        }
    }

    override val maxInput: Long = config.maxInput
    override val maxOutput: Long = 0

    var cooldown = 0.0
    override var range = 5

    override fun machineTick() {
        if (level?.isClientSide == true) return
        val inventory = inventoryComponent?.inventory ?: return
        val enhancers = enhancerComponent!!.enhancers
        cooldown += getProcessingSpeed()
        if (cooldown < config.processSpeed) return
        val fakePlayer = FakePlayer.get(level as ServerLevel)
        val source = level!!.damageSources().playerAttack(fakePlayer)
        val mobs = level?.getEntitiesOfClass(LivingEntity::class.java, getWorkingArea()) { e -> e !is Player && e !is ArmorStand && !e.isDeadOrDying && !e.isInvulnerableTo(level as ServerLevel, source) && (e !is WitherBoss || e.invulnerableTicks <= 0) } ?: emptyList()
        if (mobs.isEmpty() || !canUse(getEnergyCost())) {
            workingState = false
            return
        } else workingState = true
        val swordStack = inventory.inputSlots.map { inventory.getItem(it) }.firstOrNull { it.has(DataComponents.WEAPON) }
        fakePlayer.inventory.selectedSlot = 0
        if (swordStack != null && !swordStack.isEmpty && swordStack.damageValue < swordStack.maxDamage) {
            val swordDamage = swordStack.get(DataComponents.ATTRIBUTE_MODIFIERS)?.modifiers()
                ?.firstOrNull { it.attribute().unwrapKey().orElse(null) == Attributes.ATTACK_DAMAGE.unwrapKey().orElse(null) }
                ?.modifier()?.amount()?.toFloat() ?: 1.0f
            use(getEnergyCost())
            mobs.forEach { mob ->
                swordStack.damageValue += 1
                if (swordStack.damageValue >= swordStack.maxDamage) swordStack.shrink(1)

                if (mob.isAlive) {
                    mob.redirectDrops(inventory) {
                        mob.hurtServer(level as ServerLevel, source, (swordDamage * Enhancer.getDamageMultiplier(enhancers)).toFloat())
                    }
                }
            }
        }
        fakePlayer.inventory.clearContent()
        cooldown = 0.0
    }

    override fun getEnergyCost(): Long {
        val speedEnhancers = (enhancerComponent!!.getCount(Enhancer.SPEED) * 2).coerceAtLeast(1)
        val dmgEnhancers = (enhancerComponent!!.getCount(Enhancer.DAMAGE) * 8).coerceAtLeast(1)
        return config.energyCost * speedEnhancers * dmgEnhancers
    }

    fun getMaxCount(enhancer: Enhancer): Int {
        return when (enhancer) {
            Enhancer.SPEED, Enhancer.DAMAGE -> return 1
            Enhancer.BUFFER -> 4
            else -> 1
        }
    }
}