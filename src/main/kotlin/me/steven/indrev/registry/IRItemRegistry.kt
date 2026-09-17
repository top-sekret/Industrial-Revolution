package me.steven.indrev.registry

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.armor.IRArmorMaterial
import me.steven.indrev.blocks.misc.NikoliteOreBlock
import me.steven.indrev.items.armor.*
import me.steven.indrev.items.energy.*
import me.steven.indrev.items.misc.*
import me.steven.indrev.items.upgrade.Enhancer
import me.steven.indrev.items.upgrade.IREnhancerItem
import me.steven.indrev.networks.EndpointData
import me.steven.indrev.tools.IRToolMaterial
import me.steven.indrev.tools.modular.ArmorModule
import me.steven.indrev.tools.modular.DrillModule
import me.steven.indrev.tools.modular.GamerAxeModule
import me.steven.indrev.tools.modular.MiningToolModule
import me.steven.indrev.utils.*
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.equipment.ArmorType
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ToolMaterial
import net.minecraft.world.item.component.TooltipDisplay
import java.util.function.Consumer
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.InteractionResult
import net.minecraft.ChatFormatting
import net.minecraft.world.item.Rarity
import net.minecraft.world.level.Level
import team.reborn.energy.api.EnergyStorage
import team.reborn.energy.impl.SimpleItemEnergyStorageImpl

@Suppress("MemberVisibilityCanBePrivate")
object IRItemRegistry {
    fun registerAll() {

        identifier("guide_book").item(GUIDE_BOOK)

        MaterialHelper("tin") {
            withItems("dust", "ingot", "plate", "nugget", "chunk", "purified_ore")
            withBlock()
            withOre()
            withTools(
                IRBasicPickaxe(IRToolMaterial.TIN.material, 1, -1.0f, itemSettings("tin_pickaxe")),
                IRBasicAxe(IRToolMaterial.TIN.material, 4.5f, -2.0f, itemSettings("tin_axe")),
                IRBasicShovel(IRToolMaterial.TIN.material, 1.5f, -0.7f, itemSettings("tin_shovel")),
                IRBasicSword(IRToolMaterial.TIN.material, 3, -1.5f, itemSettings("tin_sword")),
                IRBasicHoe(IRToolMaterial.TIN.material, 2, -0.5f, itemSettings("tin_hoe"))
            )
            withArmor(IRArmorMaterial.TIN)
        }.register()

        MaterialHelper("copper") {
            withItems("dust", "plate", "nugget", "chunk", "purified_ore")
            withTools(
                IRBasicPickaxe(IRToolMaterial.COPPER.material, 1, -1.0f, itemSettings("copper_pickaxe")),
                IRBasicAxe(IRToolMaterial.COPPER.material, 4.5f, -2.0f, itemSettings("copper_axe")),
                IRBasicShovel(IRToolMaterial.COPPER.material, 1.5f, -0.7f, itemSettings("copper_shovel")),
                IRBasicSword(IRToolMaterial.COPPER.material, 3, -1.5f, itemSettings("copper_sword")),
                IRBasicHoe(IRToolMaterial.COPPER.material, 2, -0.5f, itemSettings("copper_hoe"))
            )
            withArmor(IRArmorMaterial.COPPER)
        }.register()

        MaterialHelper("steel") {
            withItems("dust", "ingot", "plate", "nugget")
            withBlock()
            withTools(
                IRBasicPickaxe(IRToolMaterial.STEEL.material, 2, -1.8f, itemSettings("steel_pickaxe")),
                IRBasicAxe(IRToolMaterial.STEEL.material, 7f, -3.1f, itemSettings("steel_axe")),
                IRBasicShovel(IRToolMaterial.STEEL.material, 1.0f, -1.0f, itemSettings("steel_shovel")),
                IRBasicSword(IRToolMaterial.STEEL.material, 5, -2.0f, itemSettings("steel_sword")),
                IRBasicHoe(IRToolMaterial.STEEL.material, 3, -1.5f, itemSettings("steel_hoe"))
            )
            withArmor(IRArmorMaterial.STEEL)
        }.register()

        MaterialHelper("iron") { withItems("dust", "plate", "chunk", "purified_ore") }.register()

        MaterialHelper("netherite_scrap") { withItems("dust", "chunk", "purified_ore") }.register()

        MaterialHelper("nikolite") {
            withItems("dust", "ingot")
            withOre(false) { settings -> NikoliteOreBlock(settings) }
        }.register()

        MaterialHelper("enriched_nikolite") { withItems("dust", "ingot") }.register()

        MaterialHelper("diamond") { withItems("dust") }.register()

        MaterialHelper("gold") { withItems("dust", "plate", "chunk", "purified_ore") }.register()

        MaterialHelper("coal") { withItems("dust") }.register()

        MaterialHelper("sulfur") {
            withItems("dust")
        }.register()

        MaterialHelper("lead") {
            withItems("dust", "ingot", "plate", "nugget", "chunk", "purified_ore")
            withBlock()
            withOre()
            withTools(
                IRBasicPickaxe(IRToolMaterial.LEAD.material, 1, -1.0f, itemSettings("lead_pickaxe")),
                IRBasicAxe(IRToolMaterial.LEAD.material, 3.8f, -2.9f, itemSettings("lead_axe")),
                IRBasicShovel(IRToolMaterial.LEAD.material, 1.5f, -0.7f, itemSettings("lead_shovel")),
                IRBasicSword(IRToolMaterial.LEAD.material, 3, -1.5f, itemSettings("lead_sword")),
                IRBasicHoe(IRToolMaterial.LEAD.material, 2, -0.5f, itemSettings("lead_hoe"))
            )
            withArmor(IRArmorMaterial.LEAD)
        }.register()

        MaterialHelper("bronze") {
            withItems("dust", "ingot", "plate", "nugget")
            withBlock()
            withTools(
                IRBasicPickaxe(IRToolMaterial.BRONZE.material, 1, -1.0f, itemSettings("bronze_pickaxe")),
                IRBasicAxe(IRToolMaterial.BRONZE.material, 5f, -2.0f, itemSettings("bronze_axe")),
                IRBasicShovel(IRToolMaterial.BRONZE.material, 1.5f, -0.7f, itemSettings("bronze_shovel")),
                IRBasicSword(IRToolMaterial.BRONZE.material, 3, -1.5f, itemSettings("bronze_sword")),
                IRBasicHoe(IRToolMaterial.BRONZE.material, 2, -0.5f, itemSettings("bronze_hoe"))
            )
            withArmor(IRArmorMaterial.BRONZE)
        }.register()

        MaterialHelper("silver") {
            withItems("dust", "ingot", "plate", "nugget", "chunk", "purified_ore")
            withBlock()
            withOre()
            withTools(
                IRBasicPickaxe(IRToolMaterial.SILVER.material, 1, -1.0f, itemSettings("silver_pickaxe")),
                IRBasicAxe(IRToolMaterial.SILVER.material, 3.5f, -2.5f, itemSettings("silver_axe")),
                IRBasicShovel(IRToolMaterial.SILVER.material, 1.5f, -0.7f, itemSettings("silver_shovel")),
                IRBasicSword(IRToolMaterial.SILVER.material, 3, -1.5f, itemSettings("silver_sword")),
                IRBasicHoe(IRToolMaterial.SILVER.material, 2, -0.5f, itemSettings("silver_hoe"))
            )
            withArmor(IRArmorMaterial.SILVER)
        }.register()

        MaterialHelper("tungsten") {
            withItems("dust", "ingot", "plate", "nugget", "purified_ore")
            withBlock()
            withOre()
        }.register()

        MaterialHelper("electrum") {
            withItems("dust", "ingot", "plate", "nugget")
            withBlock()
        }.register()

        MaterialHelper.register()

        identifier("soot").item(SOOT)
        identifier("carbon_fiber_plate").item(DEFAULT_ITEM("carbon_fiber_plate"))
        identifier("carbon_fiber_rod").item(DEFAULT_ITEM("carbon_fiber_rod"))

        identifier("sawdust").item(DEFAULT_ITEM("sawdust"))

        identifier("hammer").item(HAMMER)

        identifier("stone_drill_head").item(STONE_DRILL_HEAD)
        identifier("iron_drill_head").item(IRON_DRILL_HEAD)
        identifier("diamond_drill_head").item(DIAMOND_DRILL_HEAD)
        identifier("netherite_drill_head").item(NETHERITE_DRILL_HEAD)

        identifier("mining_drill_mk1").item(MINING_DRILL_MK1)
        identifier("mining_drill_mk2").item(MINING_DRILL_MK2)
        identifier("mining_drill_mk3").item(MINING_DRILL_MK3)
        identifier("mining_drill_mk4").item(MINING_DRILL_MK4)

        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, 4000, Tier.MK1.io, Tier.MK1.io) }, MINING_DRILL_MK1)
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, 8000, Tier.MK2.io, Tier.MK2.io) }, MINING_DRILL_MK2)
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, 16000, Tier.MK3.io, Tier.MK3.io) }, MINING_DRILL_MK3)
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, 32000, Tier.MK4.io, Tier.MK4.io) }, MINING_DRILL_MK4)

        identifier("battery").item(BATTERY)

        identifier("circuit_mk1").item(DEFAULT_ITEM("circuit_mk1"))
        identifier("circuit_mk2").item(DEFAULT_ITEM("circuit_mk2"))
        identifier("circuit_mk3").item(DEFAULT_ITEM("circuit_mk3"))
        identifier("circuit_mk4").item(DEFAULT_ITEM("circuit_mk4"))

        identifier("fan").item(FAN)
        identifier("cooler_cell").item(COOLER_CELL)
        identifier("heatsink").item(HEATSINK)
        identifier("heat_coil").item(HEAT_COIL)

        identifier("ore_data_card").item(ORE_DATA_CARD)

        identifier("empty_enhancer").item(DEFAULT_ITEM("empty_enhancer"))
        identifier("buffer_enhancer").item(BUFFER_ENHANCER)
        identifier("speed_enhancer").item(SPEED_UPGRADE)
        identifier("blast_furnace_enhancer").item(BLAST_FURNACE_UPGRADE)
        identifier("smoker_enhancer").item(SMOKER_UPGRADE)
        identifier("damage_enhancer").item(DAMAGE_UPGRADE)

        identifier("energy_reader").item(ENERGY_READER)

        identifier("tier_upgrade_mk2").item(TIER_UPGRADE_MK2)
        identifier("tier_upgrade_mk3").item(TIER_UPGRADE_MK3)
        identifier("tier_upgrade_mk4").item(TIER_UPGRADE_MK4)

        identifier("biomass").item(BIOMASS)
        identifier("untanned_leather").item(DEFAULT_ITEM("untanned_leather"))

        identifier("wrench").item(WRENCH)
        identifier("screwdriver").item(SCREWDRIVER)

        identifier("jetpack_mk1").item(JETPACK_MK1)
        identifier("jetpack_mk2").item(JETPACK_MK2)
        identifier("jetpack_mk3").item(JETPACK_MK3)
        identifier("jetpack_mk4").item(JETPACK_MK4)

        identifier("carbon_fiber_helmet_frame").item(DEFAULT_ITEM("carbon_fiber_helmet_frame"))
        identifier("carbon_fiber_chest_frame").item(DEFAULT_ITEM("carbon_fiber_chest_frame"))
        identifier("carbon_fiber_legs_frame").item(DEFAULT_ITEM("carbon_fiber_legs_frame"))
        identifier("carbon_fiber_boots_frame").item(DEFAULT_ITEM("carbon_fiber_boots_frame"))

        identifier("modular_armor_helmet").item(MODULAR_ARMOR_HELMET)
        identifier("modular_armor_chest").item(MODULAR_ARMOR_CHEST)
        FluidStorage.ITEM.registerForItems({ stack, ctx -> JetpackHandler.JetpackFluidStorage(MODULAR_ARMOR_CHEST, ctx) }, MODULAR_ARMOR_CHEST)
        identifier("modular_armor_legs").item(MODULAR_ARMOR_LEGGINGS)
        identifier("modular_armor_boots").item(MODULAR_ARMOR_BOOTS)

        identifier("module_protection").item(PROTECTION_MODULE_ITEM)
        identifier("module_speed").item(SPEED_MODULE_ITEM)
        identifier("module_jump_boost").item(JUMP_BOOST_MODULE_ITEM)
        identifier("module_night_vision").item(NIGHT_VISION_MODULE_ITEM)
        identifier("module_breathing").item(BREATHING_MODULE_ITEM)
        identifier("module_feather_falling").item(FEATHER_FALLING_MODULE_ITEM)
        identifier("module_auto_feeder").item(AUTO_FEEDER_MODULE_ITEM)
        identifier("module_charger").item(CHARGER_MODULE_ITEM)
        identifier("module_solar_panel").item(SOLAR_PANEL_MODULE_ITEM)
        identifier("module_piglin_tricker").item(PIGLIN_TRICKER_MODULE_ITEM)
        identifier("module_elytra").item(ELYTRA_MODULE_ITEM)
        identifier("module_jetpack").item(JETPACK_MODULE_ITEM)
        identifier("module_magnet").item(MAGNET_MODULE)
        identifier("module_water_affinity").item(WATER_AFFINITY_MODULE)
        identifier("module_fire_resistance").item(FIRE_RESISTANCE_MODULE_ITEM)
        identifier("module_range").item(RANGE_MODULE_ITEM)
        identifier("module_efficiency").item(EFFICIENCY_MODULE_ITEM)
        identifier("module_fortune").item(FORTUNE_MODULE_ITEM)
        identifier("module_silk_touch").item(SILK_TOUCH_MODULE_ITEM)
        identifier("module_controlled_destruction").item(CONTROLLED_DESTRUCTION_MODULE_ITEM)
        identifier("module_matter_projector").item(MATTER_PROJECTOR_MODULE_ITEM)
        identifier("module_looting").item(LOOTING_MODULE_ITEM)
        identifier("module_fire_aspect").item(FIRE_ASPECT_MODULE_ITEM)
        identifier("module_sharpness").item(SHARPNESS_MODULE_ITEM)
        //identifier("module_reach").item(REACH_MODULE_ITEM)

        identifier("module_color_pink").item(PINK_MODULE_ITEM)
        identifier("module_color_red").item(RED_MODULE_ITEM)
        identifier("module_color_purple").item(PURPLE_MODULE_ITEM)
        identifier("module_color_blue").item(BLUE_MODULE_ITEM)
        identifier("module_color_cyan").item(CYAN_MODULE_ITEM)
        identifier("module_color_green").item(GREEN_MODULE_ITEM)
        identifier("module_color_yellow").item(YELLOW_MODULE_ITEM)
        identifier("module_color_orange").item(ORANGE_MODULE_ITEM)
        identifier("module_color_black").item(BLACK_MODULE_ITEM)
        identifier("module_color_brown").item(BROWN_MODULE_ITEM)

        identifier("portable_charger").item(PORTABLE_CHARGER_ITEM)

        identifier("gamer_axe").item(GAMER_AXE_ITEM)

        identifier("modular_core").item(MODULAR_CORE)
        identifier("modular_core_activated").item(MODULAR_CORE_ACTIVATED)

        identifier("fluid_pipe_mk1").item(FLUID_PIPE_ITEM_MK1)
        identifier("fluid_pipe_mk2").item(FLUID_PIPE_ITEM_MK2)
        identifier("fluid_pipe_mk3").item(FLUID_PIPE_ITEM_MK3)
        identifier("fluid_pipe_mk4").item(FLUID_PIPE_ITEM_MK4)

        identifier("item_pipe_mk1").item(ITEM_PIPE_ITEM_MK1)
        identifier("item_pipe_mk2").item(ITEM_PIPE_ITEM_MK2)
        identifier("item_pipe_mk3").item(ITEM_PIPE_ITEM_MK3)
        identifier("item_pipe_mk4").item(ITEM_PIPE_ITEM_MK4)

        identifier("cable_mk1").item(CABLE_ITEM_MK1)
        identifier("cable_mk2").item(CABLE_ITEM_MK2)
        identifier("cable_mk3").item(CABLE_ITEM_MK3)
        identifier("cable_mk4").item(CABLE_ITEM_MK4)

        identifier("servo_retriever").item(SERVO_RETRIEVER)
        identifier("servo_output").item(SERVO_OUTPUT)

        identifier("reinforced_elytra").item(REINFORCED_ELYTRA)
    }

    private fun DEFAULT_ITEM(id: String): Item = Item(itemSettings(id))

    val GUIDE_BOOK = IRGuideBookItem(itemSettings("guide_book"))

    val BATTERY = IRBatteryItem(itemSettings("battery"), 4096)

    val HAMMER = IRCraftingToolItem(itemSettings("hammer").durability(32))

    val STEEL_INGOT = { BuiltInRegistries.ITEM.get(identifier("steel_ingot")) }
    val STEEL_PLATE = { BuiltInRegistries.ITEM.get(identifier("steel_plate")) }
    val COPPER_INGOT = { BuiltInRegistries.ITEM.get(identifier("copper_ingot")) }
    val TIN_INGOT = { BuiltInRegistries.ITEM.get(identifier("tin_ingot")) }
    val LEAD_INGOT = { BuiltInRegistries.ITEM.get(identifier("lead_ingot")) }
    val BRONZE_INGOT = { BuiltInRegistries.ITEM.get(identifier("bronze_ingot")) }
    val SILVER_INGOT = { BuiltInRegistries.ITEM.get(identifier("silver_ingot")) }
    val ENRICHED_NIKOLITE_DUST = { BuiltInRegistries.ITEM.get(identifier("enriched_nikolite_dust")) }

    val BIOMASS = DEFAULT_ITEM("biomass")

    val FAN = Item(itemSettings("fan").durability(128))
    val COOLER_CELL = Item(itemSettings("cooler_cell").durability(512))
    val HEATSINK = Item(itemSettings("heatsink").durability(1536))
    val HEAT_COIL = object : Item(itemSettings("heat_coil").durability(128)) {
        override fun appendHoverText(
            stack: ItemStack,
            context: Item.TooltipContext,
            display: TooltipDisplay,
            builder: Consumer<Component>,
            tooltipFlag: TooltipFlag
        ) {
            builder.accept(translatable("item.indrev.heat_coil.tooltip").withStyle(ChatFormatting.BLUE))
        }
    }

    val TIER_UPGRADE_MK2 = IRMachineUpgradeItem(itemSettings("tier_upgrade_mk2"), Tier.MK1, Tier.MK2)
    val TIER_UPGRADE_MK3 = IRMachineUpgradeItem(itemSettings("tier_upgrade_mk3"), Tier.MK2, Tier.MK3)
    val TIER_UPGRADE_MK4 = IRMachineUpgradeItem(itemSettings("tier_upgrade_mk4"), Tier.MK3, Tier.MK4)

    val MINING_DRILL_MK1 =
        IRMiningDrillItem(ToolMaterial.STONE, Tier.MK1, 4000.0, 6f, itemSettings("mining_drill_mk1"))
    val MINING_DRILL_MK2 =
        IRMiningDrillItem(ToolMaterial.IRON, Tier.MK2, 8000.0, 10f, itemSettings("mining_drill_mk2"))
    val MINING_DRILL_MK3 =
        IRMiningDrillItem(ToolMaterial.DIAMOND, Tier.MK3, 16000.0, 14f, itemSettings("mining_drill_mk3"))
    val MINING_DRILL_MK4 = IRModularDrillItem(
        ToolMaterial.NETHERITE, Tier.MK4, 32000.0, 16f, itemSettings("mining_drill_mk4").fireResistant()
    )

    val ORE_DATA_CARD = OreDataCardItem("ore_data_card")

    val ENERGY_READER = IREnergyReaderItem(itemSettings("energy_reader"))

    val SOOT = DEFAULT_ITEM("soot")

    val SULFUR_CRYSTAL_ITEM = DEFAULT_ITEM("sulfur_crystal")

    val STONE_DRILL_HEAD = Item(itemSettings("stone_drill_head").durability(256))
    val IRON_DRILL_HEAD = Item(itemSettings("iron_drill_head").durability(1024))
    val DIAMOND_DRILL_HEAD = Item(itemSettings("diamond_drill_head").durability(2048))
    val NETHERITE_DRILL_HEAD = Item(itemSettings("netherite_drill_head").durability(4096))

    val BUFFER_ENHANCER = IREnhancerItem(itemSettings("buffer_enhancer").stacksTo(32), Enhancer.BUFFER)
    val SPEED_UPGRADE = IREnhancerItem(itemSettings("speed_enhancer").stacksTo(32), Enhancer.SPEED)
    val BLAST_FURNACE_UPGRADE = IREnhancerItem(itemSettings("blast_furnace_enhancer").stacksTo(1), Enhancer.BLAST_FURNACE)
    val SMOKER_UPGRADE = IREnhancerItem(itemSettings("smoker_enhancer").stacksTo(1), Enhancer.SMOKER)
    val DAMAGE_UPGRADE = IREnhancerItem(itemSettings("damage_enhancer").stacksTo(1), Enhancer.DAMAGE)

    val WRENCH = object : Item(itemSettings("wrench").stacksTo(1)) {
        override fun useOn(context: UseOnContext): InteractionResult {
            val state = context.level.getBlockState(context.clickedPos)
            val blockEntity = context.level.getBlockEntity(context.clickedPos)
            return wrench(context.level, context.clickedPos, state, blockEntity, context.player, context.itemInHand)
        }
    }
    val SCREWDRIVER = object : Item(itemSettings("screwdriver").stacksTo(1)) {
        override fun useOn(context: UseOnContext): InteractionResult {
            val blockEntity = context.level.getBlockEntity(context.clickedPos)
            val state = context.level.getBlockState(context.clickedPos)
            return screwdriver(context.level, context.clickedPos, state, blockEntity, context.player, context.itemInHand)
        }
    }

    val JETPACK_MK1 = JetpackItem("jetpack_mk1", Tier.MK1)
    val JETPACK_MK2 = JetpackItem("jetpack_mk2", Tier.MK2)
    val JETPACK_MK3 = JetpackItem("jetpack_mk3", Tier.MK3)
    val JETPACK_MK4 = JetpackItem("jetpack_mk4", Tier.MK4)

    val MODULAR_ARMOR_HELMET = IRModularArmorItem(ArmorType.HELMET, 250000, itemSettings("modular_armor_helmet").rarity(Rarity.EPIC))
    val MODULAR_ARMOR_CHEST = IRModularArmorItem(ArmorType.CHESTPLATE, 250000, itemSettings("modular_armor_chest").rarity(Rarity.EPIC))
    val MODULAR_ARMOR_LEGGINGS = IRModularArmorItem(ArmorType.LEGGINGS, 250000, itemSettings("modular_armor_legs").rarity(Rarity.EPIC))
    val MODULAR_ARMOR_BOOTS = IRModularArmorItem(ArmorType.BOOTS, 250000, itemSettings("modular_armor_boots").rarity(Rarity.EPIC))

    val PROTECTION_MODULE_ITEM = IRModuleItem(ArmorModule.PROTECTION, itemSettings("module_protection").stacksTo(1))
    val SPEED_MODULE_ITEM = IRModuleItem(ArmorModule.SPEED, itemSettings("module_speed").stacksTo(1))
    val JUMP_BOOST_MODULE_ITEM = IRModuleItem(ArmorModule.JUMP_BOOST, itemSettings("module_jump_boost").stacksTo(1))
    val BREATHING_MODULE_ITEM = IRModuleItem(ArmorModule.BREATHING, itemSettings("module_breathing").stacksTo(1))
    val NIGHT_VISION_MODULE_ITEM = IRModuleItem(ArmorModule.NIGHT_VISION, itemSettings("module_night_vision").stacksTo(1))
    val FEATHER_FALLING_MODULE_ITEM = IRModuleItem(ArmorModule.FEATHER_FALLING, itemSettings("module_feather_falling").stacksTo(1))
    val AUTO_FEEDER_MODULE_ITEM = IRModuleItem(ArmorModule.AUTO_FEEDER, itemSettings("module_auto_feeder").stacksTo(1))
    val CHARGER_MODULE_ITEM = IRModuleItem(ArmorModule.CHARGER, itemSettings("module_charger").stacksTo(1))
    val SOLAR_PANEL_MODULE_ITEM = IRModuleItem(ArmorModule.SOLAR_PANEL, itemSettings("module_solar_panel").stacksTo(1))
    val PIGLIN_TRICKER_MODULE_ITEM = IRModuleItem(ArmorModule.PIGLIN_TRICKER, itemSettings("module_piglin_tricker").stacksTo(1))
    val ELYTRA_MODULE_ITEM = IRModuleItem(ArmorModule.ELYTRA, itemSettings("module_elytra").stacksTo(1))
    val JETPACK_MODULE_ITEM = IRModuleItem(ArmorModule.JETPACK, itemSettings("module_jetpack").stacksTo(1))
    val MAGNET_MODULE = IRModuleItem(ArmorModule.MAGNET, itemSettings("module_magnet").stacksTo(1))
    val WATER_AFFINITY_MODULE = IRModuleItem(ArmorModule.WATER_AFFINITY, itemSettings("module_water_affinity").stacksTo(1))
    val FIRE_RESISTANCE_MODULE_ITEM = IRModuleItem(ArmorModule.FIRE_RESISTANCE, itemSettings("module_fire_resistance").stacksTo(1))
    val SILK_TOUCH_MODULE_ITEM = IRModuleItem(DrillModule.SILK_TOUCH, itemSettings("module_silk_touch").stacksTo(1))
    val CONTROLLED_DESTRUCTION_MODULE_ITEM = IRModuleItem(DrillModule.CONTROLLED_DESTRUCTION, itemSettings("module_controlled_destruction").stacksTo(1))
    val MATTER_PROJECTOR_MODULE_ITEM = IRModuleItem(DrillModule.MATTER_PROJECTOR, itemSettings("module_matter_projector").stacksTo(1))
    val FORTUNE_MODULE_ITEM = IRModuleItem(DrillModule.FORTUNE, itemSettings("module_fortune").stacksTo(1))
    val RANGE_MODULE_ITEM = IRModuleItem(DrillModule.RANGE, itemSettings("module_range").stacksTo(1))
 //   val REACH_MODULE_ITEM = IRModuleItem(GamerAxeModule.REACH, itemSettings().maxCount(1))
    val EFFICIENCY_MODULE_ITEM = IRModuleItem(MiningToolModule.EFFICIENCY, itemSettings("module_efficiency").stacksTo(1))
    val LOOTING_MODULE_ITEM = IRModuleItem(GamerAxeModule.LOOTING, itemSettings("module_looting").stacksTo(1))
    val FIRE_ASPECT_MODULE_ITEM = IRModuleItem(GamerAxeModule.FIRE_ASPECT, itemSettings("module_fire_aspect").stacksTo(1))
    val SHARPNESS_MODULE_ITEM = IRModuleItem(GamerAxeModule.SHARPNESS, itemSettings("module_sharpness").stacksTo(1))

    val PINK_MODULE_ITEM = IRColorModuleItem(0xFF74DD, itemSettings("module_color_pink").stacksTo(1))
    val RED_MODULE_ITEM = IRColorModuleItem(0xFF747C, itemSettings("module_color_red").stacksTo(1))
    val PURPLE_MODULE_ITEM = IRColorModuleItem(0xD174FF, itemSettings("module_color_purple").stacksTo(1))
    val BLUE_MODULE_ITEM = IRColorModuleItem(0x7974FF, itemSettings("module_color_blue").stacksTo(1))
    val CYAN_MODULE_ITEM = IRColorModuleItem(0x74FFFC, itemSettings("module_color_cyan").stacksTo(1))
    val GREEN_MODULE_ITEM = IRColorModuleItem(0x7BFF74, itemSettings("module_color_green").stacksTo(1))
    val YELLOW_MODULE_ITEM = IRColorModuleItem(0xF7FF74, itemSettings("module_color_yellow").stacksTo(1))
    val ORANGE_MODULE_ITEM = IRColorModuleItem(0xFFA674, itemSettings("module_color_orange").stacksTo(1))
    val BLACK_MODULE_ITEM = IRColorModuleItem(0x424242, itemSettings("module_color_black").stacksTo(1))
    val BROWN_MODULE_ITEM = IRColorModuleItem(0x935F42, itemSettings("module_color_brown").stacksTo(1))

    val PORTABLE_CHARGER_ITEM = IRPortableChargerItem(itemSettings("portable_charger"), 250000)

    val GAMER_AXE_ITEM =
        IRGamerAxeItem(ToolMaterial.NETHERITE, 10000, Tier.MK4, 4f, -2f, itemSettings("gamer_axe").rarity(Rarity.EPIC))

    val TANK_BLOCK_ITEM = TankBlockItem(IRBlockRegistry.TANK_BLOCK, itemSettings("tank"))

    val CAPSULE_BLOCK_ITEM = BlockItem(IRBlockRegistry.CAPSULE_BLOCK, itemSettings("capsule").stacksTo(1))

    val MODULAR_CORE: Item = object : Item(itemSettings("modular_core").stacksTo(1)), IREnergyItem {
        override fun appendHoverText(
            stack: ItemStack,
            context: Item.TooltipContext,
            display: TooltipDisplay,
            builder: Consumer<Component>,
            tooltipFlag: TooltipFlag
        ) {
            val lines = mutableListOf<Component>()
            buildEnergyTooltip(stack, lines)
            lines.forEach { builder.accept(it) }
        }
    }
    val MODULAR_CORE_ACTIVATED = object : Item(itemSettings("modular_core_activated").stacksTo(1)) {
        override fun isFoil(stack: ItemStack): Boolean = true
    }

    val FLUID_PIPE_ITEM_MK1 = PipeBlockItem(IRBlockRegistry.FLUID_PIPE_MK1, itemSettings("fluid_pipe_mk1"))
    val FLUID_PIPE_ITEM_MK2 = PipeBlockItem(IRBlockRegistry.FLUID_PIPE_MK2, itemSettings("fluid_pipe_mk2"))
    val FLUID_PIPE_ITEM_MK3 = PipeBlockItem(IRBlockRegistry.FLUID_PIPE_MK3, itemSettings("fluid_pipe_mk3"))
    val FLUID_PIPE_ITEM_MK4 = PipeBlockItem(IRBlockRegistry.FLUID_PIPE_MK4, itemSettings("fluid_pipe_mk4"))

    val ITEM_PIPE_ITEM_MK1 = PipeBlockItem(IRBlockRegistry.ITEM_PIPE_MK1, itemSettings("item_pipe_mk1"))
    val ITEM_PIPE_ITEM_MK2 = PipeBlockItem(IRBlockRegistry.ITEM_PIPE_MK2, itemSettings("item_pipe_mk2"))
    val ITEM_PIPE_ITEM_MK3 = PipeBlockItem(IRBlockRegistry.ITEM_PIPE_MK3, itemSettings("item_pipe_mk3"))
    val ITEM_PIPE_ITEM_MK4 = PipeBlockItem(IRBlockRegistry.ITEM_PIPE_MK4, itemSettings("item_pipe_mk4"))

    val CABLE_ITEM_MK1 = PipeBlockItem(IRBlockRegistry.CABLE_MK1, itemSettings("cable_mk1"))
    val CABLE_ITEM_MK2 = PipeBlockItem(IRBlockRegistry.CABLE_MK2, itemSettings("cable_mk2"))
    val CABLE_ITEM_MK3 = PipeBlockItem(IRBlockRegistry.CABLE_MK3, itemSettings("cable_mk3"))
    val CABLE_ITEM_MK4 = PipeBlockItem(IRBlockRegistry.CABLE_MK4, itemSettings("cable_mk4"))

    val SERVO_RETRIEVER = IRServoItem(itemSettings("servo_retriever").stacksTo(16), EndpointData.Type.RETRIEVER)
    val SERVO_OUTPUT = IRServoItem(itemSettings("servo_output").stacksTo(16), EndpointData.Type.OUTPUT)

    val REINFORCED_ELYTRA = ReinforcedElytraItem("reinforced_elytra")
}
