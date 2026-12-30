package dev.universalcraft.shim;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.PermissionSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** Recipes, ingredients, enchantments, potions and single methods that changed. Used by rules/world.rules. */
@SuppressWarnings({"unchecked", "rawtypes"})
public final class WorldMore {
    private WorldMore() {
    }

    // Ingredients and recipes.
    public static Ingredient ofTag(TagKey<Item> tag) {
        // The tag may not be loaded yet; it fills up when it is.
        return Ingredient.of((HolderSet<Item>) WorldRegistries.getOrCreateTag(BuiltInRegistries.ITEM, tag));
    }

    /** Ingredients made of stacks matched the item only, whatever data the stack had. */
    public static Ingredient ofStacks(ItemStack... stacks) {
        return Ingredient.of(java.util.Arrays.stream(stacks).filter(s -> !s.isEmpty()).map(ItemStack::getItem));
    }

    /** Older Forge Ingredient.of accepted streams that contain ItemStacks and ItemLikes. */
    public static Ingredient ofMixed(Stream<?> values) {
        return Ingredient.of(values.map(value -> value instanceof ItemStack stack ? stack.getItem() : (ItemLike) value));
    }

    public static ItemStack[] getItems(Ingredient i) {
        try {
            return i.items().map(h -> new ItemStack((Holder<Item>) h)).toArray(ItemStack[]::new);
        } catch (IllegalStateException unbound) {
            // 1.20.1 Forge exposed the vanilla horse foods as a built-in Ingredient. On 26.4 that tag can be
            // absent altogether, so Moonlight's registerHorseFood cannot enumerate it before a world is loaded.
            if (unbound.getMessage() == null || !unbound.getMessage().contains("minecraft:horse_food")) throw unbound;
            return C27Animals.defaultHorseFood().items().map(h -> new ItemStack((Holder<Item>) h)).toArray(ItemStack[]::new);
        }
    }

    /** Without the empty places a shaped recipe used to list: ingredients cannot be empty any more. */
    public static NonNullList<Ingredient> ingredients(Recipe<?> r) {
        NonNullList<Ingredient> out = NonNullList.create();
        if (r instanceof net.minecraft.world.item.crafting.ShapedRecipe s) {
            // 1.20.1 listed every slot of the grid, width times height, the empty ones too: a book lays them out by index.
            for (java.util.Optional<Ingredient> slot : s.getIngredients()) out.add(slot.orElseGet(OldIngredients::empty));
            return out;
        }
        if (!r.placementInfo().isImpossibleToPlace()) out.addAll(r.placementInfo().ingredients());
        return out;
    }

    public static ItemStack resultItem(Recipe<?> r, net.minecraft.core.HolderLookup.Provider registries) {
        List<RecipeDisplay> shown = r.display();
        if (shown.isEmpty()) return ItemStack.EMPTY;
        return shown.get(0).result().resolveForFirstStack(new ContextMap.Builder()
                .withParameter(SlotDisplayContext.REGISTRIES, registries).create(SlotDisplayContext.CONTEXT));
    }

    public static ItemStack resultItemOld(Recipe<?> r, net.minecraft.core.RegistryAccess registries) { return resultItem(r, registries); }

    /** In singleplayer the server in the same process has the recipes; a server elsewhere sends them (ClientRecipes). */
    public static RecipeManager recipes(Level level) {
        MinecraftServer server = level.getServer();
        if (server == null && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) server = Client.server();
        if (server != null) return server.getRecipeManager();
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) return ClientRecipes.current();
        throw new UnsupportedOperationException("there is no server to ask for recipes");
    }

    private static final class Client {
        static MinecraftServer server() { return net.minecraft.client.Minecraft.getInstance().getSingleplayerServer(); }
    }

    private static ResourceKey<Recipe<?>> recipe(ResourceLocation id) { return ResourceKey.create(Registries.RECIPE, id); }
    public static RecipeHolder newHolder(ResourceLocation id, Recipe<?> r) { return new RecipeHolder(recipe(id), r); }
    public static ResourceLocation holderId(RecipeHolder<?> r) { return r.id().location(); }
    public static Optional byKey(RecipeManager m, ResourceLocation id) { return m.byKey(recipe(id)); }
    public static Optional bareByKey(RecipeManager m, ResourceLocation id) { return m.byKey(recipe(id)).map(RecipeHolder::value); }
    /**
     * Player.awardRecipes before 1.20.2 took the recipes themselves; the game now takes their holders, so each bare recipe
     * is looked up in the server's recipe manager. One the manager does not hold can not be awarded and is left out.
     */
    public static int awardRecipes(net.minecraft.world.entity.player.Player player, java.util.Collection<?> recipes) {
        if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return 0;
        List<RecipeHolder<?>> holders = new ArrayList<>();
        for (Object r : recipes) {
            if (r instanceof RecipeHolder<?> holder) {
                holders.add(holder);
                continue;
            }
            for (RecipeHolder<?> h : level.getServer().getRecipeManager().getRecipes()) {
                if (h.value() == r) {
                    holders.add(h);
                    break;
                }
            }
        }
        return player.awardRecipes(holders);
    }
    public static List allFor(RecipeManager m, RecipeType type) {
        List out = new ArrayList<>();
        for (RecipeHolder<?> r : m.getRecipes()) if (r.value().getType() == type) out.add(r);
        return out;
    }

    private static final Map<Object, ResourceLocation> LISTED = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

    public static java.util.Collection bareRecipes(RecipeManager m) {
        List<Object> out = new ArrayList<>();
        LISTED.clear();
        for (RecipeHolder<?> r : m.getRecipes()) {
            LISTED.put(r.value(), r.id().location());
            out.add(r.value());
        }
        return out;
    }

    /** Recipe.getId before 1.20.2: a recipe listed by the manager, else a mod's own recipe that still has the method. */
    public static ResourceLocation recipeId(Recipe<?> recipe) {
        ResourceLocation id = LISTED.get(recipe);
        if (id != null) return id;
        for (String name : new String[] {"method_8114", "getId", "m_6423_"}) {
            try {
                return (ResourceLocation) recipe.getClass().getMethod(name).invoke(recipe);
            } catch (NoSuchMethodException e) {
                // the next name
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("The id of a recipe " + recipe + " is not known: it is not one the recipe manager listed");
    }

    public static List bareAllFor(RecipeManager m, RecipeType type) {
        List out = new ArrayList<>();
        for (Object r : allFor(m, type)) out.add(((RecipeHolder<?>) r).value());
        return out;
    }

    public static List matching(RecipeManager m, RecipeType type, RecipeInput input, Level level) {
        List<RecipeHolder> out = new ArrayList<>();
        for (Object r : allFor(m, type)) if (((RecipeHolder) r).value().matches(input, level)) out.add((RecipeHolder) r);
        out.sort(Comparator.comparing(r -> resultItem(r.value(), level.registryAccess()).getItem().getDescriptionId()));
        return out;
    }

    // Enchantments, which 1.20.1 kept in a built-in registry.
    public static Enchantment enchantment(ResourceKey<Enchantment> key) {
        Optional<? extends HolderLookup.RegistryLookup<Enchantment>> all = WorldRegistries.current().lookup(Registries.ENCHANTMENT);
        if (all.isPresent()) {
            return all.get().get(key).map(Holder::value).orElseThrow(() -> new IllegalStateException("There is no enchantment " + key));
        }
        return LATER.computeIfAbsent(key, k -> {
            // client27: mods set up enchantments before any world exists (Tinkers: which slots protection works in).
            org.slf4j.LoggerFactory.getLogger("UniversalCraft").warn("Enchantment {} is only known while a world is loaded, since Minecraft 1.21: "
                    + "a mod asked for it before that and got a stand-in; slots it sets on it apply to the real one", k);
            return new Enchantment(net.minecraft.network.chat.Component.literal(k.toString()),
                    Enchantment.definition(HolderSet.direct(), 1, 1, Enchantment.constantCost(1), Enchantment.constantCost(1), 1),
                    HolderSet.direct(), net.minecraft.core.component.DataComponentMap.EMPTY);
        });
    }

    private static final Map<ResourceKey<Enchantment>, Enchantment> LATER = new java.util.concurrent.ConcurrentHashMap<>();

    /** The stand-in handed out for an enchantment before worlds existed, if the real one is this; else null. */
    static Enchantment standIn(Enchantment real) {
        if (LATER.isEmpty()) return null;
        return WorldRegistries.current().lookup(Registries.ENCHANTMENT).flatMap(r -> r.listElements()
                .filter(h -> h.value() == real).findFirst()).map(h -> LATER.get(h.key())).orElse(null);
    }

    /** The key of a stand-in handed out before worlds existed, or null. */
    static ResourceKey<Enchantment> laterKey(Object enchantment) {
        for (Map.Entry<ResourceKey<Enchantment>, Enchantment> early : LATER.entrySet()) {
            if (early.getValue() == enchantment) return early.getKey();
        }
        return null;
    }

    private static Holder<Enchantment> held(Enchantment e) {
        Registry<Enchantment> all = WorldRegistries.current().lookupOrThrow(Registries.ENCHANTMENT);
        // A stand-in from before the world loaded, which a mod may have kept, means the real one.
        for (Map.Entry<ResourceKey<Enchantment>, Enchantment> early : LATER.entrySet()) {
            if (early.getValue() == e) return all.getOrThrow(early.getKey());
        }
        Holder<Enchantment> h = WorldRegistries.holder(all, e);
        if (h.kind() != Holder.Kind.REFERENCE) throw new IllegalStateException("unregistered enchantment " + e.description().getString());
        return h;
    }

    public static void enchant(ItemStack s, Enchantment e, int level) { if (!(e instanceof C27Enchantment)) s.enchant(held(e), level); }
    // members26: what getItemEnchantmentLevel reads, the stack's enchantments; it takes an ItemInstance since 26.1.
    public static int stackLevel(Enchantment e, ItemStack s) { return e instanceof C27Enchantment ? 0 : s.getEnchantments().getLevel(held(e)); } // client27: a mod's own is on nothing
    public static int wornLevel(Enchantment e, LivingEntity who) { return e instanceof C27Enchantment ? 0 : EnchantmentHelper.getEnchantmentLevel(held(e), who); }
    public static Map getEnchantments(ItemStack s) {
        Map<Enchantment, Integer> out = new LinkedHashMap<>();
        EnchantmentHelper.getEnchantmentsForCrafting(s).entrySet().forEach(e -> out.put(e.getKey().value(), e.getIntValue()));
        return out;
    }

    public static void setEnchantments(Map<Enchantment, Integer> all, ItemStack s) {
        ItemEnchantments.Mutable out = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        all.forEach((e, level) -> { if (e != null && !(e instanceof C27Enchantment)) out.set(held(e), level); });
        EnchantmentHelper.setEnchantments(s, out.toImmutable());
    }

    public static boolean isCurse(Enchantment e) { return held(e).is(net.minecraft.tags.EnchantmentTags.CURSE); }

    // Potions.
    private static final Potion NO_POTION = new Potion("empty");
    public static Potion noPotion() { return NO_POTION; }
    public static Potion potion(Holder<Potion> h) { return h.value(); }
    private static PotionContents contents(ItemStack s) { return s.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY); }
    public static Potion getPotion(ItemStack s) { return contents(s).potion().map(Holder::value).orElse(NO_POTION); }
    public static ItemStack setPotion(ItemStack s, Potion p) {
        PotionContents old = contents(s);
        Optional<Holder<Potion>> now = p == NO_POTION ? Optional.empty() : Optional.of(WorldRegistries.holder(BuiltInRegistries.POTION, p));
        s.set(DataComponents.POTION_CONTENTS, new PotionContents(now, old.customColor(), old.customEffects(), old.customName()));
        return s;
    }

    public static List<MobEffectInstance> potionEffects(ItemStack s) {
        List<MobEffectInstance> out = new ArrayList<>();
        contents(s).getAllEffects().forEach(out::add);
        return out;
    }

    public static List<MobEffectInstance> customEffects(ItemStack s) { return new ArrayList<>(contents(s).customEffects()); }
    public static ItemStack setCustomEffects(ItemStack s, Collection<MobEffectInstance> effects) {
        if (effects.isEmpty()) return s;
        PotionContents old = contents(s);
        List<MobEffectInstance> all = new ArrayList<>(old.customEffects());
        all.addAll(effects);
        s.set(DataComponents.POTION_CONTENTS, new PotionContents(old.potion(), old.customColor(), all, old.customName()));
        return s;
    }

    private static final int NO_EFFECTS = 0xF800F8, WATER = 0x385DC6;
    public static int stackColor(ItemStack s) {
        PotionContents c = contents(s);
        if (c.customColor().isPresent()) return c.customColor().get();
        return c.potion().isEmpty() && c.customEffects().isEmpty() ? NO_EFFECTS : effectsColor(potionEffects(s));
    }

    public static int potionColor(Potion p) { return p == NO_POTION ? NO_EFFECTS : effectsColor(p.getEffects()); }
    /** The new methods set the alpha bits, which were zero. */
    public static int effectsColor(Collection<MobEffectInstance> effects) {
        java.util.OptionalInt c = PotionContents.getColorOptional(effects);
        return c.isPresent() ? c.getAsInt() & 0xFFFFFF : effects.isEmpty() ? WATER : 0;
    }

    public static Multimap<Attribute, AttributeModifier> stackModifiers(ItemStack s, EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> out = LinkedHashMultimap.create();
        s.forEachModifier(slot, (attribute, modifier) -> out.put(attribute.value(), modifier));
        return out;
    }

    // Tags and tabs, by helpers that the Forge loaders add to the game.
    public static TagKey<Item> itemTag(ResourceLocation id) { return TagKey.create(Registries.ITEM, id); }
    public static TagKey<Block> blockTag(ResourceLocation id) { return TagKey.create(Registries.BLOCK, id); }
    public static TagKey<Fluid> fluidTag(ResourceLocation id) { return TagKey.create(Registries.FLUID, id); }
    /** As FabricItemGroup does: Fabric gives such tabs a place on a further page. */
    public static CreativeModeTab.Builder newTab() { return new CreativeModeTab.Builder(null, -1); }
    public static ItemStack stackRemainder(ItemStack s) { return WorldItems.hasRemainder(s.getItem()) ? s.getItem().getCraftingRemainder() : ItemStack.EMPTY; }
    public static boolean stackHasRemainder(ItemStack s) { return WorldItems.hasRemainder(s.getItem()); }

    // Single methods.
    /** The sea level the old climate methods had built in. */
    public static int oldSeaLevel() { return 63; }
    public static float one() { return 1; }
    public static float ticksPerSecond() { return 20; }
    public static HolderGetter<Item> itemHolders() { return BuiltInRegistries.ITEM; }
    public static DustParticleOptions newDust(Vector3f color, float scale) { return new DustParticleOptions(ARGB.color(new Vec3(color)), scale); }
    public static float[] textureColors(DyeColor c) {
        int argb = c.getTextureDiffuseColor();
        return new float[] {ARGB.red(argb) / 255F, ARGB.green(argb) / 255F, ARGB.blue(argb) / 255F};
    }

    public static Vector3f textureVector(int argb) { return ARGB.vector3fFromRGB24(argb); }
    public static EquipmentSlot slotFor(InteractionHand hand) { return hand.asEquipmentSlot(); }
    public static boolean shouldRenderFace(BlockState state, BlockGetter level, BlockPos pos, Direction side, BlockPos other) {
        return Block.shouldRenderFace(state, level.getBlockState(other), side);
    }

    public static ResourceLocation defaultFont() { return ResourceLocation.withDefaultNamespace("default"); }
    public static Direction fromDelta(int x, int y, int z) {
        for (Direction d : Direction.values()) if (d.getStepX() == x && d.getStepY() == y && d.getStepZ() == z) return d;
        return null;
    }

    public static void teleportTo(ServerPlayer p, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
        p.teleportTo(level, x, y, z, Set.of(), yaw, pitch, true);
    }

    public static void tryClear(Object o) { if (o instanceof Clearable c) c.clearContent(); }
    public static BlockState setChunkBlock(LevelChunk c, BlockPos pos, BlockState state, boolean moved) {
        return c.setBlockState(pos, state, moved ? Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON : Block.UPDATE_ALL);
    }

    public static AABB boxOf(BlockPos a, BlockPos b) { return new AABB(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ()); }
    public static boolean suggestionPermission(Object source, int level) { return source instanceof PermissionSource p && p.hasPermission(level); }
    public static float seenPercent(Vec3 center, Entity e) { return ServerExplosion.getSeenPercent(center, e); }
    public static ItemStack omenBanner(HolderGetter patterns) { return Raid.getOminousBannerInstance(patterns); }
    public static ItemStack omenBannerNow() { return Raid.getOminousBannerInstance(WorldRegistries.current().lookupOrThrow(Registries.BANNER_PATTERN)); }
    public static GameRules allRules() { return new GameRules(FeatureFlags.REGISTRY.allFlags()); }
    public static ResourceLocation soundId(SoundEvent s) { return s.location(); }
    public static ServerLevel serverOf(Entity e) { return WorldEntities.serverLevel(e); }
    public static int chunkX(net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket p) { return p.pos().x; }
    public static int chunkZ(net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket p) { return p.pos().z; }
}
