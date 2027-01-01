package dev.universalcraft.shim;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.datafixers.util.Either;
import com.mojang.math.Transformation;
import dev.universalcraft.models.ModelsGeometryLoaders;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.client.RenderTypeGroup;
import net.minecraftforge.client.model.geometry.BlockGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import net.minecraftforge.client.model.geometry.UnbakedGeometryHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * BlockModel of mods made before 1.21.2, with Forge's additions: a model file as read, parents linked once found.
 * 26.4 reads model files into records of its own; this reads them as 1.20.1 did, for Forge's model loaders, which take
 * and give these. The baked result is turned into 26.4's quads by {@link dev.universalcraft.models.ModelsGeometry26}.
 *
 * <p>A model's item "overrides" (predicate lists) are baked into {@link ModelsItemOverrides}.
 */
public class ModelsBlockModel implements ModelsUnbakedModel {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft");
    public static final ModelsFaceBakery FACE_BAKERY = new ModelsFaceBakery();
    public static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(ModelsBlockModel.class, new Deserializer())
            .registerTypeAdapter(ModelsBlockElement.class, new ModelsBlockElement.Deserializer())
            .registerTypeAdapter(ModelsBlockElementFace.class, new ModelsBlockElementFace.Deserializer())
            .registerTypeAdapter(ModelsBlockFaceUV.class, new ModelsBlockFaceUV.Deserializer())
            .registerTypeAdapter(ItemTransforms.class, game(ItemTransforms.class.getName() + "$Deserializer"))
            .registerTypeAdapter(ItemTransform.class, game(ItemTransform.class.getName() + "$Deserializer"))
            .registerTypeAdapter(Transformation.class, new ModelsTransformations.Deserializer())
            .create();

    /** The game's own readers of display transforms, which it keeps to itself. */
    private static Object game(String name) {
        try {
            var c = Class.forName(name).getDeclaredConstructor();
            c.setAccessible(true);
            return c.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No " + name, e);
        }
    }

    private final List<ModelsBlockElement> elements;
    private final UnbakedModel.GuiLight guiLight;
    private final Boolean hasAmbientOcclusion;
    private final ItemTransforms transforms;
    public String name = "";
    public final Map<String, Either<SpriteId, String>> textureMap;
    public ModelsBlockModel parent;
    public Identifier parentLocation;
    public final BlockGeometryBakingContext customData = new BlockGeometryBakingContext(this);
    private final List<?> itemOverrides;
    private static final ThreadLocal<java.util.Set<Identifier>> BAKING = ThreadLocal.withInitial(java.util.HashSet::new);

    public ModelsBlockModel(Identifier parentLocation, List<ModelsBlockElement> elements, Map<String, Either<SpriteId, String>> textures,
                            Boolean ambientOcclusion, UnbakedModel.GuiLight guiLight, ItemTransforms transforms, List<?> overrides) {
        this.elements = elements;
        this.hasAmbientOcclusion = ambientOcclusion;
        this.guiLight = guiLight;
        this.textureMap = textures;
        this.parentLocation = parentLocation;
        this.transforms = transforms;
        this.itemOverrides = overrides == null ? List.of() : overrides;
    }

    public static ModelsBlockModel fromStream(Reader reader) {
        return GsonHelper.fromJson(GSON, reader, ModelsBlockModel.class);
    }

    public static ModelsBlockModel fromString(String json) {
        return fromStream(new java.io.StringReader(json));
    }

    public List<ModelsBlockElement> getElements() {
        if (elements.isEmpty() && parent != null) return parent.getElements();
        return elements;
    }

    public boolean hasAmbientOcclusion() {
        if (hasAmbientOcclusion != null) return hasAmbientOcclusion;
        return parent == null || parent.hasAmbientOcclusion();
    }

    public UnbakedModel.GuiLight getGuiLight() {
        if (guiLight != null) return guiLight;
        return parent != null ? parent.getGuiLight() : UnbakedModel.GuiLight.SIDE;
    }

    public boolean isResolved() {
        return parentLocation == null || parent != null && parent.isResolved();
    }

    @Override
    public Collection<Identifier> getDependencies() {
        Set<Identifier> out = new HashSet<>();
        if (parentLocation != null) out.add(parentLocation);
        return out;
    }

    /** Links parents; a loop or a missing parent ends at the missing model, as before. */
    @Override
    public void resolveParents(Function<Identifier, ModelsUnbakedModel> models) {
        Set<ModelsUnbakedModel> seen = new java.util.LinkedHashSet<>();
        for (ModelsBlockModel m = this; m.parentLocation != null && m.parent == null; m = m.parent) {
            seen.add(m);
            ModelsUnbakedModel p = models.apply(m.parentLocation);
            if (p == null) LOG.warn("No parent '{}' while loading model '{}'", m.parentLocation, m);
            if (seen.contains(p)) {
                LOG.warn("Found 'parent' loop while loading model '{}' in chain: {} -> {}", m, seen, m.parentLocation);
                p = null;
            }
            if (p == null) {
                m.parentLocation = ModelsShims.MISSING_MODEL;
                p = models.apply(m.parentLocation);
            }
            if (!(p instanceof ModelsBlockModel b)) throw new IllegalStateException("BlockModel parent has to be a block model.");
            m.parent = b;
        }
        if (customData.hasCustomGeometry()) customData.getCustomGeometry().resolveParents(models, customData);
    }

    @Override
    public ModelsBakedModel bake(ModelsModelBaker baker, Function<SpriteId, TextureAtlasSprite> sprites, ModelsModelState state, Identifier location) {
        return bake(baker, this, sprites, state, location, true);
    }

    /**
     * The bake call shape Moonlight's CustomGeometry (Supplementaries' jar, flower box, timber, rope knots) uses:
     * no model location. Item overrides need the location, so they are not baked on this path.
     */
    public ModelsBakedModel bake(ModelsModelBaker baker, Function<SpriteId, TextureAtlasSprite> sprites, ModelsModelState state) {
        return bake(baker, this, sprites, state, null, true);
    }

    public ModelsBakedModel bake(ModelsModelBaker baker, ModelsBlockModel model, Function<SpriteId, TextureAtlasSprite> sprites, ModelsModelState state,
                                 Identifier location, boolean guiLight3d) {
        Transformation root = customData.getRootTransform();
        if (!root.equals(Transformation.IDENTITY)) state = UnbakedGeometryHelper.composeRootTransformIntoModelState(state, root);
        ModelsItemOverrides overrides = bakeOverrides(baker, sprites, state, location);
        if (customData.hasCustomGeometry()) return customData.bake(baker, sprites, state, overrides, location);
        TextureAtlasSprite particle = sprites.apply(getMaterial("particle"));
        ModelsSimpleBakedModel.Builder builder = new ModelsSimpleBakedModel.Builder(this, overrides, guiLight3d).particle(particle);
        for (ModelsBlockElement element : getElements()) {
            for (Direction d : element.faces.keySet()) {
                ModelsBlockElementFace face = element.faces.get(d);
                TextureAtlasSprite sprite = sprites.apply(getMaterial(face.texture));
                if (face.cullForDirection == null) builder.addUnculledFace(bakeFace(element, face, sprite, d, state, location));
                else builder.addCulledFace(Direction.rotate(state.transformation().getMatrix(), face.cullForDirection), bakeFace(element, face, sprite, d, state, location));
            }
        }
        Identifier hint = customData.getRenderTypeHint();
        return builder.build(hint != null ? customData.getRenderType(hint) : RenderTypeGroup.EMPTY);
    }

    /** The models of the file's "overrides", baked now because the baker is only good while models load. */
    private ModelsItemOverrides bakeOverrides(ModelsModelBaker baker, Function<SpriteId, TextureAtlasSprite> sprites, ModelsModelState state, Identifier location) {
        if (itemOverrides.isEmpty()) return ModelsItemOverrides.EMPTY;
        java.util.Set<Identifier> baking = BAKING.get();
        if (!baking.add(location)) return ModelsItemOverrides.EMPTY;
        try {
            @SuppressWarnings("unchecked")
            List<JsonElement> list = (List<JsonElement>) itemOverrides;
            return ModelsItemOverrides.read(list, id -> baking.contains(id) ? null : baker.bake(id, state, sprites));
        } finally {
            baking.remove(location);
        }
    }

    public static ModelsBakedQuad bakeFace(ModelsBlockElement element, ModelsBlockElementFace face, TextureAtlasSprite sprite, Direction direction,
                                           ModelsModelState state, Identifier location) {
        return FACE_BAKERY.bakeQuad(element.from, element.to, face, sprite, direction, state, element.rotation, element.shade, location);
    }

    public boolean hasTexture(String name) {
        return !MissingTextureAtlasSprite.getLocation().equals(getMaterial(name).texture());
    }

    public SpriteId getMaterial(String name) {
        if (isTextureReference(name)) name = name.substring(1);
        List<String> seen = new ArrayList<>();
        while (true) {
            Either<SpriteId, String> entry = findTextureEntry(name);
            if (entry.left().isPresent()) return entry.left().get();
            name = entry.right().get();
            if (seen.contains(name)) {
                LOG.warn("Unable to resolve texture due to reference chain {}->{} in {}", String.join("->", seen), name, this.name);
                return new SpriteId(TextureAtlas.LOCATION_BLOCKS, MissingTextureAtlasSprite.getLocation());
            }
            seen.add(name);
        }
    }

    private Either<SpriteId, String> findTextureEntry(String name) {
        for (ModelsBlockModel m = this; m != null; m = m.parent) {
            Either<SpriteId, String> e = m.textureMap.get(name);
            if (e != null) return e;
        }
        return Either.left(new SpriteId(TextureAtlas.LOCATION_BLOCKS, MissingTextureAtlasSprite.getLocation()));
    }

    static boolean isTextureReference(String name) {
        return !name.isEmpty() && name.charAt(0) == '#';
    }

    public ModelsBlockModel getRootModel() {
        return parent == null ? this : parent.getRootModel();
    }

    public ItemTransforms getTransforms() {
        ItemTransform tpl = getTransform(ItemTransforms::thirdPersonLeftHand), tpr = getTransform(ItemTransforms::thirdPersonRightHand),
                fpl = getTransform(ItemTransforms::firstPersonLeftHand), fpr = getTransform(ItemTransforms::firstPersonRightHand),
                head = getTransform(ItemTransforms::head), gui = getTransform(ItemTransforms::gui), ground = getTransform(ItemTransforms::ground),
                fixed = getTransform(ItemTransforms::fixed), fixedBottom = getTransform(ItemTransforms::fixedFromBottom);
        return new ItemTransforms(tpl, tpr, fpl, fpr, head, gui, ground, fixed, fixedBottom);
    }

    private ItemTransform getTransform(Function<ItemTransforms, ItemTransform> get) {
        ItemTransform none = get.apply(ItemTransforms.NO_TRANSFORMS);
        ItemTransform mine = get.apply(transforms);
        return parent != null && mine.equals(none) ? parent.getTransform(get) : mine;
    }

    @Override
    public String toString() {
        return name;
    }

    /** Reads model files as 1.20.1 did, with Forge's keys. */
    public static class Deserializer implements JsonDeserializer<ModelsBlockModel> {
        @Override
        public ModelsBlockModel deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            JsonObject o = json.getAsJsonObject();
            List<ModelsBlockElement> elements = new ArrayList<>();
            if (o.has("elements")) for (JsonElement e : GsonHelper.getAsJsonArray(o, "elements")) elements.add(context.deserialize(e, ModelsBlockElement.class));
            String parent = GsonHelper.getAsString(o, "parent", "");
            Map<String, Either<SpriteId, String>> textures = new HashMap<>();
            if (o.has("textures")) {
                for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(o, "textures").entrySet()) {
                    textures.put(e.getKey(), parseTextureLocationOrReference(TextureAtlas.LOCATION_BLOCKS, textureName(e.getValue())));
                }
            }
            Boolean ao = o.has("ambientocclusion") ? GsonHelper.getAsBoolean(o, "ambientocclusion") : null;
            ItemTransforms transforms = o.has("display") ? context.deserialize(GsonHelper.getAsJsonObject(o, "display"), ItemTransforms.class) : ItemTransforms.NO_TRANSFORMS;
            List<JsonElement> overrides = new ArrayList<>();
            if (o.has("overrides")) GsonHelper.getAsJsonArray(o, "overrides").forEach(overrides::add);
            UnbakedModel.GuiLight gui = o.has("gui_light") ? UnbakedModel.GuiLight.getByName(GsonHelper.getAsString(o, "gui_light")) : null;
            ModelsBlockModel model = new ModelsBlockModel(parent.isEmpty() ? null : Identifier.parse(parent), elements, textures, ao, gui, transforms, overrides);
            // Forge's keys.
            IUnbakedGeometry<?> geometry = geometry(context, o);
            if (geometry != null) {
                elements.clear();
                model.customData.setCustomGeometry(geometry);
            }
            if (o.has("transform")) model.customData.setRootTransform(context.deserialize(o.get("transform"), Transformation.class));
            if (o.has("render_type")) model.customData.setRenderTypeHint(Identifier.parse(GsonHelper.getAsString(o, "render_type")));
            if (o.has("visibility")) {
                for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(o, "visibility").entrySet()) {
                    model.customData.visibilityData.setVisibilityState(e.getKey(), e.getValue().getAsBoolean());
                }
            }
            return model;
        }

        /** A texture is a string; since 1.21.2 it may be an object naming the sprite, whose "sprite" is taken. */
        private static String textureName(JsonElement e) {
            if (e.isJsonObject()) return GsonHelper.getAsString(e.getAsJsonObject(), "sprite");
            return e.getAsString();
        }

        private static IUnbakedGeometry<?> geometry(JsonDeserializationContext context, JsonObject o) {
            if (!o.has("loader")) return null;
            Identifier name = Identifier.parse(GsonHelper.getAsString(o, "loader"));
            IGeometryLoader<?> loader = ModelsGeometryLoaders.get(name);
            if (loader == null) throw new JsonParseException("Model loader '" + name + "' not found. Registered loaders: " + ModelsGeometryLoaders.names());
            return loader.read(o, context);
        }

        public static Either<SpriteId, String> parseTextureLocationOrReference(Identifier atlas, String name) {
            if (isTextureReference(name)) return Either.right(name.substring(1));
            Identifier id = Identifier.tryParse(name);
            if (id == null) throw new JsonParseException(name + " is not valid resource location");
            return Either.left(new SpriteId(atlas, id));
        }
    }
}
