package dev.universalcraft.shim;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.ARGB;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * tinkers17 (26.4 only): 1.20.1 members whose 1.21.10 shims do not link on 26.4 (see not-ported.txt), written again
 * against 26.4. Rules: tinkers17-26.rules.
 */
public final class T17Shims26 {
    private T17Shims26() {
    }

    /** 1.20.1 Item.getCraftingRemainingItem(): the remainder item, or null. 26.4 keeps a template of a stack. */
    public static Item remainder(Item item) {
        ItemStackTemplate left = item.getCraftingRemainder();
        return left == null ? null : left.item().value();
    }

    /** 1.20.1 Item.getDescription(): Component.translatable(getDescriptionId()). */
    public static Component itemDescription(Item item) {
        return Component.translatable(item.getDescriptionId());
    }

    /**
     * 1.20.1 Inventory.placeItemBackInInventory(stack) = (stack, true): the stack goes into the inventory (the client
     * is told), what does not fit is dropped. The server decides that alone, as the game's own menus do when they give
     * items back (AbstractContainerMenu.clearContainer: Prediction.SERVER_ONLY).
     */
    public static void placeItemBack(Inventory inventory, ItemStack stack) {
        inventory.placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
    }

    /** 1.20.1 Player.hasPermissions(level): permission level at least level (0 always). */
    public static boolean hasPermissions(Player player, int level) {
        if (level <= 0) return true;
        Permission permission = switch (level) {
            case 1 -> Permissions.COMMANDS_MODERATOR;
            case 2 -> Permissions.COMMANDS_GAMEMASTER;
            case 3 -> Permissions.COMMANDS_ADMIN;
            default -> Permissions.COMMANDS_OWNER;
        };
        return player.permissions().hasPermission(permission);
    }

    /** 1.20.1 new DustParticleOptions(Vector3f rgb, scale); the colour packed as the 1.21.10 shim (WorldMore.newDust) does. */
    public static DustParticleOptions newDust(Vector3f color, float scale) {
        return new DustParticleOptions(ARGB.color(new Vec3(color.x(), color.y(), color.z())), scale);
    }

    /** 1.20.1 DyeColor.getMapColor(): the game's dye to map colour table. */
    public static MapColor dyeMapColor(DyeColor color) {
        return MapColor.DYE_TO_DEFAULT_COLOR.pick(color);
    }

    // ---- MobType damage bonus (Mantle's CombatHelper) ----

    private record Asked(LivingEntity entity, M26MobType type) { }

    private static final ThreadLocal<Asked> ASKED = new ThreadLocal<>();

    /** LivingEntity.getMobType(): M26Mantle's answer; the entity is remembered for getDamageBonus right after it. */
    public static M26MobType mobType(LivingEntity entity) {
        M26MobType type = M26Mantle.mobType(entity);
        ASKED.set(new Asked(entity, type));
        return type;
    }

    /**
     * 1.20.1 EnchantmentHelper.getDamageBonus(stack, mobType): the sum of the stack's enchantments' bonus against that
     * kind of mob (Sharpness, Smite, Bane of Arthropods). Enchantments are data-driven now and ask the target entity
     * itself, so the bonus is EnchantmentHelper.modifyDamage on base damage 0 against the entity whose getMobType was
     * asked last on this thread, when that is the type given (mods write getDamageBonus(stack, target.getMobType())).
     * Without such an entity (the type came from MobType.UNDEFINED, for a target that is not living) there is no target
     * to ask and the bonus is 0.
     */
    public static float damageBonus(ItemStack stack, M26MobType type) {
        Asked asked = ASKED.get();
        ASKED.remove();
        if (asked == null || asked.type() != type || !(asked.entity().level() instanceof ServerLevel level)) return 0;
        return EnchantmentHelper.modifyDamage(level, stack, asked.entity(), level.damageSources().generic(), 0);
    }
}
