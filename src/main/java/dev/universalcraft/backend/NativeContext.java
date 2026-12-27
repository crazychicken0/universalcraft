package dev.universalcraft.backend;

import dev.universalcraft.api.UBlockSettings;
import dev.universalcraft.api.UEvent;
import dev.universalcraft.api.UEvents;
import dev.universalcraft.api.UItemSettings;
import dev.universalcraft.api.ULog;
import dev.universalcraft.api.UModContext;
import dev.universalcraft.forge.StartFailures;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;
import java.util.regex.Pattern;

/** One mod's context: its log and its registrations. */
final class NativeContext implements UModContext {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_./-]+");

    private final String id;
    private final ULog log;
    private boolean closed;

    NativeContext(String id) {
        this.id = id;
        Logger logger = LoggerFactory.getLogger(id);
        this.log = new ULog() {
            @Override
            public void info(String message) {
                logger.info("{}", message);
            }

            @Override
            public void warn(String message) {
                logger.warn("{}", message);
            }

            @Override
            public void error(String message) {
                logger.error("{}", message);
            }

            @Override
            public void error(String message, Throwable cause) {
                logger.error("{}", message, cause);
            }
        };
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public ULog log() {
        return log;
    }

    /** A listener's failure is named after its mod, then treated as a converted mod's: thrown on, or recorded by the deep dry run. */
    @Override
    public <E extends UEvent> void listen(Class<E> type, Consumer<E> action) {
        java.util.Objects.requireNonNull(action, "action");
        UEvents.listen(type, () -> true, event -> {
            try {
                action.accept(event);
            } catch (RuntimeException | Error e) {
                LoggerFactory.getLogger("UniversalCraft").error("Mod {} failed in its listener for {}", id, type.getSimpleName(), e);
                if (!StartFailures.deep()) throw e;
                StartFailures.report(id, "a listener for " + type.getName(), e);
            }
        });
    }

    /** Registering is over once {@code start} has returned: the game then closes its registries. */
    void close() {
        closed = true;
    }

    private ResourceLocation name(String name) {
        if (closed) throw new IllegalStateException("register only while start() runs");
        if (name == null || !NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("\"" + name + "\" is not a name: use lower case letters, digits and _ . - /");
        }
        return ResourceLocation.fromNamespaceAndPath(id, name);
    }

    @Override
    public String registerItem(String name, UItemSettings settings) {
        ResourceLocation full = name(name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, full);
        free(!BuiltInRegistries.ITEM.containsKey(full), "item", full);
        Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).stacksTo(settings.maxStack())));
        return full.toString();
    }

    @Override
    public String registerBlock(String name, UBlockSettings settings) {
        ResourceLocation full = name(name);
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, full);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, full);
        free(!BuiltInRegistries.BLOCK.containsKey(full), "block", full);
        free(!BuiltInRegistries.ITEM.containsKey(full), "item", full);
        int light = settings.light();
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().setId(key).strength(settings.strength()).lightLevel(s -> light);
        NativeVersion.sound(properties, settings.sound());
        NativeBlock block = new NativeBlock(properties, id, settings.onUse());
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        // The game does this for its own blocks only.
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            if (Block.BLOCK_STATE_REGISTRY.getId(state) < 0) Block.BLOCK_STATE_REGISTRY.add(state);
            state.initCache();
        }
        BlockItem item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix().stacksTo(settings.maxStack()));
        Registry.register(BuiltInRegistries.ITEM, itemKey, item);
        item.registerBlocks(Item.BY_BLOCK, item);
        return full.toString();
    }

    private static void free(boolean free, String kind, ResourceLocation id) {
        if (!free) throw new IllegalArgumentException("there already is an " + kind + " " + id);
    }
}
