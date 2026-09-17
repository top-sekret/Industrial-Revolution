package me.steven.indrev.components

import com.mojang.serialization.Codec
import me.steven.indrev.utils.identifier
import net.minecraft.core.Registry
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.util.ExtraCodecs

object IRDataComponents {
    val LIST_TAG_CODEC: Codec<ListTag> = ExtraCodecs.NBT.xmap(
        { tag: Tag -> tag as? ListTag ?: ListTag() },
        { it }
    )

    /** Per-module levels selected on a modular tool (module key -> level). */
    val SELECTED_MODULES: DataComponentType<CompoundTag> = register(
        "selected_modules",
        DataComponentType.builder<CompoundTag>()
            .persistent(CompoundTag.CODEC)
            .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
            .build()
    )

    /** Positions blacklisted by the mining drill. */
    val BLACKLISTED_POSITIONS: DataComponentType<ListTag> = register(
        "blacklisted_positions",
        DataComponentType.builder<ListTag>()
            .persistent(LIST_TAG_CODEC)
            .networkSynchronized(ByteBufCodecs.TAG.map<ListTag>({ it as? ListTag ?: ListTag() }, { it }))
            .build()
    )

    /** Whether the gamer axe is active. */
    val GAMER_AXE_ACTIVE: DataComponentType<Boolean> = register(
        "gamer_axe_active",
        DataComponentType.builder<Boolean>()
            .persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .build()
    )

    /** Charge progress of the gamer axe. */
    val GAMER_AXE_PROGRESS: DataComponentType<Float> = register(
        "gamer_axe_progress",
        DataComponentType.builder<Float>()
            .persistent(Codec.FLOAT)
            .networkSynchronized(ByteBufCodecs.FLOAT)
            .build()
    )

    /** Whether the jetpack is active. */
    val JETPACK_ACTIVE: DataComponentType<Boolean> = register(
        "jetpack_active",
        DataComponentType.builder<Boolean>()
            .persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .build()
    )

    /** Data stored on data cards. */
    val CARD_DATA: DataComponentType<CompoundTag> = register(
        "card_data",
        DataComponentType.builder<CompoundTag>()
            .persistent(CompoundTag.CODEC)
            .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
            .build()
    )

    /** Fuel stored in jetpacks (fluid variant NBT + "Amount"). */
    val JETPACK_FUEL: DataComponentType<CompoundTag> = register(
        "jetpack_fuel",
        DataComponentType.builder<CompoundTag>()
            .persistent(CompoundTag.CODEC)
            .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
            .build()
    )

    /** Routing mode of the servo item. */
    val SERVO_MODE: DataComponentType<String> = register(
        "servo_mode",
        DataComponentType.builder<String>()
            .persistent(Codec.STRING)
            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            .build()
    )

    /** RGB color of dyed modular armor. */
    val ARMOR_COLOR: DataComponentType<Int> = register(
        "armor_color",
        DataComponentType.builder<Int>()
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build()
    )

    /** Tank contents carried by a picked-up tank block. */
    val TANK_DATA: DataComponentType<CompoundTag> = register(
        "tank_data",
        DataComponentType.builder<CompoundTag>()
            .persistent(CompoundTag.CODEC)
            .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
            .build()
    )

    /** Machine state carried by a picked-up machine block. */
    val MACHINE_INFO: DataComponentType<CompoundTag> = register(
        "machine_info",
        DataComponentType.builder<CompoundTag>()
            .persistent(CompoundTag.CODEC)
            .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
            .build()
    )

    /** Heliostat positions selected with the screwdriver. */
    val SELECTED_HELIOSTATS: DataComponentType<ListTag> = register(
        "selected_heliostats",
        DataComponentType.builder<ListTag>()
            .persistent(LIST_TAG_CODEC)
            .networkSynchronized(ByteBufCodecs.TAG.map<ListTag>({ it as? ListTag ?: ListTag() }, { it }))
            .build()
    )

    /** Recipe progress of the item sitting in a laser capsule. */
    val LASER_PROGRESS: DataComponentType<Double> = register(
        "laser_progress",
        DataComponentType.builder<Double>()
            .persistent(Codec.DOUBLE)
            .networkSynchronized(ByteBufCodecs.DOUBLE)
            .build()
    )

    private fun <T : Any> register(id: String, type: DataComponentType<T>): DataComponentType<T> =
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, identifier(id), type)
}
