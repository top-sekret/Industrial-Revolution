package me.steven.indrev.blockentities.farms

import me.steven.indrev.blockentities.BaseBlockEntity
import me.steven.indrev.blocks.misc.BiomassComposterBlock
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.registry.IRFluidRegistry
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.bucket
import me.steven.indrev.utils.compostLayers
import me.steven.indrev.utils.fluidVariantFromNbt
import me.steven.indrev.utils.itemVariantFromNbt
import me.steven.indrev.utils.toNbt
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.ComposterBlock
import net.minecraft.world.level.material.Fluids
import net.minecraft.nbt.CompoundTag
import net.minecraft.core.BlockPos

class BiomassComposterBlockEntity(pos: BlockPos, state: BlockState) : BaseBlockEntity(IRBlockRegistry.BIOMASS_COMPOSTER_BLOCK_ENTITY, pos, state) {

    var ticks = 0
    var biomassLevel = 0
    val fluidInv = BiomassComposterFluidInv()
    val itemInv = BiomassComposterItemInv()

    companion object {
        fun tick(state: BlockState, blockEntity: BiomassComposterBlockEntity) {
            val vol = blockEntity.fluidInv
            if (blockEntity.isInProgress()) {
                blockEntity.ticks++
            }
            if (blockEntity.isReady() && state.getValue(BiomassComposterBlock.CLOSED) && vol.amount > 0 && vol.resource.isOf(Fluids.WATER)) {
                blockEntity.fluidInv.variant = FluidVariant.of(IRFluidRegistry.METHANE_STILL)
                blockEntity.reset()
            } else if (blockEntity.isReady() && !blockEntity.hasFluids()) {
                blockEntity.itemInv.amount = 1
                blockEntity.itemInv.variant = ItemVariant.of(IRItemRegistry.BIOMASS)
                blockEntity.reset()
            }

            blockEntity.doneInsertionThisTick = false
        }
    }

    private var doneInsertionThisTick = false

    private fun hasFluids() = !fluidInv.isResourceBlank && fluidInv.amount > 0

    fun isReady() = biomassLevel >= 7 && ticks >= getProgressTime()

    fun reset() {
        biomassLevel = 0
        ticks = 0
        setChanged()
        if (!level!!.isClientSide)
            sync()
    }

    fun isInProgress(): Boolean {
        return when {
            biomassLevel < 7 -> false
            blockState.getValue(BiomassComposterBlock.CLOSED) -> fluidInv.variant.isOf(Fluids.WATER)
            else -> !hasFluids()
        } && ticks < getProgressTime()
    }

    fun getProgressTime() = if (!blockState.getValue(BiomassComposterBlock.CLOSED)) 120 else 440

    inner class BiomassComposterFluidInv : SingleVariantStorage<FluidVariant>() {
        override fun canInsert(variant: FluidVariant): Boolean = variant.isOf(Fluids.WATER)

        override fun canExtract(variant: FluidVariant): Boolean = variant.isOf(IRFluidRegistry.METHANE_STILL)

        override fun getCapacity(variant: FluidVariant): Long = bucket

        override fun getBlankVariant(): FluidVariant = FluidVariant.blank()

      //  fun render(faces: List<FluidRenderFace?>?, vcp: VertexConsumerProvider?, matrices: MatrixStack?) {
          //  if (!variant.isBlank)
           //     FluidKeys.get(variant.fluid).withAmount(FluidAmount.BUCKET).render(faces, vcp, matrices)
       // }
    }

    inner class BiomassComposterItemInv : SingleVariantStorage<ItemVariant>() {

        override fun canInsert(variant: ItemVariant): Boolean =
            ItemStack(variant.item).has(DataComponents.COMPOSTABLE) && biomassLevel < 7 && !doneInsertionThisTick

        override fun insert(insertedVariant: ItemVariant, maxAmount: Long, transaction: TransactionContext): Long {
            StoragePreconditions.notBlankNotNegative(insertedVariant, maxAmount)

            if ((insertedVariant == variant || variant.isBlank) && canInsert(insertedVariant)) {

                val insertedAmount = maxAmount.coerceAtMost(getCapacity(insertedVariant) - amount)
                var actuallyInserted = 0L
                for (x in 0 until insertedAmount) {
                    // 26.3: compostability is a per-item weighted loot draw (0 or 1 layers);
                    // resolve once per inserted item to keep the old per-item chance semantics
                    if (ItemStack(insertedVariant.item).compostLayers(level) > 0) {
                        actuallyInserted++
                    }
                }
                if (insertedAmount > 0) {
                    updateSnapshots(transaction)
                    if (variant.isBlank) {
                        variant = insertedVariant
                        amount = actuallyInserted
                    } else {
                        amount += actuallyInserted
                    }
                    doneInsertionThisTick = true
                }
                return insertedAmount
            }

            return 0
        }

        override fun getCapacity(variant: ItemVariant): Long = 7 - biomassLevel.toLong()

        override fun canExtract(variant: ItemVariant): Boolean = variant.isOf(IRItemRegistry.BIOMASS)

        override fun getBlankVariant(): ItemVariant = ItemVariant.blank()
    }

    override fun toTag(tag: CompoundTag) {
        tag.putInt("ticks", ticks)
        tag.putInt("level", biomassLevel)
        tag.put("fluidVariant", fluidInv.variant.toNbt())
        tag.putLong("fluidAmt", fluidInv.amount)
        tag.put("itemVariant", itemInv.variant.toNbt())
        tag.putLong("itemAmt", itemInv.amount)
    }

    override fun fromTag(tag: CompoundTag) {
        ticks = tag.getInt("ticks").orElse(0)
        biomassLevel = tag.getInt("level").orElse(0)
        fluidInv.variant = fluidVariantFromNbt(tag.getCompoundOrEmpty("fluidVariant"))
        fluidInv.amount = tag.getLong("fluidAmt").orElse(0L)
        itemInv.variant = itemVariantFromNbt(tag.getCompoundOrEmpty("itemVariant"))
        itemInv.amount = tag.getLong("itemAmt").orElse(0L)
    }
}