package me.steven.indrev.registry

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.blockentities.miningrig.DrillBlockEntity
import me.steven.indrev.blockentities.farms.BiomassComposterBlockEntity
import me.steven.indrev.blockentities.generators.SteamTurbineBlockEntity
import me.steven.indrev.blockentities.generators.SteamTurbineSteamInputValveBlockEntity
import me.steven.indrev.blockentities.laser.CapsuleBlockEntity
import me.steven.indrev.blockentities.solarpowerplant.*
import me.steven.indrev.blockentities.storage.CabinetBlockEntity
import me.steven.indrev.blockentities.storage.TankBlockEntity
import me.steven.indrev.blocks.HeliostatBlock
import me.steven.indrev.blocks.machine.CapsuleBlock
import me.steven.indrev.blocks.machine.DrillBlock
import me.steven.indrev.blocks.machine.pipes.BasePipeBlock
import me.steven.indrev.blocks.machine.pipes.CableBlock
import me.steven.indrev.blocks.machine.pipes.FluidPipeBlock
import me.steven.indrev.blocks.machine.pipes.ItemPipeBlock
import me.steven.indrev.blocks.machine.solarpowerplant.*
import me.steven.indrev.blocks.misc.*
import me.steven.indrev.networks.energy.CableEnergyIo
import me.steven.indrev.utils.*
import net.fabricmc.fabric.api.`object`.builder.v1.block.entity.FabricBlockEntityTypeBuilder
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.material.MapColor
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.item.BlockItem
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.block.SoundType
import net.minecraft.core.Direction
import net.minecraft.core.Registry
import team.reborn.energy.api.EnergyStorage

@Suppress("MemberVisibilityCanBePrivate")
object IRBlockRegistry {

    fun registerAll() {

        identifier("sulfur_crystal").block(SULFUR_CRYSTAL_CLUSTER).item(IRItemRegistry.SULFUR_CRYSTAL_ITEM)

        identifier("planks").block(PLANKS).item(BlockItem(PLANKS, itemSettings("planks")))
        identifier("plank_block").block(PLANK_BLOCK).item(BlockItem(PLANK_BLOCK, itemSettings("plank_block")))
        FlammableBlockRegistry.getDefaultInstance().add(PLANKS, 10, 40)
        FlammableBlockRegistry.getDefaultInstance().add(PLANK_BLOCK, 10, 40)

        identifier("biomass_composter").block(BIOMASS_COMPOSTER_BLOCK).item(BIOMASS_COMPOSTER_ITEM).blockEntityType(BIOMASS_COMPOSTER_BLOCK_ENTITY)

        FluidStorage.SIDED.registerForBlockEntity({ be, c ->
            if (c != Direction.UP) be.fluidInv
            else null
        }, BIOMASS_COMPOSTER_BLOCK_ENTITY)

        ItemStorage.SIDED.registerForBlockEntity({ be, c ->
            if (c != Direction.UP) be.itemInv
            else null
        }, BIOMASS_COMPOSTER_BLOCK_ENTITY)

        identifier("wither_proof_obsidian").block(WITHER_PROOF_OBSIDIAN).item(BlockItem(WITHER_PROOF_OBSIDIAN, itemSettings("wither_proof_obsidian")))

        identifier("machine_block").block(MACHINE_BLOCK).item(BlockItem(MACHINE_BLOCK, itemSettings("machine_block")))

        identifier("controller").block(CONTROLLER).item(BlockItem(CONTROLLER, itemSettings("controller")))
        identifier("frame").block(FRAME).item(BlockItem(FRAME, itemSettings("frame")))
        identifier("duct").block(DUCT).item(BlockItem(DUCT, itemSettings("duct")))
        identifier("silo").block(SILO).item(BlockItem(SILO, itemSettings("silo")))
        identifier("warning_strobe").block(WARNING_STROBE).item(BlockItem(WARNING_STROBE, itemSettings("warning_strobe")))
        identifier("intake").block(INTAKE).item(BlockItem(INTAKE, itemSettings("intake")))
        identifier("cabinet").block(CABINET).item(BlockItem(CABINET, itemSettings("cabinet"))).blockEntityType(CABINET_BLOCK_ENTITY_TYPE)

        identifier("drill_top").block(DRILL_TOP)
        identifier("drill_middle").block(DRILL_MIDDLE)
        identifier("drill_bottom").block(DRILL_BOTTOM).item(BlockItem(DRILL_BOTTOM, itemSettings("drill_bottom")))
        identifier("drill").blockEntityType(DRILL_BLOCK_ENTITY_TYPE)

        identifier("tank").block(TANK_BLOCK).item(IRItemRegistry.TANK_BLOCK_ITEM).blockEntityType(TANK_BLOCK_ENTITY)

        FluidStorage.SIDED.registerForBlockEntity({ be, _ ->
            val combinedStorage = TankBlockEntity.CombinedTankStorage()
            TankBlock.findAllTanks(be.level!!.getChunk(be.blockPos), be.level!!.getBlockState(be.blockPos), be.blockPos, mutableSetOf(), combinedStorage)
            combinedStorage
        }, TANK_BLOCK_ENTITY)

        identifier("capsule").block(CAPSULE_BLOCK).item(IRItemRegistry.CAPSULE_BLOCK_ITEM).blockEntityType(CAPSULE_BLOCK_ENTITY)

        identifier("fluid_pipe_mk1").block(FLUID_PIPE_MK1)
        identifier("fluid_pipe_mk2").block(FLUID_PIPE_MK2)
        identifier("fluid_pipe_mk3").block(FLUID_PIPE_MK3)
        identifier("fluid_pipe_mk4").block(FLUID_PIPE_MK4)

        identifier("item_pipe_mk1").block(ITEM_PIPE_MK1)
        identifier("item_pipe_mk2").block(ITEM_PIPE_MK2)
        identifier("item_pipe_mk3").block(ITEM_PIPE_MK3)
        identifier("item_pipe_mk4").block(ITEM_PIPE_MK4)

        identifier("cable_mk1").block(CABLE_MK1).blockEntityType(COVERABLE_BLOCK_ENTITY_TYPE_MK1)
        identifier("cable_mk2").block(CABLE_MK2).blockEntityType(COVERABLE_BLOCK_ENTITY_TYPE_MK2)
        identifier("cable_mk3").block(CABLE_MK3).blockEntityType(COVERABLE_BLOCK_ENTITY_TYPE_MK3)
        identifier("cable_mk4").block(CABLE_MK4).blockEntityType(COVERABLE_BLOCK_ENTITY_TYPE_MK4)

        EnergyStorage.SIDED.registerForBlocks({ world, pos, _, be, dir ->
            if (world is ServerLevel && be is BasePipeBlockEntity) {
                val energyNetwork = world.energyNetworkState.networksByPos[pos.asLong()]
                if (energyNetwork != null && be.connections[dir]?.isConnected() == true) {
                    return@registerForBlocks CableEnergyIo(energyNetwork, pos, dir)
                }
            }
            CableEnergyIo.NO_NETWORK
        }, CABLE_MK1, CABLE_MK2, CABLE_MK3, CABLE_MK4)

        identifier("heliostat")
            .block(HELIOSTAT_BLOCK)
            .item(HELIOSTAT_BLOCK_ITEM)
            .blockEntityType(HELIOSTAT_BLOCK_ENTITY)

        identifier("resistant_glass")
            .block(RESISTANT_GLASS_BLOCK)
            .item(RESISTANT_GLASS_BLOCK_ITEM)

        identifier("solar_receiver")
            .block(SOLAR_RECEIVER_BLOCK)
            .item(SOLAR_RECEIVER_BLOCK_ITEM)
            .blockEntityType(SOLAR_RECEIVER_BLOCK_ENTITY)

        identifier("fluid_valve").block(FLUID_VALVE).item(FLUID_VALVE_ITEM)

        FluidStorage.SIDED.registerForBlocks({ world, pos, _, _, dir ->
            val aboveBlockEntity = world.getBlockEntity(pos.above()) as? SolarPowerPlantTowerBlockEntity
            return@registerForBlocks aboveBlockEntity?.fluidComponent?.getCachedSide(dir)
        }, FLUID_VALVE)

        identifier("steam_turbine_steam_input_valve")
            .block(STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK)
            .item(STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK_ITEM)
            .blockEntityType(STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK_ENTITY)

        FluidStorage.SIDED.registerForBlockEntity({ be, _ -> be.getSteamTurbine()?.fluidComponent }, STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK_ENTITY)

        identifier("steam_turbine_energy_output").block(STEAM_TURBINE_ENERGY_OUTPUT).item(STEAM_TURBINE_ENERGY_OUTPUT_ITEM)

        EnergyStorage.SIDED.registerForBlocks({ world, pos, _, _, s ->
            val turbineBlockEntity = world.getBlockEntity(pos.above()) as? SteamTurbineBlockEntity
            if (turbineBlockEntity?.multiblockComponent?.isBuilt(world, pos.above(), turbineBlockEntity.blockState) == true)
                turbineBlockEntity.storage.getSideStorage(s)
            else
                null
        }, STEAM_TURBINE_ENERGY_OUTPUT)

        identifier("steam_turbine_casing").block(STEAM_TURBINE_CASING_BLOCK).item(STEAM_TURBINE_CASING_BLOCK_ITEM)
        identifier("steam_turbine_rotor").block(STEAM_TURBINE_ROTOR_BLOCK).item(STEAM_TURBINE_ROTOR_BLOCK_ITEM)
        identifier("steam_turbine_pressure_valve").block(STEAM_TURBINE_PRESSURE_VALVE_BLOCK).item(STEAM_TURBINE_PRESSURE_VALVE_BLOCK_ITEM)

        identifier("solar_power_plant_tower")
            .block(SOLAR_POWER_PLANT_TOWER_BLOCK)
            .item(SOLAR_POWER_PLANT_TOWER_BLOCK_ITEM)
            .blockEntityType(SOLAR_POWER_PLANT_TOWER_BLOCK_ENTITY)
    }

    val SULFUR_CRYSTAL_CLUSTER = SulfurCrystalBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).sound(SoundType.GLASS).requiresCorrectToolForDrops().strength(3f, 3f).withId("sulfur_crystal"))

    val NIKOLITE_ORE = { BuiltInRegistries.BLOCK.get(identifier("nikolite_ore")) }
    val TIN_ORE = { BuiltInRegistries.BLOCK.get(identifier("tin_ore")) }
    val LEAD_ORE = { BuiltInRegistries.BLOCK.get(identifier("lead_ore")) }
    val SILVER_ORE = { BuiltInRegistries.BLOCK.get(identifier("silver_ore")) }
    val TUNGSTEN_ORE = { BuiltInRegistries.BLOCK.get(identifier("tungsten_ore")) }

    val DEEPSLATE_NIKOLITE_ORE = { BuiltInRegistries.BLOCK.get(identifier("deepslate_nikolite_ore")) }
    val DEEPSLATE_TIN_ORE = { BuiltInRegistries.BLOCK.get(identifier("deepslate_tin_ore")) }
    val DEEPSLATE_LEAD_ORE = { BuiltInRegistries.BLOCK.get(identifier("deepslate_lead_ore")) }
    val DEEPSLATE_SILVER_ORE = { BuiltInRegistries.BLOCK.get(identifier("deepslate_silver_ore")) }
    val DEEPSLATE_TUNGSTEN_ORE = { BuiltInRegistries.BLOCK.get(identifier("deepslate_tungsten_ore")) }

    val MACHINE_BLOCK = Block(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().strength(3F, 6F)
    .withId("machine_block"))
    val PLANKS = PlankBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(2.0f).sound(SoundType.WOOD)
    .withId("planks"))
    val PLANK_BLOCK = Block(
        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(3F, 6F).sound(SoundType.WOOD)
    .withId("plank_block"))

    val BIOMASS_COMPOSTER_BLOCK = BiomassComposterBlock("biomass_composter")
    val BIOMASS_COMPOSTER_ITEM = BlockItem(BIOMASS_COMPOSTER_BLOCK, itemSettings("biomass_composter"))
    val BIOMASS_COMPOSTER_BLOCK_ENTITY = FabricBlockEntityTypeBuilder.create(::BiomassComposterBlockEntity, BIOMASS_COMPOSTER_BLOCK).build()

    val WITHER_PROOF_OBSIDIAN = Block(
        BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).requiresCorrectToolForDrops().strength(50.0F, 1200.0F).sound(SoundType.STONE)
    .withId("wither_proof_obsidian"))

    val CONTROLLER = HorizontalFacingBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().strength(3F, 6F)
    .withId("controller"))
    val DUCT = DuctBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().strength(3F, 6F)
    .withId("duct"))
    val FRAME = Block(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().strength(3F, 6F)
    .withId("frame"))
    val SILO = Block(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().strength(3F, 6F)
    .withId("silo"))
    val WARNING_STROBE = WarningStrobeBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().lightLevel { 15 }.noOcclusion().strength(3F, 6F)
    .withId("warning_strobe"))
    val INTAKE =  HorizontalFacingBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().strength(3F, 6F)
    .withId("intake"))
    val CABINET = CabinetBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().strength(3F, 6F)
    .withId("cabinet"))
    val CABINET_BLOCK_ENTITY_TYPE: BlockEntityType<CabinetBlockEntity> = FabricBlockEntityTypeBuilder.create(::CabinetBlockEntity, CABINET).build(null)

    val DRILL_TOP = DrillBlock.TopDrillBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().noOcclusion().strength(3F, 6F)
    .withId("drill_top"))
    val DRILL_MIDDLE = DrillBlock.MiddleDrillBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().noOcclusion().strength(3F, 6F)
    .withId("drill_middle"))
    val DRILL_BOTTOM = DrillBlock.BottomDrillBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().noOcclusion().strength(3F, 6F)
    .withId("drill_bottom"))
    val DRILL_BLOCK_ENTITY_TYPE: BlockEntityType<DrillBlockEntity> = BlockEntityType(::DrillBlockEntity, setOf(DRILL_BOTTOM))

    val TANK_BLOCK = TankBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).noOcclusion().requiresCorrectToolForDrops().strength(1f, 1f).withId("tank"))

    val TANK_BLOCK_ENTITY: BlockEntityType<TankBlockEntity> = BlockEntityType(::TankBlockEntity, setOf(TANK_BLOCK))

    val CAPSULE_BLOCK = CapsuleBlock("capsule")

    val CAPSULE_BLOCK_ENTITY: BlockEntityType<CapsuleBlockEntity> = BlockEntityType(::CapsuleBlockEntity, setOf(CAPSULE_BLOCK))

    val FLUID_PIPE_MK1 = FluidPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("fluid_pipe_mk1"), Tier.MK1)
    val FLUID_PIPE_MK2 = FluidPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("fluid_pipe_mk2"), Tier.MK2)
    val FLUID_PIPE_MK3 = FluidPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("fluid_pipe_mk3"), Tier.MK3)
    val FLUID_PIPE_MK4 = FluidPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("fluid_pipe_mk4"), Tier.MK4)

    val ITEM_PIPE_MK1 = ItemPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("item_pipe_mk1"), Tier.MK1)
    val ITEM_PIPE_MK2 = ItemPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("item_pipe_mk2"), Tier.MK2)
    val ITEM_PIPE_MK3 = ItemPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("item_pipe_mk3"), Tier.MK3)
    val ITEM_PIPE_MK4 = ItemPipeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("item_pipe_mk4"), Tier.MK4)

    // 26.2: chunk-mesh quads can't be fullbright (per-quad emissive is write-only, per-vertex
    // lightmaps are dropped). The cable's emissive center overlay is drawn by PipeBlockEntityRenderer
    // with FULL_LIGHT (the tank-fluid BER mechanism), so no lightLevel halo is needed here.
    val CABLE_MK1 = CableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("cable_mk1"), Tier.MK1)
    val CABLE_MK2 = CableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("cable_mk2"), Tier.MK2)
    val CABLE_MK3 = CableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("cable_mk3"), Tier.MK3)
    val CABLE_MK4 = CableBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().forceSolidOff().requiresCorrectToolForDrops().withId("cable_mk4"), Tier.MK4)

    val COVERABLE_BLOCK_ENTITY_TYPE_MK1 = FabricBlockEntityTypeBuilder.create({ pos, state -> BasePipeBlockEntity((state.block as BasePipeBlock).type, Tier.MK1, pos, state) }, FLUID_PIPE_MK1, ITEM_PIPE_MK1, CABLE_MK1).build(null)

    val COVERABLE_BLOCK_ENTITY_TYPE_MK2 = FabricBlockEntityTypeBuilder.create({ pos, state -> BasePipeBlockEntity((state.block as BasePipeBlock).type, Tier.MK2, pos, state) }, FLUID_PIPE_MK2, ITEM_PIPE_MK2, CABLE_MK2).build(null)

    val COVERABLE_BLOCK_ENTITY_TYPE_MK3 = FabricBlockEntityTypeBuilder.create({ pos, state -> BasePipeBlockEntity((state.block as BasePipeBlock).type, Tier.MK3, pos, state) }, FLUID_PIPE_MK3, ITEM_PIPE_MK3, CABLE_MK3).build(null)

    val COVERABLE_BLOCK_ENTITY_TYPE_MK4 = FabricBlockEntityTypeBuilder.create({ pos, state -> BasePipeBlockEntity((state.block as BasePipeBlock).type, Tier.MK4, pos, state) }, FLUID_PIPE_MK4, ITEM_PIPE_MK4, CABLE_MK4).build(null)

    val HELIOSTAT_BLOCK = HeliostatBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().noOcclusion().strength(3F, 6F)
    .withId("heliostat"))
    val HELIOSTAT_BLOCK_ITEM = BlockItem(HELIOSTAT_BLOCK, itemSettings("heliostat"))
    val HELIOSTAT_BLOCK_ENTITY = BlockEntityType(::HeliostatBlockEntity, setOf(HELIOSTAT_BLOCK))

    val SOLAR_RECEIVER_BLOCK = SolarReceiverBlock(
        BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops().noOcclusion().strength(3F, 6F)
    .withId("solar_receiver"))
    val SOLAR_RECEIVER_BLOCK_ITEM = BlockItem(SOLAR_RECEIVER_BLOCK, itemSettings("solar_receiver"))
    val SOLAR_RECEIVER_BLOCK_ENTITY = BlockEntityType(::SolarReceiverBlockEntity, setOf(SOLAR_RECEIVER_BLOCK))

    val STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK = SteamTurbineSteamInputValveBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3F, 6F).withId("steam_turbine_steam_input_valve"))
    val STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK_ITEM = BlockItem(STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK, itemSettings("steam_turbine_steam_input_valve"))
    val STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK_ENTITY = BlockEntityType(::SteamTurbineSteamInputValveBlockEntity, setOf(STEAM_TURBINE_STEAM_INPUT_VALVE_BLOCK))

    val RESISTANT_GLASS_BLOCK = Block(
        BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).requiresCorrectToolForDrops().noOcclusion().strength(3F, 6F)
    .withId("resistant_glass"))
    val RESISTANT_GLASS_BLOCK_ITEM = BlockItem(RESISTANT_GLASS_BLOCK, itemSettings("resistant_glass"))

    val FLUID_VALVE = FluidValveBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3F, 6F).withId("fluid_valve"))
    val FLUID_VALVE_ITEM = BlockItem(FLUID_VALVE, itemSettings("fluid_valve"))

    val STEAM_TURBINE_ENERGY_OUTPUT = HorizontalFacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3F, 6F).withId("steam_turbine_energy_output"))
    val STEAM_TURBINE_ENERGY_OUTPUT_ITEM = BlockItem(STEAM_TURBINE_ENERGY_OUTPUT, itemSettings("steam_turbine_energy_output"))

    val STEAM_TURBINE_CASING_BLOCK = Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3F, 6F).withId("steam_turbine_casing"))
    val STEAM_TURBINE_CASING_BLOCK_ITEM = BlockItem(STEAM_TURBINE_CASING_BLOCK, itemSettings("steam_turbine_casing"))

    val STEAM_TURBINE_ROTOR_BLOCK = VerticalFacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3F, 6F).withId("steam_turbine_rotor"))
    val STEAM_TURBINE_ROTOR_BLOCK_ITEM = BlockItem(STEAM_TURBINE_ROTOR_BLOCK, itemSettings("steam_turbine_rotor"))

    val STEAM_TURBINE_PRESSURE_VALVE_BLOCK = HorizontalFacingBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3F, 6F).withId("steam_turbine_pressure_valve"))
    val STEAM_TURBINE_PRESSURE_VALVE_BLOCK_ITEM = BlockItem(STEAM_TURBINE_PRESSURE_VALVE_BLOCK, itemSettings("steam_turbine_pressure_valve"))

    val SOLAR_POWER_PLANT_TOWER_BLOCK = SolarPowerPlantTowerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3F, 6F).withId("solar_power_plant_tower"))
    val SOLAR_POWER_PLANT_TOWER_BLOCK_ITEM = BlockItem(SOLAR_POWER_PLANT_TOWER_BLOCK, itemSettings("solar_power_plant_tower"))
    val SOLAR_POWER_PLANT_TOWER_BLOCK_ENTITY = BlockEntityType(::SolarPowerPlantTowerBlockEntity, setOf(SOLAR_POWER_PLANT_TOWER_BLOCK))
}