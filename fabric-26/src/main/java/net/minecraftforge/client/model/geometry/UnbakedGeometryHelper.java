package net.minecraftforge.client.model.geometry;

import com.mojang.math.Transformation;
import dev.universalcraft.shim.ModelsBakedQuad;
import dev.universalcraft.shim.ModelsBlockElement;
import dev.universalcraft.shim.ModelsBlockElementFace;
import dev.universalcraft.shim.ModelsBlockFaceUV;
import dev.universalcraft.shim.ModelsBlockModel;
import dev.universalcraft.shim.ModelsModelState;
import dev.universalcraft.shim.ModelsTransformations;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.QuadTransformers;
import net.minecraftforge.client.model.SimpleModelState;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Forge's helpers for baking geometry. */
public final class UnbakedGeometryHelper {
    private static final Vector3f CENTER = new Vector3f(0.5F), MINUS_CENTER = new Vector3f(-0.5F);

    private UnbakedGeometryHelper() {}

    /** The elements of an item made of a sprite: front and back, and the edges of its opaque pixels. */
    public static List<ModelsBlockElement> createUnbakedItemElements(int layerIndex, SpriteContents sprite) {
        String key = "layer" + layerIndex;
        List<ModelsBlockElement> out = new ArrayList<>();
        Map<Direction, ModelsBlockElementFace> faces = new EnumMap<>(Direction.class);
        faces.put(Direction.SOUTH, new ModelsBlockElementFace(null, layerIndex, key, new ModelsBlockFaceUV(new float[] {0, 0, 16, 16}, 0)));
        faces.put(Direction.NORTH, new ModelsBlockElementFace(null, layerIndex, key, new ModelsBlockFaceUV(new float[] {16, 0, 0, 16}, 0)));
        out.add(new ModelsBlockElement(new Vector3f(0, 0, 7.5F), new Vector3f(16, 16, 8.5F), faces, null, true));
        out.addAll(sideElements(sprite, key, layerIndex));
        return out;
    }

    /** Only the opaque pixels of the sprite, front and back, and their edges. */
    public static List<ModelsBlockElement> createUnbakedItemMaskElements(int layerIndex, SpriteContents sprite) {
        List<ModelsBlockElement> out = createUnbakedItemElements(layerIndex, sprite);
        out.remove(0);
        int w = sprite.width(), h = sprite.height();
        BitSet opaque = new BitSet(w * h);
        sprite.getUniqueFrames().forEach(frame -> {
            for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) if (!sprite.isTransparent(frame, x, y)) opaque.set(x + y * w);
        });
        String key = "layer" + layerIndex;
        for (int y = 0; y < h; y++) {
            int start = -1;
            for (int x = 0; x <= w; x++) {
                boolean set = x < w && opaque.get(x + y * w);
                if (set && start < 0) start = x;
                if (!set && start >= 0) {
                    float u0 = 16.0F * start / w, u1 = 16.0F * x / w, v0 = 16.0F * y / h, v1 = 16.0F * (y + 1) / h;
                    Map<Direction, ModelsBlockElementFace> faces = new EnumMap<>(Direction.class);
                    faces.put(Direction.SOUTH, new ModelsBlockElementFace(null, layerIndex, key, new ModelsBlockFaceUV(new float[] {u0, v0, u1, v1}, 0)));
                    faces.put(Direction.NORTH, new ModelsBlockElementFace(null, layerIndex, key, new ModelsBlockFaceUV(new float[] {u1, v0, u0, v1}, 0)));
                    out.add(new ModelsBlockElement(new Vector3f(u0, 16 - v1, 7.5F), new Vector3f(u1, 16 - v0, 8.5F), faces, null, true));
                    start = -1;
                }
            }
        }
        return out;
    }

    private enum SpanFacing {
        UP(Direction.UP, 0, -1), DOWN(Direction.DOWN, 0, 1), LEFT(Direction.EAST, -1, 0), RIGHT(Direction.WEST, 1, 0);

        final Direction direction;
        final int dx, dy;

        SpanFacing(Direction direction, int dx, int dy) {
            this.direction = direction;
            this.dx = dx;
            this.dy = dy;
        }

        boolean horizontal() {
            return this == DOWN || this == UP;
        }
    }

    private static final class Span {
        final SpanFacing facing;
        int min, max;
        final int anchor;

        Span(SpanFacing facing, int at, int anchor) {
            this.facing = facing;
            min = max = at;
            this.anchor = anchor;
        }

        void expand(int at) {
            if (at < min) min = at;
            else if (at > max) max = at;
        }
    }

    /** The game's item model generator, as of 1.20.1: one element per run of exposed pixel edges. */
    private static List<ModelsBlockElement> sideElements(SpriteContents sprite, String key, int tint) {
        int w = sprite.width(), h = sprite.height();
        List<Span> spans = new ArrayList<>();
        sprite.getUniqueFrames().forEach(frame -> {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    boolean opaque = !transparent(sprite, frame, x, y, w, h);
                    for (SpanFacing f : SpanFacing.values()) {
                        if (opaque && transparent(sprite, frame, x + f.dx, y + f.dy, w, h)) span(spans, f, x, y);
                    }
                }
            }
        });
        List<ModelsBlockElement> out = new ArrayList<>();
        for (Span span : spans) {
            float x0 = 0, y0 = 0, x1 = 0, y1 = 0, u0 = 0, u1 = 0, v0 = 0, v1 = 0, su = 0, sv = 0;
            float min = span.min, max = span.max, anchor = span.anchor;
            switch (span.facing) {
                case UP -> {
                    u0 = x0 = min;
                    x1 = u1 = max + 1;
                    v0 = y0 = anchor;
                    v1 = y1 = anchor;
                    su = 16.0F / w;
                    sv = 16.0F / (h - 1);
                }
                case DOWN -> {
                    v1 = anchor;
                    v0 = anchor;
                    u0 = x0 = min;
                    x1 = u1 = max + 1;
                    y0 = anchor + 1;
                    y1 = anchor + 1;
                    su = 16.0F / w;
                    sv = 16.0F / (h - 1);
                }
                case LEFT -> {
                    u0 = x0 = anchor;
                    u1 = x1 = anchor;
                    v1 = min;
                    y0 = min;
                    y1 = v0 = max + 1;
                    su = 16.0F / (w - 1);
                    sv = 16.0F / h;
                }
                case RIGHT -> {
                    u1 = anchor;
                    u0 = anchor;
                    x0 = anchor + 1;
                    x1 = anchor + 1;
                    v1 = min;
                    y0 = min;
                    y1 = v0 = max + 1;
                    su = 16.0F / (w - 1);
                    sv = 16.0F / h;
                }
            }
            float pw = 16.0F / w, ph = 16.0F / h;
            x0 *= pw;
            x1 *= pw;
            y0 *= ph;
            y1 *= ph;
            y0 = 16.0F - y0;
            y1 = 16.0F - y1;
            u0 *= su;
            u1 *= su;
            v0 *= sv;
            v1 *= sv;
            Map<Direction, ModelsBlockElementFace> faces = new EnumMap<>(Direction.class);
            faces.put(span.facing.direction, new ModelsBlockElementFace(null, tint, key, new ModelsBlockFaceUV(new float[] {u0, v0, u1, v1}, 0)));
            switch (span.facing) {
                case UP -> out.add(new ModelsBlockElement(new Vector3f(x0, y0, 7.5F), new Vector3f(x1, y0, 8.5F), faces, null, true));
                case DOWN -> out.add(new ModelsBlockElement(new Vector3f(x0, y1, 7.5F), new Vector3f(x1, y1, 8.5F), faces, null, true));
                case LEFT -> out.add(new ModelsBlockElement(new Vector3f(x0, y0, 7.5F), new Vector3f(x0, y1, 8.5F), faces, null, true));
                case RIGHT -> out.add(new ModelsBlockElement(new Vector3f(x1, y0, 7.5F), new Vector3f(x1, y1, 8.5F), faces, null, true));
            }
        }
        return out;
    }

    private static boolean transparent(SpriteContents sprite, int frame, int x, int y, int w, int h) {
        return x < 0 || y < 0 || x >= w || y >= h || sprite.isTransparent(frame, x, y);
    }

    private static void span(List<Span> spans, SpanFacing facing, int x, int y) {
        int anchor = facing.horizontal() ? y : x, at = facing.horizontal() ? x : y;
        for (Span s : spans) {
            if (s.facing == facing && s.anchor == anchor) {
                s.expand(at);
                return;
            }
        }
        spans.add(new Span(facing, at, anchor));
    }

    /** Bakes each face of the elements with the sprite of its texture name. */
    public static List<ModelsBakedQuad> bakeElements(List<ModelsBlockElement> elements, Function<SpriteId, TextureAtlasSprite> sprites,
                                                     ModelsModelState state, Identifier name) {
        List<ModelsBakedQuad> out = new ArrayList<>();
        bakeElements(out::add, elements, sprites, state, name);
        return out;
    }

    public static void bakeElements(java.util.function.Consumer<ModelsBakedQuad> out, List<ModelsBlockElement> elements,
                                    Function<SpriteId, TextureAtlasSprite> sprites, ModelsModelState state, Identifier name) {
        for (ModelsBlockElement element : elements) {
            element.faces.forEach((side, face) -> {
                TextureAtlasSprite sprite = sprites.apply(new SpriteId(TextureAtlas.LOCATION_BLOCKS, Identifier.parse(face.texture)));
                out.accept(ModelsBlockModel.bakeFace(element, face, sprite, side, state, name));
            });
        }
    }

    /**
     * Quads baked without the model state's rotation, moved as if they had been baked with it and the root transform:
     * first the root transform, then the state's rotation about the block's centre.
     */
    public static IQuadTransformer applyRootTransform(ModelsModelState state, Transformation root) {
        Transformation rotation = ModelsTransformations.applyOrigin(state.transformation(), CENTER);
        return QuadTransformers.applying(rotation.compose(root));
    }

    /**
     * A model state whose rotation also applies the root transform first. The face baker turns about the block's
     * centre, so the root transform is moved to turn about the corner, where it was written.
     */
    public static ModelsModelState composeRootTransformIntoModelState(ModelsModelState state, Transformation root) {
        Transformation moved = ModelsTransformations.applyOrigin(root, MINUS_CENTER);
        return new SimpleModelState(state.transformation().compose(moved), state.isUvLocked());
    }
}
