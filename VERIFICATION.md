# Manual verification checklist — Industrial Revolution on Minecraft 26.2

Run the game yourself (`./gradlew runClient` / a dev install of `build/libs/indrev-1.17.0+26.2-BETA.jar`
with Fabric Loader 0.19.5, Fabric API 0.160.0+26.2, FLK 1.14.1, LibGui 17, Patchouli 26.2-94, REI 26.2.821).
Startup to the title screen HAS been launch-tested headlessly (Xvfb): all mixins apply, all content
registers, models bake, no crash reports. Everything below that involves a world or input still needs
your hands on it, ordered by likelihood of trouble.

## 1. Startup (highest value)
- [x] Client launches to title screen with no mixin errors in the log (verified headlessly; grep the
      log for `MixinApplyError`, `Critical injection failure`, `mixins.json` if you see odd behaviour).
- [x] Dedicated server boots (`./gradlew runServer`) and a new world loads — verified headlessly,
      "Done" in ~1.5s. One expected error remains: `indrev:distiller/salt_from_water` references
      `indrev:salt`, an item that was never registered (dead recipe already in 1.20.1).

## 1b. Late-port fixes (26.2 model pipeline — verified in the headless run)
- `Minecraft.setScreen` moved to `Gui`; `LivingEntity.nightVisionScale` moved to `GameRenderer`;
  `Inventory.getArmor(int)` → `player.getItemBySlot(EquipmentSlot.CHEST)`; `MultiPlayerGameMode.client`
  field renamed to `minecraft`.
- Item/Block constructors now require the registry id on their Properties up front
  (`Item.Properties().setId(ResourceKey)`, `BlockBehaviour.Properties.setId(ResourceKey)`) — every
  construction site passes it via `itemSettings(id)` / `Properties.withId(id)` in `utils.kt`.
- `AtlasManager.getAtlasOrThrow` is keyed by atlas *definition* id (`AtlasIds.BLOCKS` =
  `minecraft:blocks`), not the texture location (`TextureAtlas.LOCATION_BLOCKS`) — all call sites updated.
- The model baker only resolves models reachable from blockstate/item JSON. Pipe/cable/servo sub-models
  are referenced only from code, so `BasePipeBlockStateModel.bakeModelQuads` now loads their JSON
  directly and wraps it in a minimal `ResolvedModel`.
- Fabric's `registerBlockStateResolver` throws on duplicate registration; `MachineRegistry.MAP` holds
  one entry per tier (all pointing at the same registry), so `IRModelManagers` iterates
  `MAP.values.distinct()` and derives the model id per tier (creative → mk4, as in 1.20.1).
- Hidden machine blocks get an empty block-state model (1.20.1 `EmptyModel` parity) instead of a
  missing-model warning.
- Pipe/cable item models now point at the `*_center_*` sub-models; the old parents
  (`block/cable_mk1` etc.) never existed — upstream bug from 1.20.1, items rendered as missing texture.

## 1c. Data pack migration (server-side — verified in the headless server run)
- Tag folders are singular in 26.2: `tags/item`, `tags/block`, `tags/fluid` (was `items`/`blocks`/`fluids`)
  — renamed across the `indrev`, `c`, `fabric` and `minecraft` data namespaces.
- All 512 recipe files converted: ingredients are plain strings now (`#tag:` prefix for tags, e.g.
  `"#c:tin_plates"`), results use `{"id": ...}`, cooking time key is lowercase `cookingtime`, and
  indrev machine recipes use the codec shape `ingredients: [{"ingredient": ..., "count": N}]` with
  `output` as an array (single objects wrapped; `"item": "empty"` placeholders dropped).
- Advancement display icons: `{"item": ...}` → `{"id": ...}`.
- Worldgen: lake features need the new `can_place_feature` / `can_replace_with_*` keys; placed
  features reference configured features by id (no more inlined objects); uniform int providers
  lost their `"value"` wrapper.
- `minecraft:grass` item renamed to `minecraft:grass_block` (2 recipes updated).
- Recipe outputs are now lazy `ItemStackTemplate`s (`OutputEntry.template`) — constructing an
  `ItemStack` during registry load fails with "Components not bound yet".

## 2. World & block entities (persistence was heavily reworked)
- [ ] Create new world; place + break a machine (generator, electric furnace, pulverizer) — no `ClassCastException` from block entity loaders.
- [ ] Save & reload the world; machine inventory/energy/progress restores (BEs now save via
      `ValueOutput` and machine inventories via `ItemStack.CODEC`; old 1.20.1 `Inventory` NBT will NOT load — items in machine slots are expected to be lost on upgrade).
- [ ] Fluid tank: fill, break, pick up, place, contents survive (tank data component).
- [ ] Cable/pipe networks: place cables, connect generators & machines, energy flows; fluid and item pipes transfer; save/reload keeps networks (network state now saved through the new codec-based `SavedDataType`).
- [ ] Servos on fluid/item pipes route items/fluids; settings persist after reload.

## 3. Machines
- [ ] Electric furnace smelts (smelting recipes are bridged into IR via `MixinAbstractCookingRecipe`) and spawns XP on the craft.
- [ ] Rancher: breeds animals (feeding), kills with a sword from input, sword takes damage.
- [ ] Slaughter machine kills mobs with sword damage applied; enchants on sword count.
- [ ] Chopper: axes chop logs, bonemeal grows saplings, swords cut bamboo; bone meal consumed.
- [ ] Biomass composter produces biomass; methane captured.
- [ ] Miner / mining rig with data card: card fills, modifier items (richness/speed/size) apply — tooltip on data card items shows level info.
- [ ] Laser machine + capsule: crafting completes, capsule block keeps its stack when broken.
- [ ] Modular workbench: installs modules onto armor/tools, crafts modules (module recipes show in GUI).
- [ ] Solar generator generates only during the day (uses new `isBrightOutside`).

## 4. Items
- [ ] Tools (tin/copper/steel pickaxe/axe/sword/shovel/hoe) mine correctly and repair with ingots.
- [ ] Mining drill / modular drill: mining, blacklist positions, range/fortune/silk modules.
- [ ] Gamer axe: toggle on (creative-axe behaviour), uses energy, damage buffs from sharpness module.
- [ ] Jetpack: fill with fuel tank, fly, HUD shows fuel.
- [ ] Modular armor: install modules, protection shield charges, night vision works while worn,
      piglin tricker fools piglins, elytra module glides (elytra now uses new render-layer pipeline).
- [ ] Energy reader on a machine shows LF values.
- [ ] Guide book opens (Patchouli).

## 5. GUI / client rendering
- [ ] Every machine screen opens (LibGui 17): slots, progress bars, energy bars render.
- [ ] Config tab: IO configuration side buttons work (redstone/item/fluid toggles).
- [ ] Pipe covers render (cover state + connection types sync to client).
- [ ] Modular armor renders on the player (module textures, colored armor, elytra).
- [ ] Heliostat selection with screwdriver renders ghost blocks in-world.

## 6. Recipes / REI
- [ ] REI loads; machine recipes (compressor, sawmill, pulverizer, etc.) appear in categories.
- [ ] Craft some IR machines; recipes are data-driven from `data/indrev/recipe*/` JSONs and parse
      (check log for "Skipping loading recipe" / codec errors on world load).
- [ ] Tool material repair tags work (anvil repair with matching ingot).

## Known intentional regressions (from the port, listed so you don't chase ghosts)
1. **Ore loot tables**: the datagen `ORE_DROP` factory is stubbed (`return null`) — silk-touch-aware
   ore drops aren't regenerated; ore blocks may fall back to plain self-drop tables.
2. **Gamer axe / dynamic attribute mixin removed**: vanilla's `ItemStack.getAttributeModifiers`
   no longer exists (attributes are a data component), so the custom per-stack attribute override
   was dropped; gamer axe attack bonus now comes only from the module multiplier at swing time.
3. **Enchantment predicate mixin removed**: custom enchantment levels no longer count inside
   vanilla `ItemPredicate` enchantment conditions (silk-touch checks etc. see only real enchants).
4. **Player dimension-change network cleanup**: `triggerDimensionChangeTriggers` was removed from
   ServerPlayer, so on-dimension-change the mod syncs via tick detection but no longer notifies
   fluid/item networks of the player leaving the old dimension (stale cache entries possible).
5. **Rancher feeding** no longer calls protected `Mob.usePlayerItem`; it just shrinks the stack —
   container-item behaviour (buckets) may differ.
6. **Deepslate variant block tags** — `BlockTags.SAPLINGS` is referenced by path `minecraft:saplings`
   via a hand-built tag key in the chopper; confirm it resolves (it points at vanilla data).
7. **Dead distiller recipe** — `data/indrev/recipe/distiller/salt_from_water.json` references
   `indrev:salt`, which was never registered (also true in 1.20.1); it logs one parse error per
   server start. Delete the file if the noise bothers you.
8. **Copper armor/tool repair tags** pointed at the non-existent `indrev:copper_ingot` (upstream bug);
   they now use vanilla `minecraft:copper_ingot`.
