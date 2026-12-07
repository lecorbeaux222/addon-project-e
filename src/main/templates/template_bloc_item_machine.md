# Template : bloc, item, machine (NeoForge 1.21.1)

Mod id : `addonprojecte` · Package : `com.addon.project`

Noms d'objets du template : **bloc**, **item**, **machine**.

La machine a 1 slot **input** et 1 slot **output**. Toutes les secondes, elle consomme 1 objet de l'input et met 1 `item` dans l'output.

- Entrée : clic droit avec un objet, ou entonnoir/tuyau par le **dessus**.
- Sortie : entonnoir/tuyau par les **autres faces** (extraction seulement).

Ce template n'utilise pas ProjectE. Tes fichiers `Config.java` et `addonprojecteClient.java` ne changent pas.

Fichiers à avoir dans `src/main/java/com/addon/project/` :

1. `addonprojecte.java` (remplace l'ancien)
2. `MachineBlock.java`
3. `MachineBlockEntity.java`
4. `ExtractOnlyHandler.java`

---

## 1. `addonprojecte.java`

```java
package com.addon.project;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@Mod(addonprojecte.MODID)
public class addonprojecte {
    public static final String MODID = "addonprojecte";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // ===== BLOC =====
    public static final DeferredBlock<Block> BLOC = BLOCKS.registerSimpleBlock("bloc",
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f));
    public static final DeferredItem<BlockItem> BLOC_ITEM = ITEMS.registerSimpleBlockItem("bloc", BLOC);

    // ===== ITEM =====
    public static final DeferredItem<Item> ITEM = ITEMS.registerSimpleItem("item", new Item.Properties());

    // ===== MACHINE =====
    public static final DeferredBlock<MachineBlock> MACHINE = BLOCKS.register("machine",
            () -> new MachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0f)));
    public static final DeferredItem<BlockItem> MACHINE_ITEM = ITEMS.registerSimpleBlockItem("machine", MACHINE);
    public static final Supplier<BlockEntityType<MachineBlockEntity>> MACHINE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("machine",
                    () -> BlockEntityType.Builder.of(MachineBlockEntity::new, MACHINE.get()).build(null));

    // ===== ONGLET CREATIF =====
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = CREATIVE_MODE_TABS.register("main_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.addonprojecte"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(BLOC_ITEM.get());
                        output.accept(ITEM.get());
                        output.accept(MACHINE_ITEM.get());
                    }).build());

    public addonprojecte(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerCapabilities);
    }

    // Entonnoirs et tuyaux : dessus = input, autres faces = output (extraction seulement)
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                MACHINE_BLOCK_ENTITY.get(),
                (be, side) -> side == Direction.UP ? be.getInput() : new ExtractOnlyHandler(be.getOutput())
        );
    }
}
```

Si tu veux garder ton `Config.java`, ajoute dans le constructeur le paramètre `ModContainer modContainer` et la ligne `modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);`.

---

## 2. `MachineBlock.java`

```java
package com.addon.project;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class MachineBlock extends BaseEntityBlock {
    public static final MapCodec<MachineBlock> CODEC = simpleCodec(MachineBlock::new);

    public MachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, addonprojecte.MACHINE_BLOCK_ENTITY.get(), MachineBlockEntity::serverTick);
    }

    // Clic droit avec un objet : il entre dans l'input
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && !stack.isEmpty()
                && level.getBlockEntity(pos) instanceof MachineBlockEntity be) {
            ItemStack rest = be.getInput().insertItem(0, stack.copy(), false);
            int inserted = stack.getCount() - rest.getCount();
            if (inserted > 0 && !player.isCreative()) {
                stack.shrink(inserted);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
```

---

## 3. `MachineBlockEntity.java`

```java
package com.addon.project;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

public class MachineBlockEntity extends BlockEntity {
    private int counter = 0;

    private final ItemStackHandler input = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler output = new ItemStackHandler(1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        super(addonprojecte.MACHINE_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity be) {
        be.counter++;
        if (be.counter % 20 != 0) return; // 1 fois par seconde

        // Rien dans l'input : on ne fait rien
        if (be.input.getStackInSlot(0).isEmpty()) return;

        // Résultat produit : à changer pour ta propre machine
        ItemStack result = new ItemStack(addonprojecte.ITEM.get());

        // Output plein : on ne fait rien (simulate = true : on teste sans rien changer)
        if (!be.output.insertItem(0, result.copy(), true).isEmpty()) return;

        be.input.extractItem(0, 1, false);
        be.output.insertItem(0, result, false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Input", input.serializeNBT(registries));
        tag.put("Output", output.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input.deserializeNBT(registries, tag.getCompound("Input"));
        output.deserializeNBT(registries, tag.getCompound("Output"));
    }

    public ItemStackHandler getInput() {
        return input;
    }

    public ItemStackHandler getOutput() {
        return output;
    }
}
```

---

## 4. `ExtractOnlyHandler.java`

```java
package com.addon.project;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public class ExtractOnlyHandler implements IItemHandler {
    private final ItemStackHandler delegate;

    public ExtractOnlyHandler(ItemStackHandler delegate) {
        this.delegate = delegate;
    }

    @Override
    public int getSlots() {
        return delegate.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return delegate.getStackInSlot(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack; // refuse tout
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return delegate.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return delegate.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }
}
```

---

## 5. Fichiers de ressources (noms et graphisme)

Dossier de base : `src/main/resources/assets/addonprojecte/`

### `lang/en_us.json`

Ajoute ces lignes à ton fichier (virgule entre chaque ligne, pas de virgule après la dernière du fichier) :

```json
"block.addonprojecte.bloc": "Bloc",
"item.addonprojecte.item": "Item",
"block.addonprojecte.machine": "Machine",
"itemGroup.addonprojecte": "Addon ProjectE"
```

### Blockstates : `blockstates/bloc.json` et `blockstates/machine.json`

```json
{ "variants": { "": { "model": "addonprojecte:block/bloc" } } }
```

Pour `machine.json`, remplace `block/bloc` par `block/machine`.

### Modèles de blocs : `models/block/bloc.json` et `models/block/machine.json`

```json
{
  "parent": "minecraft:block/cube_all",
  "textures": { "all": "addonprojecte:block/bloc" }
}
```

Pour `machine.json`, remplace `block/bloc` par `block/machine` dans la texture.

### Modèles d'items

`models/item/bloc.json` et `models/item/machine.json` :

```json
{ "parent": "addonprojecte:block/bloc" }
```

Pour `machine.json`, remplace `block/bloc` par `block/machine`.

`models/item/item.json` :

```json
{
  "parent": "minecraft:item/generated",
  "textures": { "layer0": "addonprojecte:item/item" }
}
```

### Textures (images PNG 16x16)

- `textures/block/bloc.png`
- `textures/block/machine.png`
- `textures/item/item.png`

---

## Pour créer un nouveau bloc, item ou machine

1. **Nouveau bloc simple** : copie les 2 lignes `BLOC` et `BLOC_ITEM` dans `addonprojecte.java`, change le nom `"bloc"` et les noms Java.
2. **Nouvel item** : copie la ligne `ITEM`, change le nom.
3. **Nouvelle machine** : copie `MachineBlock.java` et `MachineBlockEntity.java` (nouveaux noms de classes), puis copie les 3 lignes `MACHINE`, `MACHINE_ITEM`, `MACHINE_BLOCK_ENTITY` et la capability.
4. Pour chaque nouvel objet : ajoute `output.accept(...)` dans l'onglet, une ligne dans `en_us.json`, et les fichiers blockstate, modèles et textures.
