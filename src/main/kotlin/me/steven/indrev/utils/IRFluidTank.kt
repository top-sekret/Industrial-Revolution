package me.steven.indrev.utils

import me.steven.indrev.components.DefaultSyncableObject
import me.steven.indrev.components.FluidComponent
import me.steven.indrev.components.SyncableObject
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.RegistryFriendlyByteBuf

class IRFluidTank(val index: Int, val component: () -> FluidComponent) : SingleVariantStorage<FluidVariant>(), SyncableObject by DefaultSyncableObject() {

    val isEmpty: Boolean get() = variant.isBlank || amount == 0L
    val exposed = ExposedIRFluidTank()

    override fun getCapacity(variant: FluidVariant): Long = component().getTankCapacity(index)

    override fun getBlankVariant(): FluidVariant = FluidVariant.blank()

    fun toTag(): CompoundTag {
        val nbt = CompoundTag()
        nbt.put("variant", variant.toNbt())
        nbt.putLong("amt", amount)
        return nbt
    }

    /*fun render(faces: List<FluidRenderFace?>?, vcp: VertexConsumerProvider?, matrices: MatrixStack?) {
        if (!variant.isBlank)
            FluidKeys.get(variant.fluid).withAmount(FluidAmount.BUCKET).render(faces, vcp, matrices)
    }*/

    fun renderGuiRect(ctx: net.minecraft.client.gui.GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int) {
        if (!variant.isBlank) {
            renderInGui(ctx, variant, amount, capacity, x, y, width, height)
        }
    }

    override fun onFinalCommit() {
        super.onFinalCommit()
        component().syncable().markForUpdate()
        markDirty()
    }

    fun extract(amount: Long, act: Boolean = false): Long {
        Transaction.openOuter().use {
            val extracted = extract(variant, amount, it)
            if (act) it.commit() else it.abort()
            return extracted
        }
    }

    fun tryExtract(amount: Long): Boolean {
        Transaction.openOuter().use {
            val extracted = extract(variant, amount, it)
            it.abort()
            return extracted == amount
        }
    }

    fun insert(variant: FluidVariant, amount: Long, act: Boolean = false): Long {
        if (!this.variant.isBlank && variant != this.variant) return 0
        Transaction.openOuter().use {
            val inserted = insert(variant, amount, it)
            if (act) it.commit() else it.abort()
            return inserted
        }
    }

    fun tryInsert(variant: FluidVariant, amount: Long): Boolean {
        if (!this.variant.isBlank && variant != this.variant) return false
        Transaction.openOuter().use {
            val inserted = insert(variant, amount, it)
            it.abort()
            return inserted == amount
        }
    }

    override fun toPacket(buf: RegistryFriendlyByteBuf) {
        FluidVariant.PACKET_CODEC.encode(buf, variant)
        buf.writeLong(amount)
    }

    @Environment(EnvType.CLIENT)
    override fun fromPacket(buf: RegistryFriendlyByteBuf) {
        this.variant = FluidVariant.PACKET_CODEC.decode(buf)
        this.amount = buf.readLong()
    }

    fun fromTag(nbt: CompoundTag) {
        val variantTag = nbt.getCompound("variant").orElse(null) ?: return
        this.variant = fluidVariantFromNbt(variantTag)
        this.amount = nbt.getLong("amt").orElse(0L)
    }

    inner class ExposedIRFluidTank : SnapshotParticipant<ResourceAmount<FluidVariant>>(), SingleSlotStorage<FluidVariant> by this {
        override fun createSnapshot(): ResourceAmount<FluidVariant> = this@IRFluidTank.createSnapshot()

        override fun readSnapshot(snapshot: ResourceAmount<FluidVariant>) = this@IRFluidTank.readSnapshot(snapshot)

        override fun insert(resource: FluidVariant, maxAmount: Long, transaction: TransactionContext): Long {
            return if (component().inputTanks.contains(index) && component().isFluidValidForTank(index, resource))
                this@IRFluidTank.insert(resource, maxAmount, transaction)
            else 0
        }

        override fun extract(resource: FluidVariant, maxAmount: Long, transaction: TransactionContext): Long {
            return if (component().outputTanks.contains(index))
                this@IRFluidTank.extract(resource, maxAmount, transaction)
            else 0
        }

        override fun onFinalCommit() = this@IRFluidTank.onFinalCommit()
    }
}