package me.steven.indrev.items.armor

import me.steven.indrev.registry.IRFluidRegistry
import me.steven.indrev.utils.bucket
import me.steven.indrev.utils.fluidVariantFromNbt
import me.steven.indrev.utils.toNbt
import me.steven.indrev.utils.transaction
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantItemStorage
import net.minecraft.world.entity.player.Player
import net.minecraft.world.Container
import net.minecraft.world.level.ItemLike
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.particles.ParticleTypes

interface JetpackHandler : ItemLike {

    val fluidFilter: (FluidVariant) -> Boolean
    val capacity: Long

    fun isUsable(stack: ItemStack): Boolean = true

    fun tickJetpack(stack: ItemStack, playerEntity: Player) {
        if (!playerEntity.jumping || !isActive(stack)) return
        val max = 0.5
        val vel = playerEntity.deltaMovement
        if (playerEntity.isFallFlying && useFuel(stack, playerEntity.inventory, 38)) {
            val facing = playerEntity.lookAngle
            playerEntity.deltaMovement = vel.scale(0.3).add(facing.scale(max))
        } else if (vel.y < max && useFuel(stack, playerEntity.inventory, 38)) {
            playerEntity.setDeltaMovement(vel.x, max.coerceAtMost(vel.y + 0.15), vel.z)
        } else return
        repeat(6) {
            playerEntity.level().addParticle(
                ParticleTypes.FLAME,
                playerEntity.x + (2 * playerEntity.random.nextGaussian() - 1) * 0.1,
                playerEntity.y,
                playerEntity.z + (2 * playerEntity.random.nextGaussian() - 1) * 0.1,
                0.0,
                -.5,
                0.0
            )
        }
    }

    fun getFuelStored(stack: ItemStack): ResourceAmount<FluidVariant> {
        val nbt = stack.components.getOrDefault(me.steven.indrev.components.IRDataComponents.JETPACK_FUEL, CompoundTag())
        if (nbt.isEmpty) return ResourceAmount(FluidVariant.blank(), 0)
        val variant = fluidVariantFromNbt(nbt)
        val amt = nbt.getLong("Amount").orElse(0L)
        return ResourceAmount(variant, amt)
    }

    private fun getConsumptionRatio(stack: ItemStack) = bucket / 81 / 3

    private fun useFuel(stack: ItemStack, inv: Container, slot: Int): Boolean {
        val consumption = getConsumptionRatio(stack)
        val storage = FluidStorage.ITEM.find(stack, ContainerItemContext.ofSingleSlot(ContainerStorage.of(inv, null).getSlot(slot)))
        transaction { tx ->
            val extracted = storage?.extract(FluidVariant.of(IRFluidRegistry.HYDROGEN_STILL), consumption, tx)
            return if (extracted == consumption) {
                tx.commit()
                true
            } else {
                tx.abort()
                false
            }
        }
    }
    fun isActive(stack: ItemStack) = stack.item is JetpackHandler && stack.components.getOrDefault(me.steven.indrev.components.IRDataComponents.JETPACK_ACTIVE, false)

    fun toggle(stack: ItemStack) {
        if (stack.item is JetpackHandler) {
            stack.set(me.steven.indrev.components.IRDataComponents.JETPACK_ACTIVE, !isActive(stack))
        }
    }


    class JetpackFluidStorage(val handler: JetpackHandler, ctx: ContainerItemContext) : SingleVariantItemStorage<FluidVariant>(ctx) {

        override fun getCapacity(variant: FluidVariant): Long = handler.capacity

        override fun getBlankResource(): FluidVariant = FluidVariant.blank()

        private fun fuelTag(variant: ItemVariant): CompoundTag? {
            return variant.components[me.steven.indrev.components.IRDataComponents.JETPACK_FUEL]
        }

        override fun getResource(currentVariant: ItemVariant): FluidVariant {
            val compound = fuelTag(currentVariant) ?: return blankResource
            return fluidVariantFromNbt(compound)
        }

        override fun getAmount(currentVariant: ItemVariant): Long {
            val compound = fuelTag(currentVariant) ?: return 0
            return compound.getLong("Amount").orElse(0L)
        }

        override fun getUpdatedVariant(
            currentVariant: ItemVariant,
            newResource: FluidVariant,
            newAmount: Long
        ): ItemVariant {
            val patch = net.minecraft.core.component.DataComponentPatch.builder()
            if (newAmount > 0 && !newResource.isBlank) {
                val fluidNbt = newResource.toNbt()
                fluidNbt.putLong("Amount", newAmount)
                patch.set(me.steven.indrev.components.IRDataComponents.JETPACK_FUEL, fluidNbt)
            } else {
                patch.remove(me.steven.indrev.components.IRDataComponents.JETPACK_FUEL)
            }
            return currentVariant.withComponents(patch.build())
        }

    }
}