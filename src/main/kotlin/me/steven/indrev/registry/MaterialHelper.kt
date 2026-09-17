package me.steven.indrev.registry

import me.steven.indrev.utils.identifier
import me.steven.indrev.utils.itemSettings
import me.steven.indrev.utils.withId
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.*
import net.minecraft.world.item.equipment.ArmorType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.Registry
import net.minecraft.resources.Identifier
import net.minecraft.world.level.block.state.BlockBehaviour

class MaterialHelper(private val id: String, private val block: MaterialHelper.() -> Unit) {

    fun withItems(vararg variants: String): MaterialHelper {
        variants.forEach { variant ->
            val identifier = identifier("${id}_$variant")
            map[identifier] = { Registry.register(BuiltInRegistries.ITEM, identifier, Item(itemSettings("${id}_$variant"))) }
        }
        return this
    }

    fun withItem(): MaterialHelper {
        Registry.register(BuiltInRegistries.ITEM, identifier(id), Item(itemSettings(id)))
        return this
    }

    fun withOre(rawOre: Boolean = true, supplier: (BlockBehaviour.Properties) -> Block = { Block(it) }): MaterialHelper {
        val ore = supplier(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).requiresCorrectToolForDrops().strength(3f, 3f).withId("${id}_ore"))
        val identifier = identifier("${id}_ore")
        map[identifier] = {
            Registry.register(BuiltInRegistries.BLOCK, identifier, ore)
            Registry.register(BuiltInRegistries.ITEM, identifier, BlockItem(ore, itemSettings("${id}_ore")))
        }

        val deepslateOre = supplier(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_COAL_ORE).requiresCorrectToolForDrops().strength(3f, 3f).withId("deepslate_${id}_ore"))
        val deepslateId = identifier("deepslate_${id}_ore")
        map[deepslateId] = {
            Registry.register(BuiltInRegistries.BLOCK, deepslateId, deepslateOre)
            Registry.register(BuiltInRegistries.ITEM, deepslateId, BlockItem(deepslateOre, itemSettings("deepslate_${id}_ore")))
        }

        if (rawOre) {
            val rawOreBlock = supplier(BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_COPPER_BLOCK).requiresCorrectToolForDrops().strength(3f, 3f).withId("raw_${id}_block"))
            val rawOreId = identifier("raw_${id}")
            val rawOreBlockId = identifier("raw_${id}_block")
            map[rawOreId] = {
                Registry.register(BuiltInRegistries.BLOCK, rawOreBlockId, rawOreBlock)
                Registry.register(BuiltInRegistries.ITEM, rawOreBlockId, BlockItem(rawOreBlock, itemSettings("raw_${id}_block")))
                Registry.register(BuiltInRegistries.ITEM, rawOreId, Item(itemSettings("raw_${id}")))
            }
        }

        return this
    }

    fun withTools(pickaxe: Item, axe: Item, shovel: Item, sword: Item, hoe: Item) {
        map[identifier("${id}_pickaxe")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_pickaxe"), pickaxe)
        }
        map[identifier("${id}_axe")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_axe"), axe)
        }
        map[identifier("${id}_shovel")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_shovel"), shovel)
        }
        map[identifier("${id}_sword")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_sword"), sword)
        }
        map[identifier("${id}_hoe")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_hoe"), hoe)
        }
    }

    fun withArmor(material: me.steven.indrev.armor.IRArmorMaterial) {
        val armorMaterial = material.material
        map[identifier("${id}_helmet")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_helmet"), Item(itemSettings("${id}_helmet").humanoidArmor(armorMaterial, ArmorType.HELMET)))
        }
        map[identifier("${id}_chestplate")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_chestplate"), Item(itemSettings("${id}_chestplate").humanoidArmor(armorMaterial, ArmorType.CHESTPLATE)))
        }
        map[identifier("${id}_leggings")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_leggings"), Item(itemSettings("${id}_leggings").humanoidArmor(armorMaterial, ArmorType.LEGGINGS)))
        }
        map[identifier("${id}_boots")] = {
            Registry.register(BuiltInRegistries.ITEM, identifier("${id}_boots"), Item(itemSettings("${id}_boots").humanoidArmor(armorMaterial, ArmorType.BOOTS)))
        }
    }

    fun withBlock(): MaterialHelper {
        val block =
            Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().strength(5f, 6f).withId("${id}_block"))
        val id = identifier("${id}_block")
        map[id] = {
            Registry.register(BuiltInRegistries.BLOCK, id, block)
            Registry.register(BuiltInRegistries.ITEM, id, BlockItem(block, itemSettings("${this@MaterialHelper.id}_block")))
        }
        return this
    }

    fun register() = block()

    companion object {
        val map = HashMap<Identifier, () -> Unit>()

        fun register() {
            map.entries.sortedWith(
                compareBy<MutableMap.MutableEntry<Identifier, () -> Unit>> { id -> id.key.path.contains("ore") && !id.key.path.contains("purified") }
                    .then(compareBy { id -> id.key.path.contains("raw") })
                    .then(compareBy { id -> id.key.path.contains("block") })
                    .then(compareBy { id -> id.key.path.contains("ingot") })
                    .then(compareBy { id -> id.key.path.contains("chunk") })
                    .then(compareBy { id -> id.key.path.contains("dust") })
                    .then(compareBy { id -> id.key.path.contains("purified") })
                    .then(compareBy { id -> id.key.path.contains("plate") && !id.key.path.contains("chestplate") })
                    .then(compareBy { id -> id.key.path.contains("nugget") })
                    .then(compareBy<MutableMap.MutableEntry<Identifier, () -> Unit>> { id -> id.key.path.substring(0, id.key.path.indexOf("_")) }
                        .then(compareBy { id -> id.key.path.contains("sword") })
                        .then(compareBy { id -> id.key.path.contains("pickaxe") })
                        .then(compareBy { id -> id.key.path.contains("axe") && !id.key.path.contains("pickaxe") })
                        .then(compareBy { id -> id.key.path.contains("shovel") })
                        .then(compareBy { id -> id.key.path.contains("hoe") })
                        .then(compareBy { id -> id.key.path.contains("helmet") })
                        .then(compareBy { id -> id.key.path.contains("chestplate") })
                        .then(compareBy { id -> id.key.path.contains("leggings") })
                        .then(compareBy { id -> id.key.path.contains("boots") })
                    )
            ).asReversed().forEach { it.value() }
        }
    }
}
