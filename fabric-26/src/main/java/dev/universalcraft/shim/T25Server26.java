package dev.universalcraft.shim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/** tinkers25, 26.4: 1.20.1 members that code on a server uses and the game no longer has. */
public final class T25Server26 {
    private T25Server26() { }

    /** The game takes the clicked spot now; 1.20.1's interactOn had none, so the entity's own origin is given. */
    public static InteractionResult interactOn(Player player, Entity target, InteractionHand hand) {
        return player.interactOn(target, hand, Vec3.ZERO);
    }

    // ---- DyeColor: the colours became client data; these are 1.20.1's own values, in the order of DyeColor.

    private static final int[] DIFFUSE = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
            0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};
    private static final int[] TEXT = {16777215, 16738335, 16711935, 10141901, 16776960, 12582656, 16738740, 8421504,
            13882323, 65535, 10494192, 255, 9127187, 65280, 16711680, 0};

    public static float[] diffuseColors(DyeColor dye) {
        int c = DIFFUSE[dye.getId()];
        return new float[] {(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f};
    }

    /** 1.21.1 packed the same palette as opaque ARGB. */
    public static int diffuseColor(DyeColor dye) {
        return 0xFF000000 | DIFFUSE[dye.getId()];
    }

    public static int textColor(DyeColor dye) {
        return TEXT[dye.getId()];
    }

    /** Forge's DyeColor.getTag: forge:dyes/name. */
    public static TagKey<Item> dyeTag(DyeColor dye) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("forge", "dyes/" + dye.getName()));
    }

    /** Forge's DyeColor.getColor(stack): a dye item's colour, else the colour whose forge:dyes tag holds it, else null. */
    public static DyeColor colorOf(ItemStack stack) {
        DyeColor dye = stack.get(DataComponents.DYE);
        if (dye != null) return dye;
        for (DyeColor color : DyeColor.values()) {
            if (stack.is(dyeTag(color))) return color;
        }
        return null;
    }

    /** Forge's TntBlock.onCaughtFire: light it. */
    public static void onCaughtFire(TntBlock tnt, BlockState state, Level level, BlockPos pos, Direction face, LivingEntity igniter) {
        TntBlock.prime(level, pos, igniter, ItemStack.EMPTY);
    }

    public static TagKey<Item> trimTemplates() {
        return TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace("trim_templates"));
    }

    public static Optional<Holder.Reference<TrimMaterial>> trimMaterial(RegistryAccess access, ItemStack stack) {
        Holder<TrimMaterial> material = stack.get(DataComponents.PROVIDES_TRIM_MATERIAL);
        if (material == null) return Optional.empty();
        return material.unwrapKey().flatMap(key -> access.lookupOrThrow(Registries.TRIM_MATERIAL).get(key));
    }

    /**
     * A pattern no longer names its template item (the smithing recipe pairs them): the template's own name does, for the
     * game's templates and any named the same way. Others answer empty.
     */
    public static Optional<Holder.Reference<TrimPattern>> trimPattern(RegistryAccess access, ItemStack stack) {
        Identifier item = stack.getItem().builtInRegistryHolder().key().identifier();
        String suffix = "_armor_trim_smithing_template";
        if (!item.getPath().endsWith(suffix)) return Optional.empty();
        ResourceKey<TrimPattern> key = ResourceKey.create(Registries.TRIM_PATTERN, Identifier.fromNamespaceAndPath(
                item.getNamespace(), item.getPath().substring(0, item.getPath().length() - suffix.length())));
        return access.lookupOrThrow(Registries.TRIM_PATTERN).get(key);
    }

    /** teleport(x, y, z, yRot, xRot, relative movements); the set's constants keep their names. */
    public static void teleport(ServerGamePacketListenerImpl connection, double x, double y, double z, float yRot, float xRot, Set<?> relative) {
        Set<Relative> kept = EnumSet.noneOf(Relative.class);
        for (Object r : relative) kept.add(Relative.valueOf(((Enum<?>) r).name()));
        connection.teleport(new PositionMoveRotation(new Vec3(x, y, z), Vec3.ZERO, yRot, xRot), kept);
    }

    /** 1.20.1's getTimeOfDay: the sun's place in the day, from 0 at noon. */
    public static float timeOfDay(Level level, float partialTicks) {
        double day = level.getOverworldClockTime() / 24000.0 - 0.25;
        double part = day - Math.floor(day);
        double eased = 0.5 - Math.cos(part * Math.PI) / 2.0;
        return (float) (part * 2.0 + eased) / 3.0f;
    }

    /** Items' EntityTag, applied to the placed entity. */
    public static void updateCustomEntityTag(Level level, Player player, Entity entity, CompoundTag tag) {
        if (tag == null) return;
        tag.getCompound("EntityTag").ifPresent(data ->
                EntityType.updateCustomEntityTag(level, player, entity, TypedEntityData.of(entity.getType(), data)));
    }

    public static boolean isEnchantable(Item item, ItemStack stack) {
        return stack.isEnchantable();
    }

    public static boolean brush(BrushableBlockEntity block, long gameTime, Player player, Direction side) {
        return block.brush(gameTime, (ServerLevel) block.getLevel(), player, side, player.getMainHandItem());
    }

    /** slotChangedCraftingGrid is protected and takes the server's level and a recipe hint now. */
    public static void slotChangedCraftingGrid(AbstractContainerMenu menu, Level level, Player player, CraftingContainer grid,
            ResultContainer result) {
        if (!(level instanceof ServerLevel server)) return; // the game computes it on the server only, as before
        try {
            for (Method m : CraftingMenu.class.getDeclaredMethods()) {
                if (m.getName().equals("slotChangedCraftingGrid") && m.getParameterCount() == 6) {
                    m.setAccessible(true);
                    m.invoke(null, menu, server, player, grid, result, null);
                    return;
                }
            }
            throw new IllegalStateException("no slotChangedCraftingGrid in this version");
        } catch (InvocationTargetException e) {
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
