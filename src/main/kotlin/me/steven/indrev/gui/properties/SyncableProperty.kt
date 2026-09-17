package me.steven.indrev.gui.properties

import me.steven.indrev.components.DefaultSyncableObject
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.network.RegistryFriendlyByteBuf
import kotlin.reflect.KProperty

abstract class SyncableProperty<T>(val id: Int, val defaultValue: T, val setter: (T) -> T = { it }) : DefaultSyncableObject() {

    open var value = defaultValue

    fun set(value: Any?) {
        this.value = value as T
    }

    operator fun getValue(thisRef: Any?, property: KProperty<*>): T {
        return value
    }

    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        val before = this.value
        this.value = setter(value)
        markDirty { before != value }
    }
}

object NullSyncableProperty : SyncableProperty<Int>(-1, -1, { it }) {
    override fun toPacket(buf: RegistryFriendlyByteBuf) {
    }

    override fun fromPacket(buf: RegistryFriendlyByteBuf) {
    }
}

open class IntSyncableProperty(id: Int, defaultValue: Int, setter: (Int) -> Int = { it }) : SyncableProperty<Int>(id, defaultValue, setter) {

    @Environment(EnvType.CLIENT)
    override fun fromPacket(buf: RegistryFriendlyByteBuf) {
        value = buf.readInt()
    }

    override fun toPacket(buf: RegistryFriendlyByteBuf) {
        buf.writeInt(value)
    }
}

open class LongSyncableProperty(id: Int, defaultValue: Long, setter: (Long) -> Long = { it }) : SyncableProperty<Long>(id, defaultValue, setter) {

    @Environment(EnvType.CLIENT)
    override fun fromPacket(buf: RegistryFriendlyByteBuf) {
        value = buf.readLong()
    }

    override fun toPacket(buf: RegistryFriendlyByteBuf) {
        buf.writeLong(value)
    }
}

open class DoubleSyncableProperty(id: Int, defaultValue: Double, setter: (Double) -> Double = { it }) : SyncableProperty<Double>(id, defaultValue, setter) {

    @Environment(EnvType.CLIENT)
    override fun fromPacket(buf: RegistryFriendlyByteBuf) {
        value = buf.readDouble()
    }

    override fun toPacket(buf: RegistryFriendlyByteBuf) {
        buf.writeDouble(value)
    }
}

open class BooleanSyncableProperty(id: Int, defaultValue: Boolean, setter: (Boolean) -> Boolean = { it }) : SyncableProperty<Boolean>(id, defaultValue, setter) {

    @Environment(EnvType.CLIENT)
    override fun fromPacket(buf: RegistryFriendlyByteBuf) {
        value = buf.readBoolean()
    }

    override fun toPacket(buf: RegistryFriendlyByteBuf) {
        buf.writeBoolean(value)
    }
}

open class EnumSyncableProperty<T : Enum<T>>(id: Int, defaultValue: T, val values: Array<T>, setter: (T) -> T = { it }) : SyncableProperty<T>(id, defaultValue, setter) {

    @Environment(EnvType.CLIENT)
    override fun fromPacket(buf: RegistryFriendlyByteBuf) {
        value = values[buf.readInt()]
    }

    override fun toPacket(buf: RegistryFriendlyByteBuf) {
        buf.writeInt(value.ordinal)
    }
}