// Parts of this file follow NeoForge (LGPL-2.1-only), Copyright (c) NeoForged and contributors.
// Changed for UniversalCraft; see THIRD-PARTY.md.
package net.neoforged.neoforge.registries;

import dev.universalcraft.neo.NeoRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** Collects registry entries; {@link NeoBootstrap} registers them once every mod has been constructed. */
public class DeferredRegister<T> {
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String namespace;
    private final Map<DeferredHolder<T, ? extends T>, Supplier<? extends T>> entries = new LinkedHashMap<>();
    private boolean attached;
    private IEventBus bus;
    private Registry<T> own;
    /** NeoForge's name for it: libraries' mixins shadow it, to refuse late entries. */
    private boolean seenRegisterEvent;

    protected DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
        this.registryKey = registryKey;
        this.namespace = namespace;
    }

    public static <T> DeferredRegister<T> create(Registry<T> registry, String namespace) {
        return new DeferredRegister<>(registry.key(), namespace);
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> key, String namespace) {
        return new DeferredRegister<>(key, namespace);
    }

    public static <B> DeferredRegister<B> create(ResourceLocation registryName, String namespace) {
        return new DeferredRegister<>(ResourceKey.<B>createRegistryKey(registryName), namespace);
    }

    public static Items createItems(String namespace) {
        return new Items(namespace);
    }

    public static Blocks createBlocks(String namespace) {
        return new Blocks(namespace);
    }

    public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> sup) {
        return register(name, (ResourceLocation id) -> sup.get());
    }

    public <I extends T> DeferredHolder<T, I> register(String name, Function<ResourceLocation, ? extends I> func) {
        if (attached && NeoRegistries.done()) {
            throw new IllegalStateException("Cannot register new entries after registration");
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(namespace, name);
        DeferredHolder<T, I> holder = createHolder(registryKey, id);
        if (entries.putIfAbsent(holder, () -> func.apply(id)) != null) {
            throw new IllegalArgumentException("Duplicate registration " + name);
        }
        return holder;
    }

    protected <I extends T> DeferredHolder<T, I> createHolder(ResourceKey<? extends Registry<T>> registry, ResourceLocation id) {
        return DeferredHolder.create(registry, id);
    }

    public TagKey<T> createTagKey(String path) {
        return createTagKey(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    public TagKey<T> createTagKey(ResourceLocation id) {
        return TagKey.create(registryKey, id);
    }

    public void register(IEventBus bus) {
        if (attached) throw new IllegalStateException("Cannot register DeferredRegister to more than one event bus.");
        attached = true;
        this.bus = bus;
        bus.addListener(RegisterEvent.class, this::addEntries);
        if (own != null) listRegistry();
    }

    public Collection<DeferredHolder<T, ? extends T>> getEntries() {
        return Collections.unmodifiableSet(entries.keySet());
    }

    /** The registry the entries go to, looked up when asked: a mod's own may not exist yet. */
    @SuppressWarnings("unchecked")
    public Supplier<Registry<T>> getRegistry() {
        return () -> own != null ? own : (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registryKey.location());
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return registryKey;
    }

    public ResourceLocation getRegistryName() {
        return registryKey.location();
    }

    public String getNamespace() {
        return namespace;
    }

    private void addEntries(RegisterEvent event) {
        if (!event.getRegistryKey().equals(registryKey)) return;
        seenRegisterEvent = true;
        entries.forEach((holder, sup) -> event.register(registryKey, holder.getId(), () -> sup.get()));
    }

    /** Not part of NeoForge: lets the bootstrap walk the entries. */
    public void forEachEntry(BiConsumer<ResourceKey<T>, Supplier<? extends T>> action) {
        entries.forEach((holder, sup) -> action.accept(holder.getKey(), sup));
    }

    /** A registry of the mod's own for this register, listed among the game's registries with the mod's other ones. */
    public Registry<T> makeRegistry(Consumer<RegistryBuilder<T>> customizer) {
        if (own != null) throw new IllegalStateException("This register already has a registry");
        RegistryBuilder<T> builder = new RegistryBuilder<>(registryKey);
        customizer.accept(builder);
        own = builder.create();
        if (bus != null) listRegistry();
        return own;
    }

    private void listRegistry() {
        bus.addListener(NewRegistryEvent.class, event -> event.register(own));
    }

    public static DataComponents createDataComponents(String namespace) {
        return new DataComponents(Registries.DATA_COMPONENT_TYPE, namespace);
    }

    public static DataComponents createDataComponents(ResourceKey<Registry<DataComponentType<?>>> registryKey, String namespace) {
        return new DataComponents(registryKey, namespace);
    }

    public static class DataComponents extends DeferredRegister<DataComponentType<?>> {
        protected DataComponents(ResourceKey<Registry<DataComponentType<?>>> key, String namespace) {
            super(key, namespace);
        }

        public <D> DeferredHolder<DataComponentType<?>, DataComponentType<D>> registerComponentType(String name,
                UnaryOperator<DataComponentType.Builder<D>> builder) {
            return this.<DataComponentType<D>>register(name, () -> builder.apply(DataComponentType.builder()).build());
        }
    }

    public static class Items extends DeferredRegister<Item> {        protected Items(String namespace) {
            super(Registries.ITEM, namespace);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <I extends Item> DeferredItem<I> register(String name, Function<ResourceLocation, ? extends I> func) {
            return (DeferredItem<I>) super.<I>register(name, func);
        }

        @Override
        public <I extends Item> DeferredItem<I> register(String name, Supplier<? extends I> sup) {
            return this.<I>register(name, (ResourceLocation id) -> sup.get());
        }

        @Override
        protected <I extends Item> DeferredItem<I> createHolder(ResourceKey<? extends Registry<Item>> registry, ResourceLocation id) {
            return DeferredItem.createItem(ResourceKey.create(registry, id));
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, Item.Properties props) {
            return registerSimpleBlockItem(name, block, () -> props);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, Supplier<Item.Properties> props) {
            return registerItem(name, p -> new BlockItem(block.get(), p.useBlockDescriptionPrefix()), props);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block, UnaryOperator<Item.Properties> props) {
            return registerSimpleBlockItem(name, block, () -> props.apply(new Item.Properties()));
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(String name, Supplier<? extends Block> block) {
            return registerSimpleBlockItem(name, block, () -> new Item.Properties());
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(Holder<Block> block, Item.Properties props) {
            return registerSimpleBlockItem(block, () -> props);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(Holder<Block> block, Supplier<Item.Properties> props) {
            return registerSimpleBlockItem(block.unwrapKey().orElseThrow().location().getPath(), block::value, props);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(Holder<Block> block, UnaryOperator<Item.Properties> props) {
            return registerSimpleBlockItem(block, () -> props.apply(new Item.Properties()));
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(Holder<Block> block) {
            return registerSimpleBlockItem(block, () -> new Item.Properties());
        }

        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> func, Item.Properties props) {
            return registerItem(name, func, () -> props);
        }

        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> func, Supplier<Item.Properties> props) {
            return this.<I>register(name, (ResourceLocation id) -> func.apply(props.get().setId(ResourceKey.create(Registries.ITEM, id))));
        }

        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> func, UnaryOperator<Item.Properties> props) {
            return registerItem(name, func, () -> props.apply(new Item.Properties()));
        }

        public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> func) {
            return registerItem(name, func, () -> new Item.Properties());
        }

        public DeferredItem<Item> registerSimpleItem(String name, Item.Properties props) {
            return registerItem(name, Item::new, props);
        }

        public DeferredItem<Item> registerSimpleItem(String name, Supplier<Item.Properties> props) {
            return registerItem(name, Item::new, props);
        }

        public DeferredItem<Item> registerSimpleItem(String name, UnaryOperator<Item.Properties> props) {
            return registerItem(name, Item::new, props);
        }

        public DeferredItem<Item> registerSimpleItem(String name) {
            return registerItem(name, Item::new);
        }
    }

    public static class Blocks extends DeferredRegister<Block> {
        protected Blocks(String namespace) {
            super(Registries.BLOCK, namespace);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <B extends Block> DeferredBlock<B> register(String name, Function<ResourceLocation, ? extends B> func) {
            return (DeferredBlock<B>) super.<B>register(name, func);
        }

        @Override
        public <B extends Block> DeferredBlock<B> register(String name, Supplier<? extends B> sup) {
            return this.<B>register(name, (ResourceLocation id) -> sup.get());
        }

        @Override
        protected <I extends Block> DeferredBlock<I> createHolder(ResourceKey<? extends Registry<Block>> registry, ResourceLocation id) {
            return DeferredBlock.createBlock(ResourceKey.create(registry, id));
        }

        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> func, BlockBehaviour.Properties props) {
            return registerBlock(name, func, () -> props);
        }

        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> func, Supplier<BlockBehaviour.Properties> props) {
            return this.<B>register(name, (ResourceLocation id) -> func.apply(props.get().setId(ResourceKey.create(Registries.BLOCK, id))));
        }

        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> func, UnaryOperator<BlockBehaviour.Properties> props) {
            return registerBlock(name, func, () -> props.apply(BlockBehaviour.Properties.of()));
        }

        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> func) {
            return registerBlock(name, func, () -> BlockBehaviour.Properties.of());
        }

        public DeferredBlock<Block> registerSimpleBlock(String name, BlockBehaviour.Properties props) {
            return registerBlock(name, Block::new, props);
        }

        public DeferredBlock<Block> registerSimpleBlock(String name, Supplier<BlockBehaviour.Properties> props) {
            return registerBlock(name, Block::new, props);
        }

        public DeferredBlock<Block> registerSimpleBlock(String name, UnaryOperator<BlockBehaviour.Properties> props) {
            return registerBlock(name, Block::new, props);
        }

        public DeferredBlock<Block> registerSimpleBlock(String name) {
            return registerBlock(name, Block::new);
        }
    }
}
