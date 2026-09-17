package me.steven.indrev.registry

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blockentities.crafters.*
import me.steven.indrev.blockentities.farms.*
import me.steven.indrev.blockentities.generators.*
import me.steven.indrev.blockentities.laser.LaserBlockEntity
import me.steven.indrev.blockentities.miningrig.DataCardWriterBlockEntity
import me.steven.indrev.blockentities.miningrig.MiningRigBlockEntity
import me.steven.indrev.blockentities.modularworkbench.ModularWorkbenchBlockEntity
import me.steven.indrev.blockentities.storage.ChargePadBlockEntity
import me.steven.indrev.blockentities.storage.LazuliFluxContainerBlockEntity
import me.steven.indrev.blocks.machine.*
import me.steven.indrev.blocks.machine.solarpowerplant.SteamTurbineBlock
import me.steven.indrev.blocks.models.LazuliFluxContainerBlockStateModel
import me.steven.indrev.blocks.models.MachineBlockStateModel
import me.steven.indrev.blocks.models.MinerBlockStateModel
import me.steven.indrev.config.IConfig
import me.steven.indrev.config.IRConfig
import me.steven.indrev.gui.screenhandlers.machines.*
import me.steven.indrev.items.energy.MachineBlockItem
import me.steven.indrev.utils.*
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.fabricmc.fabric.api.`object`.builder.v1.block.entity.FabricBlockEntityTypeBuilder
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.fabricmc.fabric.api.transfer.v1.storage.Storage
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.world.item.BlockItem
import net.minecraft.world.level.block.SoundType
import net.minecraft.resources.Identifier
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import team.reborn.energy.api.EnergyStorage
import java.util.*

class MachineRegistry(val key: String, val upgradeable: Boolean = true, vararg val tiers: Tier = Tier.values()) {

    private val configs: MutableMap<Tier, IConfig> = EnumMap(Tier::class.java)
    private val blocks: MutableMap<Tier, Block> = EnumMap(Tier::class.java)
    val blockEntities: MutableMap<Tier, BlockEntityType<*>> = EnumMap(Tier::class.java)

    val modelProvider: MutableMap<Tier, (String) -> MachineBlockStateModel?> = EnumMap(Tier::class.java)

    fun blockProvider(blockProvider: MachineRegistry.(Tier) -> Block): MachineRegistry {
        tiers.forEach { tier ->
            val block = blockProvider(this, tier)
            val blockItem =
                if (block is MachineBlock) MachineBlockItem(block, itemSettings("${key}_${tier.id}"))
                else BlockItem(block, itemSettings("${key}_${tier.id}"))
            identifier("${key}_${tier.id}").apply {
                block(block)
                item(blockItem)
                if (block is MachineBlock) {
                    MAP[this] = this@MachineRegistry
                    if (block.config != null) configs[tier] = block.config
                }
            }
            blocks[tier] = block
        }
        return this
    }

    fun blockEntityProvider(entityProvider: (Tier) -> (BlockPos, BlockState) -> BlockEntity): MachineRegistry {
        tiers.forEach { tier ->
            val blockEntityType =
                FabricBlockEntityTypeBuilder.create(entityProvider(tier), block(tier)).build(null)
            identifier("${key}_${tier.id}").apply {
                blockEntityType(blockEntityType)
            }
            blockEntities[tier] = blockEntityType
        }
        return this
    }

    fun forEachBlockEntity(action: (Tier, BlockEntityType<*>) -> Unit) = blockEntities.forEach(action)

    fun forEachBlock(action: (Tier, Block) -> Unit) = blocks.forEach(action)

    fun blockEntityType(tier: Tier) = blockEntities[tier]
        ?: throw IllegalStateException("invalid tier for machine $key")

    fun config(tier: Tier) = configs[tier]
        ?: throw java.lang.IllegalStateException("invalid tier for machine $key")

    fun block(tier: Tier) = blocks[tier]
        ?: throw java.lang.IllegalStateException("invalid tier for machine $key")

    fun modelProvider(provider: (Tier) -> (String) -> MachineBlockStateModel?): MachineRegistry {

        if (FabricLoader.getInstance().environmentType == EnvType.CLIENT) {
            tiers.forEach { tier -> modelProvider[tier] = provider(tier) }
        }

        return this
    }

    fun defaultModelProvider(hasWorkingState: Boolean = true): MachineRegistry {
        if (FabricLoader.getInstance().environmentType == EnvType.CLIENT)
            modelProvider { tier ->
                { id ->
                    MachineBlockStateModel(id).also {
                        it.tierOverlay(tier)
                        if (hasWorkingState)
                            it.workingOverlayIds.add(
                                identifier("block/${id.replace(Regex("_mk[0-4]"), "")}_on")
                            )
                    }
                }
            }
        return this
    }

    fun noModelProvider(): MachineRegistry {
        if (FabricLoader.getInstance().environmentType == EnvType.CLIENT)
            modelProvider { { null } }
        return this
    }

    fun energyProvider(provider: (Tier) -> (BlockEntity, Direction?) -> EnergyStorage?): MachineRegistry {
        blockEntities.forEach { (tier, type) ->
            EnergyStorage.SIDED.registerForBlockEntities(provider(tier), type)
        }
        return this
    }

    fun defaultEnergyProvider(): MachineRegistry = energyProvider { { be, side -> (be as? MachineBlockEntity<*>)?.storage?.getSideStorage(side) } }

    fun fluidStorageProvider(provider: (Tier) -> (BlockEntity, Direction?) -> Storage<FluidVariant>?): MachineRegistry {
        blockEntities.forEach { (tier, type) ->
            FluidStorage.SIDED.registerForBlockEntities(provider(tier), type)
        }
        return this
    }

    fun defaultFluidStorageProvider(): MachineRegistry {
        blockEntities.forEach { (_, type) ->
            FluidStorage.SIDED.registerForBlockEntities({ be, dir ->  (be as MachineBlockEntity<*>).fluidComponent?.getCachedSide(dir!!) }, type)
        }
        return this
    }

    @Suppress("UNCHECKED_CAST")
    @Environment(EnvType.CLIENT)
    fun registerBlockEntityRenderer(renderer: (BlockEntityRendererProvider.Context) -> BlockEntityRenderer<*, *>) {
        blockEntities.forEach { (_, type) ->
            // 26.2: the provider is a generic Java interface, so wrap the function in a real SAM instance
            val provider = BlockEntityRendererProvider<BlockEntity, BlockEntityRenderState> { context ->
                renderer(context) as BlockEntityRenderer<BlockEntity, BlockEntityRenderState>
            }
            BlockEntityRendererRegistry.register(type as BlockEntityType<BlockEntity>, provider)
        }
    }

    companion object {

        val MAP = hashMapOf<Identifier, MachineRegistry>()

        private val SETTINGS = { id: String ->
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .strength(5.0f, 6.0f)
                .withId(id)
        }

        val COAL_GENERATOR_REGISTRY = MachineRegistry("coal_generator", false, Tier.MK1)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this, SETTINGS("${key}_${tier.id}"), tier, IRConfig.generators.coalGenerator, ::CoalGeneratorScreenHandler
                )
            }
            .blockEntityProvider { { pos, state -> CoalGeneratorBlockEntity(pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val SOLAR_GENERATOR_REGISTRY = MachineRegistry("solar_generator", false, Tier.MK1, Tier.MK3)
            .blockProvider { tier ->
                MachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.generators.solarGeneratorMk1
                        else -> IRConfig.generators.solarGeneratorMk3
                    }, ::SolarGeneratorScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> SolarGeneratorBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val BIOMASS_GENERATOR_REGISTRY = MachineRegistry("biomass_generator", false, Tier.MK3)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this, SETTINGS("${key}_${tier.id}"), tier, IRConfig.generators.biomassGenerator, ::BiomassGeneratorScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> BiomassGeneratorBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val HEAT_GENERATOR_REGISTRY = MachineRegistry("heat_generator", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this, SETTINGS("${key}_${tier.id}").noOcclusion(), tier, IRConfig.generators.heatGenerator, ::HeatGeneratorScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> HeatGeneratorBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultFluidStorageProvider()
            .noModelProvider()

        val GAS_BURNING_GENERATOR_REGISTRY = MachineRegistry("gas_generator", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this, SETTINGS("${key}_${tier.id}").noOcclusion(), tier, IRConfig.generators.gasGenerator, ::GasBurningGeneratorScreenHandler
                )
            }
            .blockEntityProvider { { pos, state -> GasBurningGeneratorBlockEntity(pos, state) } }
            .defaultEnergyProvider()
            .defaultFluidStorageProvider()
            .defaultModelProvider()

        val LAZULI_FLUX_CONTAINER_REGISTRY = MachineRegistry("lazuli_flux_container", false)
            .blockProvider { tier -> LazuliFluxContainerBlock(this, SETTINGS("${key}_${tier.id}"), tier) }
            .blockEntityProvider { tier -> { pos, state -> LazuliFluxContainerBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .modelProvider { { id -> LazuliFluxContainerBlockStateModel(id) } }

        val ELECTRIC_FURNACE_REGISTRY = MachineRegistry("electric_furnace")
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"), tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.electricFurnaceMk1
                        Tier.MK2 -> IRConfig.machines.electricFurnaceMk2
                        Tier.MK3 -> IRConfig.machines.electricFurnaceMk3
                        else -> IRConfig.machines.electricFurnaceMk4
                    }, ::ElectricFurnaceScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> ElectricFurnaceBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .modelProvider { tier ->
                { id ->
                    MachineBlockStateModel(id).also {
                        it.workingOverlayIds.add(blockSpriteId("block/electric_furnace_emissive_on"))
                        it.tierOverlay(tier)
                    }
                }
            }

        val PULVERIZER_REGISTRY = MachineRegistry("pulverizer")
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.pulverizerMk1
                        Tier.MK2 -> IRConfig.machines.pulverizerMk2
                        Tier.MK3 -> IRConfig.machines.pulverizerMk3
                        else -> IRConfig.machines.pulverizerMk4
                    }, ::PulverizerScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> PulverizerBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val COMPRESSOR_REGISTRY = MachineRegistry("compressor")
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.compressorMk1
                        Tier.MK2 -> IRConfig.machines.compressorMk2
                        Tier.MK3 -> IRConfig.machines.compressorMk3
                        else -> IRConfig.machines.compressorMk4
                    }, ::CompressorScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> CompressorBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val SOLID_INFUSER_REGISTRY = MachineRegistry("solid_infuser")
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.infuserMk1
                        Tier.MK2 -> IRConfig.machines.infuserMk2
                        Tier.MK3 -> IRConfig.machines.infuserMk3
                        else -> IRConfig.machines.infuserMk4
                    }, ::SolidInfuserScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> SolidInfuserBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .modelProvider { tier ->
                { id ->
                    MachineBlockStateModel(id).also {
                        it.workingOverlayIds.add(blockSpriteId("block/solid_infuser_emissive_on"))
                        it.tierOverlay(tier)
                    }
                }
            }

        val SAWMILL_REGISTRY = MachineRegistry("sawmill")
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"), tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.sawmillMk1
                        Tier.MK2 -> IRConfig.machines.sawmillMk2
                        Tier.MK3 -> IRConfig.machines.sawmillMk3
                        else -> IRConfig.machines.sawmillMk4
                    }, ::SawmillScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> SawmillBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val RECYCLER_REGISTRY = MachineRegistry("recycler", false, Tier.MK2)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this, SETTINGS("${key}_${tier.id}"), tier, IRConfig.machines.recycler, ::RecyclerScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> RecyclerBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val SMELTER_REGISTRY = MachineRegistry("smelter", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this, SETTINGS("${key}_${tier.id}"), tier, IRConfig.machines.smelter, ::SmelterScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> SmelterBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultFluidStorageProvider()
            .defaultModelProvider(hasWorkingState = false)

        val CONDENSER_REGISTRY = MachineRegistry("condenser", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this, SETTINGS("${key}_${tier.id}"), tier, IRConfig.machines.condenser, ::CondenserScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> CondenserBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultFluidStorageProvider()
            .defaultModelProvider()

        val ELECTRIC_FURNACE_FACTORY_REGISTRY = MachineRegistry("electric_furnace_factory", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    IRConfig.machines.electricFurnaceFactory,
                    ::ElectricFurnaceFactoryScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> ElectricFurnaceFactoryBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .modelProvider {
                { id ->
                    MachineBlockStateModel(id).also {
                        it.baseSpriteId = blockSpriteId("block/electric_furnace")
                        it.factoryOverlay()
                    }
                }
            }

        val PULVERIZER_FACTORY_REGISTRY = MachineRegistry("pulverizer_factory", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    IRConfig.machines.pulverizerFactory,
                    ::PulverizerFactoryScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> PulverizerFactoryBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .modelProvider {
                { id ->
                    MachineBlockStateModel(id).also {
                        it.baseSpriteId = blockSpriteId("block/pulverizer")
                        it.factoryOverlay()
                    }
                }
            }

        val COMPRESSOR_FACTORY_REGISTRY = MachineRegistry("compressor_factory", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    IRConfig.machines.compressorFactory,
                    ::CompressorFactoryScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> CompressorFactoryBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .modelProvider {
                { id ->
                    MachineBlockStateModel(id).also {
                        it.baseSpriteId = blockSpriteId("block/compressor")
                        it.overlayIds.add(blockSpriteId("block/factory_overlay_compressor"))
                    }
                }
            }

        val SOLID_INFUSER_FACTORY_REGISTRY = MachineRegistry("solid_infuser_factory", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    IRConfig.machines.infuserFactory,
                    ::SolidInfuserFactoryScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> SolidInfuserFactoryBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .modelProvider {
                { id ->
                    MachineBlockStateModel(id).also {
                        it.baseSpriteId = blockSpriteId("block/solid_infuser")
                        it.factoryOverlay()
                    }
                }
            }

        val DRAIN_REGISTRY = MachineRegistry("drain", false, Tier.MK1)
            .blockProvider { tier ->
                MachineBlock(
                    this, SETTINGS("${key}_${tier.id}"), tier, IRConfig.machines.drain, null
                )
            }
            .blockEntityProvider { tier -> { pos, state -> DrainBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultFluidStorageProvider()
            .defaultModelProvider(hasWorkingState = false)

        val PUMP_REGISTRY = MachineRegistry("pump", false, Tier.MK1)
            .blockProvider { PumpBlock(this, SETTINGS("${key}_${it.id}").noOcclusion()) }
            .blockEntityProvider { tier -> { pos, state -> PumpBlockEntity(tier, pos, state) } }
            .energyProvider { { be, dir -> if (dir == Direction.UP) (be as? MachineBlockEntity<*>)?.storage?.getSideStorage(dir) else null } }
            .fluidStorageProvider { { be, dir -> if (be.blockState.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING) == dir) (be as PumpBlockEntity).fluidComponent else null } }
            .noModelProvider()

        val FLUID_INFUSER_REGISTRY = MachineRegistry("fluid_infuser", true)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.fluidInfuserMk1
                        Tier.MK2 -> IRConfig.machines.fluidInfuserMk2
                        Tier.MK3 -> IRConfig.machines.fluidInfuserMk3
                        else -> IRConfig.machines.fluidInfuserMk4
                    },
                    ::FluidInfuserScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> FluidInfuserBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultFluidStorageProvider()
            .defaultModelProvider()
        
        val ELECTROLYTIC_SEPARATOR_REGISTRY = MachineRegistry("electrolytic_separator", true)
            .blockProvider { tier ->
                ElectrolyticSeparatorBlock(this, SETTINGS("${key}_${tier.id}"), tier)
            }
            .blockEntityProvider { tier -> { pos, state -> ElectrolyticSeparatorBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultFluidStorageProvider()
            .defaultModelProvider()

        val CHOPPER_REGISTRY = MachineRegistry("chopper", true)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.chopperMk1
                        Tier.MK2 -> IRConfig.machines.chopperMk2
                        Tier.MK3 -> IRConfig.machines.chopperMk3
                        else -> IRConfig.machines.chopperMk4
                    }, ::ChopperScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> ChopperBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val FARMER_REGISTRY = MachineRegistry("farmer", true)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.farmerMk1
                        Tier.MK2 -> IRConfig.machines.farmerMk2
                        Tier.MK3 -> IRConfig.machines.farmerMk3
                        else -> IRConfig.machines.farmerMk4
                    }, ::FarmerScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> FarmerBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider(hasWorkingState = false)

        val SLAUGHTER_REGISTRY = MachineRegistry("slaughter", true)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.slaughterMk1
                        Tier.MK2 -> IRConfig.machines.slaughterMk2
                        Tier.MK3 -> IRConfig.machines.slaughterMk3
                        else -> IRConfig.machines.slaughterMk4
                    }, ::SlaughterScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> SlaughterBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider(hasWorkingState = false)

        val RANCHER_REGISTRY = MachineRegistry("rancher", true)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK1 -> IRConfig.machines.rancherMk1
                        Tier.MK2 -> IRConfig.machines.rancherMk2
                        Tier.MK3 -> IRConfig.machines.rancherMk3
                        else -> IRConfig.machines.rancherMk4
                    }, ::RancherScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> RancherBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val MINING_RIG_REGISTRY = MachineRegistry("mining_rig", false, Tier.MK4)
            .blockProvider { tier -> MiningRigBlock(this, SETTINGS("${key}_${tier.id}"), tier) }
            .blockEntityProvider { tier -> { pos, state -> MiningRigBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .modelProvider {
                { id -> MinerBlockStateModel(id) }
            }

        val DATA_CARD_WRITER_REGISTRY = MachineRegistry("data_card_writer", false, Tier.MK4)
            .blockProvider { tier -> HorizontalFacingMachineBlock(
                this,
                SETTINGS("${key}_${tier.id}"),
                tier,
                IRConfig.machines.dataCardWriter,
                ::DataCardWriterScreenHandler
            ) }
            .blockEntityProvider { tier -> { pos, state -> DataCardWriterBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .defaultModelProvider()

        val FISHER_REGISTRY = MachineRegistry("fisher", false, Tier.MK2, Tier.MK3, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}"),
                    tier,
                    when (tier) {
                        Tier.MK2 -> IRConfig.machines.fishingMk2
                        Tier.MK3 -> IRConfig.machines.fishingMk3
                        else -> IRConfig.machines.fishingMk4
                    }, ::FisherScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> FisherBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .noModelProvider()

        val DIRT_OXYGENATOR_REGISTRY = MachineRegistry("dirt_oxygenator", false, Tier.MK1)
            .blockProvider { DirtOxygenatorBlock(this, SETTINGS("${key}_${it.id}")) }
            .blockEntityProvider { { pos, state -> DirtOxygenatorBlockEntity(pos, state) } }
            .defaultEnergyProvider()
            .defaultFluidStorageProvider()
            .defaultModelProvider(hasWorkingState = false)

        val MODULAR_WORKBENCH_REGISTRY = MachineRegistry("modular_workbench", false, Tier.MK4)
            .blockProvider { tier ->
                HorizontalFacingMachineBlock(
                    this,
                    SETTINGS("${key}_${tier.id}").noOcclusion(),
                    tier,
                    IRConfig.machines.modularWorkbench,
                    ::ModularWorkbenchScreenHandler
                )
            }
            .blockEntityProvider { tier -> { pos, state -> ModularWorkbenchBlockEntity(tier, pos, state) } }
            .defaultEnergyProvider()
            .noModelProvider()

        val CHARGE_PAD_REGISTRY = MachineRegistry("charge_pad", false, Tier.MK4)
            .blockProvider { tier -> ChargePadBlock(this, SETTINGS("${key}_${tier.id}"), tier) }
            .blockEntityProvider { tier -> { pos, state -> ChargePadBlockEntity(tier, pos, state) } }
            .energyProvider { { be, dir -> if (dir == Direction.DOWN) (be as? ChargePadBlockEntity)?.energyIo else null } }
            .noModelProvider()

        val LASER_EMITTER_REGISTRY = MachineRegistry("laser_emitter", false, Tier.MK4)
            .blockProvider { LaserBlock(this, SETTINGS("${key}_${it.id}").noOcclusion()) }
            .blockEntityProvider { { pos, state -> LaserBlockEntity(pos, state) } }
            .energyProvider { { be, dir -> if (dir?.opposite == be.blockState.getValue(FacingMachineBlock.FACING)) (be as LaserBlockEntity).storage.getSideStorage(dir) else null } }
            .noModelProvider()

        val STEAM_TURBINE_REGISTRY = MachineRegistry("steam_turbine", false, Tier.MK4)
            .blockProvider { SteamTurbineBlock(this, SETTINGS("${key}_${it.id}").noOcclusion()) }
            .blockEntityProvider { { pos, state -> SteamTurbineBlockEntity(pos, state) } }
            .defaultFluidStorageProvider()
            .defaultModelProvider(true)
    }
}