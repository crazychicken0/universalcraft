package dev.universalcraft.shim;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * The rendering calls of 1.20.1 mods that 26.4 no longer has (client27-26.rules). Render types are chosen among the
 * game's own by what the old state said: the texture, the vertex format, the transparency and whether depth is tested.
 * What the game has no render type for is drawn plainly and logged once.
 */
public final class C27Render {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    private static final Set<String> SAID = ConcurrentHashMap.newKeySet();

    private C27Render() {
    }

    static void once(String key, String message) {
        if (SAID.add(key)) LOG.warn("UniversalCraft: {}", message);
    }

    // ---- render types ----

    public static RenderType create(String name, VertexFormat format, PrimitiveTopology mode, int bufferSize,
                                    boolean crumbling, boolean sort, C27Shard.CompositeState state) {
        boolean translucent = state.transparency != C27Shard.NO_TRANSPARENCY;
        boolean seeThrough = state.depth.off;
        if (translucent && state.transparency != C27Shard.TRANSLUCENT_TRANSPARENCY) {
            once("blend:" + name, "render type " + name + " blends with " + state.transparency + ", drawn with plain alpha blending");
        }
        Identifier texture = state.textureState.cutout().orElse(null);
        boolean lines = mode == PrimitiveTopology.LINES || mode == PrimitiveTopology.DEBUG_LINES || mode == PrimitiveTopology.DEBUG_LINE_STRIP;
        if (lines) {
            if (seeThrough) once("lines:" + name, "lines of render type " + name + " are depth tested here");
            return RenderTypes.linesTranslucent();
        }
        if (texture == null) {
            if (seeThrough) once("flat:" + name, "untextured render type " + name + " is depth tested here");
            return RenderTypes.debugQuads();
        }
        if (mode != PrimitiveTopology.QUADS) once("mode:" + name, "render type " + name + " draws " + mode + ", which is drawn as quads");
        if (format.contains("UV1") && format.contains("Normal")) {
            if (translucent) return RenderTypes.entityTranslucent(texture);
            return state.cull.cull ? RenderTypes.entityCutoutCull(texture) : RenderTypes.entityCutout(texture);
        }
        // Position, colour, texture and light: the text types are exactly that, blended, lit and fogged.
        if (seeThrough) return RenderTypes.textSeeThrough(texture);
        if (state.layering != C27Shard.NO_LAYERING) return RenderTypes.textPolygonOffset(texture);
        return RenderTypes.text(texture);
    }

    /** The chunk layers, for mods that check a block's layer is one of them. */
    public static java.util.List<RenderType> chunkBufferLayers() {
        return java.util.List.of(solid(), cutout(), translucent());
    }

    public static RenderType translucent() {
        return RenderTypes.translucentMovingBlock();
    }

    public static RenderType solid() {
        return RenderTypes.solidMovingBlock();
    }

    public static RenderType cutout() {
        return RenderTypes.cutoutMovingBlock();
    }

    public static RenderType entitySolid(Identifier texture) {
        return RenderTypes.entitySolid(texture);
    }

    public static RenderType entityCutoutNoCull(Identifier texture) {
        return T40Glint.remember(RenderTypes.entityCutout(texture), texture);
    }

    public static RenderType entityCutoutNoCullOutline(Identifier texture, boolean outline) {
        return RenderTypes.entityCutout(texture, outline);
    }

    public static RenderType entityTranslucent(Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    public static RenderType entityTranslucentOutline(Identifier texture, boolean outline) {
        return RenderTypes.entityTranslucent(texture, outline);
    }

    public static RenderType entityTranslucentCull(Identifier texture) {
        return RenderTypes.entityTranslucentCull(texture);
    }

    public static RenderType entityTranslucentEmissive(Identifier texture) {
        return RenderTypes.entityTranslucentEmissive(texture);
    }

    public static RenderType text(Identifier texture) {
        return RenderTypes.text(texture);
    }

    public static RenderType eyes(Identifier texture) {
        return RenderTypes.eyes(texture);
    }

    /** The "name" of a render type. */
    public static String name(RenderType type) {
        return (String) read(RenderType.class, "name", type);
    }

    /** CompositeRenderType.state: the texture the type draws with, which is what old code reads it for. */
    public static C27Shard.CompositeState state(RenderType type) {
        C27Shard.CompositeState out = new C27Shard.CompositeState();
        Object setup = read(RenderType.class, "state", type);
        Map<?, ?> textures = (Map<?, ?>) read(RenderSetup.class, "textures", setup);
        Object binding = textures.get("Sampler0");
        if (binding != null) {
            try {
                Method location = binding.getClass().getDeclaredMethod("location");
                location.setAccessible(true);
                out.textureState = new C27Shard.TextureStateShard((Identifier) location.invoke(binding), false, false);
            } catch (ReflectiveOperationException e) {
                once("texture", "cannot read the texture of a render type: " + e);
            }
        }
        return out;
    }

    private static Object read(Class<?> owner, String field, Object of) {
        try {
            Field f = owner.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(of);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("UniversalCraft: no " + owner.getName() + "." + field, e);
        }
    }

    // ---- vertex formats ----

    /** DefaultVertexFormat.ELEMENT_*: the element of the game's entity format with the same meaning. */
    public static VertexFormatElement elementPosition() {
        return DefaultVertexFormat.ENTITY.getElement("Position");
    }

    public static VertexFormatElement elementColor() {
        return DefaultVertexFormat.ENTITY.getElement("Color");
    }

    public static VertexFormatElement elementUv0() {
        return DefaultVertexFormat.ENTITY.getElement("UV0");
    }

    public static VertexFormatElement elementUv1() {
        return DefaultVertexFormat.ENTITY.getElement("UV1");
    }

    public static VertexFormatElement elementUv2() {
        return DefaultVertexFormat.ENTITY.getElement("UV2");
    }

    public static VertexFormatElement elementNormal() {
        return DefaultVertexFormat.ENTITY.getElement("Normal");
    }

    /** Padding: 26.4 pads by itself, so this marks an element to leave out. */
    public static VertexFormatElement elementPadding() {
        VertexFormatElement e = elementNormal();
        return new VertexFormatElement("Padding", e.offset(), e.format());
    }

    /** new VertexFormat(elements by name). */
    public static VertexFormat format(ImmutableMap<String, VertexFormatElement> elements) {
        VertexFormat.Builder builder = VertexFormat.builder(0);
        for (VertexFormatElement e : elements.values()) {
            if (!e.name().equals("Padding")) builder.addAttribute(e.name(), e.format());
        }
        return builder.build();
    }

    // ---- light ----

    public static int lightPack(int block, int sky) {
        return LightCoordsUtil.pack(block, sky);
    }

    public static int lightBlock(int packed) {
        return LightCoordsUtil.block(packed);
    }

    public static int lightSky(int packed) {
        return LightCoordsUtil.sky(packed);
    }

    public static float brightness(DimensionType dimension, int level) {
        return Lightmap.getBrightness(dimension, level);
    }

    public static int lightColor(BlockAndTintGetter level, BlockPos pos) {
        return LightCoordsUtil.getLightCoords(level, pos);
    }

    // ---- world rendering ----

    /** LevelRenderer.renderShape: the edges of the shape as lines. */
    public static void renderShape(PoseStack pose, VertexConsumer out, VoxelShape shape, double x, double y, double z,
                                   float r, float g, float b, float a) {
        PoseStack.Pose last = pose.last();
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            float dx = (float) (x2 - x1), dy = (float) (y2 - y1), dz = (float) (z2 - z1);
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= len;
            dy /= len;
            dz /= len;
            out.addVertex(last, (float) (x1 + x), (float) (y1 + y), (float) (z1 + z)).setColor(r, g, b, a).setNormal(last, dx, dy, dz).setLineWidth(2.0F);
            out.addVertex(last, (float) (x2 + x), (float) (y2 + y), (float) (z2 + z)).setColor(r, g, b, a).setNormal(last, dx, dy, dz).setLineWidth(2.0F);
        });
    }

    /** LevelRenderer.destroyingBlocks, which the client level keeps now. */
    @SuppressWarnings("unchecked")
    public static Int2ObjectMap<Object> destroyingBlocks(LevelRenderer renderer) {
        Object level = Minecraft.getInstance().level;
        if (level == null) return new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();
        return (Int2ObjectMap<Object>) read(net.minecraft.client.multiplayer.ClientLevel.class, "destroyingBlocks", level);
    }

    /** ElytraModel.setupAnim(entity, ...): posed from the entity's own wing animation. */
    public static void setupElytra(ElytraModel model, LivingEntity entity, float limbSwing, float limbSwingAmount,
                                   float age, float headYaw, float headPitch) {
        HumanoidRenderState state = new HumanoidRenderState();
        state.elytraRotX = entity.elytraAnimationState.getRotX(1.0F);
        state.elytraRotY = entity.elytraAnimationState.getRotY(1.0F);
        state.elytraRotZ = entity.elytraAnimationState.getRotZ(1.0F);
        state.isCrouching = entity.isCrouching();
        model.setupAnim(state);
    }

    /** ItemInHandRenderer.renderPlayerArm, private then and now; only an old renderer's buffers can take it. */
    public static void renderPlayerArm(FirstPersonHandsAndItemsRenderer renderer, PoseStack pose, RenderBuffers buffers, int light,
                                       float equip, float swing, HumanoidArm arm) {
        Minecraft mc = Minecraft.getInstance();
        if (!(buffers instanceof RenderCapture capture) || mc.player == null) {
            once("arm", "an old mod drew a player arm where only old renderers can; it is not drawn");
            return;
        }
        try {
            Method submit = FirstPersonHandsAndItemsRenderer.class.getDeclaredMethod("submitPlayerArm", PoseStack.class,
                    SubmitNodeCollector.class, int.class, float.class, float.class, InteractionHand.class, HumanoidArm.class,
                    PlayerRenderState.class);
            submit.setAccessible(true);
            submit.invoke(renderer, pose, capture.collector(), light, equip, swing,
                    arm == mc.player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, arm,
                    mc.gameRenderer.gameRenderState().levelRenderState.playerRenderState);
        } catch (ReflectiveOperationException e) {
            once("arm", "cannot draw a player arm: " + e);
        }
    }

    // ---- input ----

    public static float forwardImpulse(ClientInput input) {
        return input.getMoveVector().y;
    }

    public static float leftImpulse(ClientInput input) {
        return input.getMoveVector().x;
    }

    public static void setForwardImpulse(ClientInput input, float value) {
        setMove(input, new Vec2(input.getMoveVector().x, value));
    }

    public static void setLeftImpulse(ClientInput input, float value) {
        setMove(input, new Vec2(value, input.getMoveVector().y));
    }

    private static void setMove(ClientInput input, Vec2 move) {
        try {
            Field f = ClientInput.class.getDeclaredField("moveVector");
            f.setAccessible(true);
            f.set(input, move);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("UniversalCraft: no ClientInput.moveVector", e);
        }
    }

    // ---- start-up ----

    /** Sheets.addWoodType: 26.4 finds a sign's sprites from its wood type's name, so there is nothing to list. */
    public static void addWoodType(WoodType type) {
    }

    /** ItemBlockRenderTypes.setRenderLayer: 26.4 takes the chunk layer from the textures' own transparency. */
    public static void setRenderLayer(Fluid fluid, RenderType type) {
        once("layer", "render layers are chosen from the textures since 26.1; a mod's own choice is not used");
    }

    /** The layers mods registered for their blocks, which their old models still ask to be drawn in. */
    private static final java.util.Map<net.minecraft.world.level.block.Block, java.util.List<RenderType>> BLOCK_LAYERS =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static void setRenderLayerBlock(net.minecraft.world.level.block.Block block, RenderType type) {
        BLOCK_LAYERS.put(block, java.util.List.of(type));
    }

    public static void setRenderLayerBlockPredicate(net.minecraft.world.level.block.Block block, java.util.function.Predicate<RenderType> types) {
        java.util.List<RenderType> wanted = java.util.stream.Stream.of(solid(), cutout(), translucent()).filter(types).toList();
        if (!wanted.isEmpty()) BLOCK_LAYERS.put(block, wanted);
    }

    /** The layers registered for a block, or null. */
    public static java.util.List<RenderType> registeredLayers(net.minecraft.world.level.block.Block block) {
        return BLOCK_LAYERS.get(block);
    }

    public static <T> Codec<T> validate(Codec<T> codec, Function<T, DataResult<T>> check) {
        return codec.validate(check);
    }

    /** SpriteSources.register: a mod's own sprite source (see S34SpriteSources). */
    public static C27SpriteSourceType registerSpriteSource(String name, Codec<?> codec) {
        S34SpriteSources.register(name, codec);
        return new C27SpriteSourceType(codec);
    }

    public static Identifier blockAtlas() {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    static Optional<Identifier> none() {
        return Optional.empty();
    }

    static DataResult<Object> ok(Object o) {
        return DataResult.success(o);
    }
}
