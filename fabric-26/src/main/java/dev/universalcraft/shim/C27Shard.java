package dev.universalcraft.shim;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;

/**
 * RenderStateShard, CompositeState and its builder of 1.20.1 (class rules in client27-26.rules). 26.4 describes a render
 * type with a pipeline and a RenderSetup instead; these only keep what a mod said, and {@link C27Render} picks the
 * game's render type that draws it. The constants are those the old class had, so that the mod's render type classes,
 * which inherit them through {@link C27RenderTypeBase}, find them.
 */
@SuppressWarnings({"unused", "checkstyle:ConstantName"})
public class C27Shard {
    protected final String name;

    public C27Shard(String name, Runnable setup, Runnable clear) {
        this.name = name;
    }

    public void setupRenderState() {
    }

    public void clearRenderState() {
    }

    @Override
    public String toString() {
        return name;
    }

    public static class TransparencyStateShard extends C27Shard {
        public TransparencyStateShard(String name, Runnable setup, Runnable clear) {
            super(name, setup, clear);
        }
    }

    public static class ShaderStateShard extends C27Shard {
        public ShaderStateShard(Supplier<?> shader) {
            super("shader", null, null);
        }

        public ShaderStateShard() {
            super("shader", null, null);
        }
    }

    public static class EmptyTextureStateShard extends C27Shard {
        public EmptyTextureStateShard(Runnable setup, Runnable clear) {
            super("texture", setup, clear);
        }

        public EmptyTextureStateShard() {
            super("texture", null, null);
        }

        Optional<Identifier> cutout() {
            return Optional.empty();
        }
    }

    public static class TextureStateShard extends EmptyTextureStateShard {
        public final Optional<Identifier> texture;
        protected boolean blur;
        protected boolean mipmap;

        public TextureStateShard(Identifier texture, boolean blur, boolean mipmap) {
            this.texture = Optional.ofNullable(texture);
            this.blur = blur;
            this.mipmap = mipmap;
        }

        @Override
        Optional<Identifier> cutout() {
            return texture;
        }
    }

    public static class TexturingStateShard extends C27Shard {
        public TexturingStateShard(String name, Runnable setup, Runnable clear) {
            super(name, setup, clear);
        }
    }

    public static class BooleanStateShard extends C27Shard {
        public BooleanStateShard(String name, Runnable setup, Runnable clear, boolean enabled) {
            super(name, setup, clear);
        }
    }

    public static class LightmapStateShard extends BooleanStateShard {
        public LightmapStateShard(boolean on) {
            super(on ? "lightmap" : "no_lightmap", null, null, on);
        }
    }

    public static class OverlayStateShard extends BooleanStateShard {
        public OverlayStateShard(boolean on) {
            super(on ? "overlay" : "no_overlay", null, null, on);
        }
    }

    public static class CullStateShard extends BooleanStateShard {
        final boolean cull;

        public CullStateShard(boolean cull) {
            super(cull ? "cull" : "no_cull", null, null, cull);
            this.cull = cull;
        }
    }

    public static class DepthTestStateShard extends C27Shard {
        final boolean off;

        public DepthTestStateShard(String name, int func) {
            super(name, null, null);
            this.off = func == 519; // GL_ALWAYS
        }
    }

    public static class WriteMaskStateShard extends C27Shard {
        public WriteMaskStateShard(boolean color, boolean depth) {
            super("write_mask", null, null);
        }
    }

    public static class LayeringStateShard extends C27Shard {
        public LayeringStateShard(String name, Runnable setup, Runnable clear) {
            super(name, setup, clear);
        }
    }

    public static class OutputStateShard extends C27Shard {
        public OutputStateShard(String name, Runnable setup, Runnable clear) {
            super(name, setup, clear);
        }
    }

    public static class ColorLogicStateShard extends C27Shard {
        public ColorLogicStateShard(String name, Runnable setup, Runnable clear) {
            super(name, setup, clear);
        }
    }

    public static class LineStateShard extends C27Shard {
        public LineStateShard(OptionalDouble width) {
            super("line_width", null, null);
        }
    }

    /** RenderType.CompositeState: what was set, and whether it affects an outline. */
    public static final class CompositeState {
        public EmptyTextureStateShard textureState = NO_TEXTURE;
        TransparencyStateShard transparency = NO_TRANSPARENCY;
        DepthTestStateShard depth = LEQUAL_DEPTH_TEST;
        CullStateShard cull = CULL;
        LayeringStateShard layering = NO_LAYERING;

        public static CompositeStateBuilder builder() {
            return new CompositeStateBuilder();
        }
    }

    public static final class CompositeStateBuilder {
        private final CompositeState state = new CompositeState();

        public CompositeStateBuilder setTextureState(EmptyTextureStateShard s) {
            state.textureState = s;
            return this;
        }

        public CompositeStateBuilder setShaderState(ShaderStateShard s) {
            return this;
        }

        public CompositeStateBuilder setTransparencyState(TransparencyStateShard s) {
            state.transparency = s;
            return this;
        }

        public CompositeStateBuilder setDepthTestState(DepthTestStateShard s) {
            state.depth = s;
            return this;
        }

        public CompositeStateBuilder setCullState(CullStateShard s) {
            state.cull = s;
            return this;
        }

        public CompositeStateBuilder setLightmapState(LightmapStateShard s) {
            return this;
        }

        public CompositeStateBuilder setOverlayState(OverlayStateShard s) {
            return this;
        }

        public CompositeStateBuilder setLayeringState(LayeringStateShard s) {
            state.layering = s;
            return this;
        }

        public CompositeStateBuilder setOutputState(OutputStateShard s) {
            return this;
        }

        public CompositeStateBuilder setTexturingState(TexturingStateShard s) {
            return this;
        }

        public CompositeStateBuilder setWriteMaskState(WriteMaskStateShard s) {
            return this;
        }

        public CompositeStateBuilder setLineState(LineStateShard s) {
            return this;
        }

        public CompositeStateBuilder setColorLogicState(ColorLogicStateShard s) {
            return this;
        }

        public CompositeState createCompositeState(boolean outline) {
            return state;
        }
    }

    private static TransparencyStateShard transparency(String name) {
        return new TransparencyStateShard(name, null, null);
    }

    private static LayeringStateShard layering(String name) {
        return new LayeringStateShard(name, null, null);
    }

    private static OutputStateShard output(String name) {
        return new OutputStateShard(name, null, null);
    }

    private static TexturingStateShard texturing(String name) {
        return new TexturingStateShard(name, null, null);
    }

    public static final TransparencyStateShard NO_TRANSPARENCY = transparency("no_transparency");
    public static final TransparencyStateShard ADDITIVE_TRANSPARENCY = transparency("additive_transparency");
    public static final TransparencyStateShard LIGHTNING_TRANSPARENCY = transparency("lightning_transparency");
    public static final TransparencyStateShard GLINT_TRANSPARENCY = transparency("glint_transparency");
    public static final TransparencyStateShard CRUMBLING_TRANSPARENCY = transparency("crumbling_transparency");
    public static final TransparencyStateShard TRANSLUCENT_TRANSPARENCY = transparency("translucent_transparency");

    public static final ShaderStateShard NO_SHADER = new ShaderStateShard();
    public static final ShaderStateShard POSITION_COLOR_LIGHTMAP_SHADER = NO_SHADER, POSITION_SHADER = NO_SHADER,
            POSITION_COLOR_TEX_SHADER = NO_SHADER, POSITION_TEX_SHADER = NO_SHADER, POSITION_COLOR_TEX_LIGHTMAP_SHADER = NO_SHADER,
            POSITION_COLOR_SHADER = NO_SHADER, BLOCK_SHADER = NO_SHADER, RENDERTYPE_SOLID_SHADER = NO_SHADER,
            RENDERTYPE_CUTOUT_MIPPED_SHADER = NO_SHADER, RENDERTYPE_CUTOUT_SHADER = NO_SHADER, RENDERTYPE_TRANSLUCENT_SHADER = NO_SHADER,
            RENDERTYPE_TRANSLUCENT_MOVING_BLOCK_SHADER = NO_SHADER, RENDERTYPE_TRANSLUCENT_NO_CRUMBLING_SHADER = NO_SHADER,
            RENDERTYPE_ARMOR_CUTOUT_NO_CULL_SHADER = NO_SHADER, RENDERTYPE_ENTITY_SOLID_SHADER = NO_SHADER,
            RENDERTYPE_ENTITY_CUTOUT_SHADER = NO_SHADER, RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER = NO_SHADER,
            RENDERTYPE_ENTITY_CUTOUT_NO_CULL_Z_OFFSET_SHADER = NO_SHADER, RENDERTYPE_ITEM_ENTITY_TRANSLUCENT_CULL_SHADER = NO_SHADER,
            RENDERTYPE_ENTITY_TRANSLUCENT_CULL_SHADER = NO_SHADER, RENDERTYPE_ENTITY_TRANSLUCENT_SHADER = NO_SHADER,
            RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER = NO_SHADER, RENDERTYPE_ENTITY_SMOOTH_CUTOUT_SHADER = NO_SHADER,
            RENDERTYPE_BEACON_BEAM_SHADER = NO_SHADER, RENDERTYPE_ENTITY_DECAL_SHADER = NO_SHADER,
            RENDERTYPE_ENTITY_NO_OUTLINE_SHADER = NO_SHADER, RENDERTYPE_ENTITY_SHADOW_SHADER = NO_SHADER,
            RENDERTYPE_ENTITY_ALPHA_SHADER = NO_SHADER, RENDERTYPE_EYES_SHADER = NO_SHADER, RENDERTYPE_ENERGY_SWIRL_SHADER = NO_SHADER,
            RENDERTYPE_LEASH_SHADER = NO_SHADER, RENDERTYPE_WATER_MASK_SHADER = NO_SHADER, RENDERTYPE_OUTLINE_SHADER = NO_SHADER,
            RENDERTYPE_ARMOR_GLINT_SHADER = NO_SHADER, RENDERTYPE_ARMOR_ENTITY_GLINT_SHADER = NO_SHADER,
            RENDERTYPE_GLINT_TRANSLUCENT_SHADER = NO_SHADER, RENDERTYPE_GLINT_SHADER = NO_SHADER,
            RENDERTYPE_GLINT_DIRECT_SHADER = NO_SHADER, RENDERTYPE_ENTITY_GLINT_SHADER = NO_SHADER,
            RENDERTYPE_ENTITY_GLINT_DIRECT_SHADER = NO_SHADER, RENDERTYPE_CRUMBLING_SHADER = NO_SHADER,
            RENDERTYPE_TEXT_SHADER = NO_SHADER, RENDERTYPE_TEXT_BACKGROUND_SHADER = NO_SHADER,
            RENDERTYPE_TEXT_INTENSITY_SHADER = NO_SHADER, RENDERTYPE_TEXT_SEE_THROUGH_SHADER = NO_SHADER,
            RENDERTYPE_TEXT_BACKGROUND_SEE_THROUGH_SHADER = NO_SHADER, RENDERTYPE_TEXT_INTENSITY_SEE_THROUGH_SHADER = NO_SHADER,
            RENDERTYPE_LIGHTNING_SHADER = NO_SHADER, RENDERTYPE_TRIPWIRE_SHADER = NO_SHADER, RENDERTYPE_END_PORTAL_SHADER = NO_SHADER,
            RENDERTYPE_END_GATEWAY_SHADER = NO_SHADER, RENDERTYPE_LINES_SHADER = NO_SHADER, RENDERTYPE_GUI_SHADER = NO_SHADER,
            RENDERTYPE_GUI_OVERLAY_SHADER = NO_SHADER, RENDERTYPE_GUI_TEXT_HIGHLIGHT_SHADER = NO_SHADER,
            RENDERTYPE_GUI_GHOST_RECIPE_OVERLAY_SHADER = NO_SHADER, RENDERTYPE_BREEZE_WIND_SHADER = NO_SHADER;

    public static final EmptyTextureStateShard NO_TEXTURE = new EmptyTextureStateShard();
    public static final TextureStateShard BLOCK_SHEET_MIPPED = new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, true);
    public static final TextureStateShard BLOCK_SHEET = new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false);

    public static final TexturingStateShard DEFAULT_TEXTURING = texturing("default_texturing");
    public static final TexturingStateShard GLINT_TEXTURING = texturing("glint_texturing");
    public static final TexturingStateShard ENTITY_GLINT_TEXTURING = texturing("entity_glint_texturing");

    public static final LightmapStateShard LIGHTMAP = new LightmapStateShard(true);
    public static final LightmapStateShard NO_LIGHTMAP = new LightmapStateShard(false);
    public static final OverlayStateShard OVERLAY = new OverlayStateShard(true);
    public static final OverlayStateShard NO_OVERLAY = new OverlayStateShard(false);
    public static final CullStateShard CULL = new CullStateShard(true);
    public static final CullStateShard NO_CULL = new CullStateShard(false);

    public static final DepthTestStateShard NO_DEPTH_TEST = new DepthTestStateShard("always", 519);
    public static final DepthTestStateShard EQUAL_DEPTH_TEST = new DepthTestStateShard("==", 514);
    public static final DepthTestStateShard LEQUAL_DEPTH_TEST = new DepthTestStateShard("<=", 515);
    public static final DepthTestStateShard GREATER_DEPTH_TEST = new DepthTestStateShard(">", 516);

    public static final WriteMaskStateShard COLOR_DEPTH_WRITE = new WriteMaskStateShard(true, true);
    public static final WriteMaskStateShard COLOR_WRITE = new WriteMaskStateShard(true, false);
    public static final WriteMaskStateShard DEPTH_WRITE = new WriteMaskStateShard(false, true);

    public static final LayeringStateShard NO_LAYERING = layering("no_layering");
    public static final LayeringStateShard POLYGON_OFFSET_LAYERING = layering("polygon_offset_layering");
    public static final LayeringStateShard VIEW_OFFSET_Z_LAYERING = layering("view_offset_z_layering");

    public static final OutputStateShard MAIN_TARGET = output("main_target");
    public static final OutputStateShard OUTLINE_TARGET = output("outline_target");
    public static final OutputStateShard TRANSLUCENT_TARGET = output("translucent_target");
    public static final OutputStateShard PARTICLES_TARGET = output("particles_target");
    public static final OutputStateShard WEATHER_TARGET = output("weather_target");
    public static final OutputStateShard CLOUDS_TARGET = output("clouds_target");
    public static final OutputStateShard ITEM_ENTITY_TARGET = output("item_entity_target");

    public static final ColorLogicStateShard NO_COLOR_LOGIC = new ColorLogicStateShard("no_color_logic", null, null);
    public static final ColorLogicStateShard OR_REVERSE_COLOR_LOGIC = new ColorLogicStateShard("or_reverse", null, null);

    public static final LineStateShard DEFAULT_LINE = new LineStateShard(OptionalDouble.of(1.0));
}
