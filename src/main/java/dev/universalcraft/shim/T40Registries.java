package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * tinkers40: instruments and banner patterns were built-in registries up to 1.20.4; the game's data fills them now, so
 * the running game's registries are asked. A banner pattern also lost its short code ("mc"), kept here as the game's own
 * data fix from that change has it.
 */
public final class T40Registries {
    private T40Registries() { }

    /** code, id of every pattern 1.20.1 had. */
    private static final String[] CODES = ("b base bs stripe_bottom ts stripe_top ls stripe_left rs stripe_right cs stripe_center "
            + "ms stripe_middle drs stripe_downright dls stripe_downleft ss small_stripes cr cross sc straight_cross "
            + "ld diagonal_left rud diagonal_right lud diagonal_up_left rd diagonal_up_right vh half_vertical "
            + "vhr half_vertical_right hh half_horizontal hhb half_horizontal_bottom bl square_bottom_left "
            + "br square_bottom_right tl square_top_left tr square_top_right bt triangle_bottom tt triangle_top "
            + "bts triangles_bottom tts triangles_top mc circle mr rhombus bo border cbo curly_border bri bricks "
            + "gra gradient gru gradient_up cre creeper sku skull flo flower moj mojang glb globe pig piglin").split(" ");

    public static Registry<Instrument> instruments() {
        return WorldRegistries.current().lookupOrThrow(Registries.INSTRUMENT);
    }

    public static Registry<BannerPattern> bannerPatterns() {
        return WorldRegistries.current().lookupOrThrow(Registries.BANNER_PATTERN);
    }

    /** BannerPattern.byHash(code): the pattern with that code, or null as then. A mod's own are named by their id. */
    public static Holder<BannerPattern> byHash(String code) {
        String name = code;
        for (int i = 0; i < CODES.length; i += 2) {
            if (CODES[i].equals(code)) name = CODES[i + 1];
        }
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id == null) return null;
        return bannerPatterns().get(ResourceKey.create(Registries.BANNER_PATTERN, id)).orElse(null);
    }

    /** BannerPattern.getHashname(). */
    public static String hashname(BannerPattern pattern) {
        ResourceLocation id = bannerPatterns().getKey(pattern);
        if (id == null) return "";
        if (id.getNamespace().equals("minecraft")) {
            for (int i = 1; i < CODES.length; i += 2) {
                if (CODES[i].equals(id.getPath())) return CODES[i - 1];
            }
        }
        return id.toString();
    }
}
