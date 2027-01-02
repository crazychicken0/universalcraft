package dev.universalcraft.shim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import com.mojang.blaze3d.systems.RenderSystem;

import java.lang.reflect.Modifier;

/** Client-side helpers for NeoForge 1.21.1 mods on 26.4 (neo1211-26.rules). */
public final class NeoClientCalls {
    private static volatile CubeMap cubeMap;

    private NeoClientCalls() { }

    /** LocalPlayer.clientLevel (gone in 26.4): the level the player is in, which on the client is always one of these. */
    public static net.minecraft.client.multiplayer.ClientLevel clientLevel(net.minecraft.client.player.LocalPlayer player) {
        return (net.minecraft.client.multiplayer.ClientLevel) player.level();
    }

    /** RenderSystem.recordRenderCall(RenderCall): runs immediately on the client thread, or queues it otherwise. */
    public static void recordRenderCall(NeoRenderCall call) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.isSameThread()) call.execute();
        else mc.execute(call::execute);
    }

    /** TitleScreen.CUBE_MAP (removed in 26.x): returns TitleScreen's cube map or a fresh one once GPU is ready. */
    public static CubeMap cubeMap() {
        CubeMap cached = cubeMap;
        if (cached != null) return cached;
        for (var f : TitleScreen.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == CubeMap.class) {
                try {
                    f.setAccessible(true);
                    if (f.get(null) instanceof CubeMap found) {
                        cubeMap = found;
                        return found;
                    }
                } catch (ReflectiveOperationException ignored) { }
            }
        }
        if (RenderSystem.tryGetDevice() == null) return null;
        CubeMap created = new CubeMap(Identifier.withDefaultNamespace("textures/gui/title/background/panorama"));
        cubeMap = created;
        return created;
    }

    /** BlockEntityRenderers.register (removed in 26.x): registers into BuiltInClientRegistries via S33Renderers. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends BlockEntity> void registerBlockEntityRenderer(BlockEntityType<? extends T> type,
            BlockEntityRendererProvider<T, ?> provider) {
        Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
        BlockEntityRendererProvider raw = provider;
        BlockEntityRendererProvider own = context -> S33Renderers.blockEntity(id, raw, context);
        Registry.register((Registry) BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER, id), own);
    }

    /** EntityRenderers.register (removed in 26.x): registers into BuiltInClientRegistries via S33Renderers. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T extends Entity> void registerEntityRenderer(EntityType<? extends T> type,
            EntityRendererProvider<T> provider) {
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        EntityRendererProvider<T> own = context -> S33Renderers.entity(id, provider, context);
        Registry.register((Registry) BuiltInClientRegistries.ENTITY_RENDERER,
                ResourceKey.create(ClientRegistries.ENTITY_RENDERER, id), own);
    }

    /** ParticleEngine.providers (moved/removed in 26.x): returns a fresh map when the field is absent. */
    public static java.util.Map<?, ?> particleProviders(net.minecraft.client.particle.ParticleEngine engine) {
        return new java.util.HashMap<>();
    }

    /** RenderSystem.shaderLightDirections (removed in 26.x): the level's two light directions, Lighting.DIFFUSE_LIGHT_0 and 1. */
    public static org.joml.Vector3f[] shaderLightDirections() {
        return new org.joml.Vector3f[] {
                new org.joml.Vector3f(0.2F, 1.0F, -0.7F).normalize(),
                new org.joml.Vector3f(-0.2F, 1.0F, 0.7F).normalize()
        };
    }

    /** ItemRenderer.textureManager (gone with ItemRenderer in 26.x): the client's texture manager. */
    public static net.minecraft.client.renderer.texture.TextureManager textureManager(ClientItemRenderer renderer) {
        return Minecraft.getInstance().getTextureManager();
    }

    /** TextureManager.getTexture(Identifier) returned AbstractTexture before 26.x; wrap TextureHandle instead. */
    public static NeoAbstractTexture getTexture(net.minecraft.client.renderer.texture.TextureManager manager, Identifier id) {
        return new NeoAbstractTexture(manager.getTexture(id));
    }

    /** The target belongs to GameRenderer on 26.4. NeoForge setup runs inside Minecraft's constructor,
     * before that renderer exists, so early stencil requests can arrive without a target. */
    public static com.mojang.blaze3d.pipeline.RenderTarget mainRenderTarget(Minecraft client) {
        return client.gameRenderer == null ? null : client.gameRenderer.mainRenderTarget();
    }

    /** The main target has a fixed D32_FLOAT depth attachment on 26.4. */
    public static void enableStencil(com.mojang.blaze3d.pipeline.RenderTarget target) {
        C27Render.once("enableStencil", "26.4 does not support enabling stencil on an existing render target");
    }

    /** The generated override bridge casts this result to the FluidStack class supplied by NeoCarry. */
    public static Object fluidStack(Object stack) {
        return stack;
    }

    /** RenderType.bufferSize() (removed in 26.x): default ByteBufferBuilder capacity. */
    public static int bufferSize(net.minecraft.client.renderer.rendertype.RenderType type) {
        return 256;
    }

    /** BlockEntity.getModelData() and BlockAndTintGetter.getModelData(BlockPos). */
    public static net.minecraftforge.client.model.data.ModelData modelData(net.minecraft.world.level.block.entity.BlockEntity be) {
        if (be instanceof dev.universalcraft.render.ext.ForgeBlockEntity f) {
            var data = f.getModelData();
            if (data != null && data != net.minecraftforge.client.model.data.ModelData.EMPTY) return data;
        }
        return net.minecraftforge.client.model.data.ModelData.EMPTY;
    }

    public static net.minecraftforge.client.model.data.ModelData levelModelData(
            net.minecraft.client.renderer.block.BlockAndTintGetter level, net.minecraft.core.BlockPos pos) {
        return dev.universalcraft.models.ClientModels26.modelData(level, pos);
    }

    /** Virtual block views can supply block entities without implementing the client tint interface. */
    public static net.minecraftforge.client.model.data.ModelData lightModelData(
            net.minecraft.world.level.BlockAndLightGetter level, net.minecraft.core.BlockPos pos) {
        if (level instanceof net.minecraft.client.renderer.block.BlockAndTintGetter tinted) return levelModelData(tinted, pos);
        return modelData(level.getBlockEntity(pos));
    }

    /** BlockAndTintGetter.getShade(Direction, boolean): standard directional shading when not a full Level. */
    public static float shade(net.minecraft.world.level.BlockAndLightGetter level,
            net.minecraft.core.Direction direction, boolean shade) {
        if (!shade) return 1.0F;
        return switch (direction) {
            case DOWN -> 0.5F;
            case UP -> 1.0F;
            case NORTH, SOUTH -> 0.8F;
            case WEST, EAST -> 0.6F;
        };
    }

    /** Sheets.solidBlockSheet() / translucentCullBlockSheet() -> 26.4 moving-block render types. */
    public static net.minecraft.client.renderer.rendertype.RenderType solidBlockSheet() {
        return net.minecraft.client.renderer.rendertype.RenderTypes.solidMovingBlock();
    }

    public static net.minecraft.client.renderer.rendertype.RenderType translucentCullBlockSheet() {
        return net.minecraft.client.renderer.rendertype.RenderTypes.translucentMovingBlock();
    }

    /** RenderType factory methods moved to RenderTypes in 26.x. */
    public static net.minecraft.client.renderer.rendertype.RenderType entityNoOutline(Identifier texture) {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(texture, false);
    }

    public static net.minecraft.client.renderer.rendertype.RenderType entitySmoothCutout(Identifier texture) {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(texture);
    }

    public static net.minecraft.client.renderer.rendertype.RenderType armorEntityGlint() {
        return net.minecraft.client.renderer.Sheets.translucentBlockItemGlintSheet();
    }

    /** ModelBlockRenderer.enableCaching() / clearCache(): removed in 26.x. */
    public static void enableCaching() { }

    public static void clearCache() { }

    /** LevelRenderer.getLightColor(BlockAndTintGetter, BlockState, BlockPos) -> LightCoordsUtil. */
    public static int lightColor(net.minecraft.world.level.BlockAndLightGetter level,
            net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos) {
        return net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
    }

    /** Older render buffers asked for light without a block state. */
    public static int lightColorNoState(net.minecraft.world.level.BlockAndLightGetter level,
            net.minecraft.core.BlockPos pos) {
        return net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
    }

    /** BannerItem's old tooltip helper moved to the banner-pattern data component. */
    public static void bannerTooltip(net.minecraft.world.item.ItemStack stack,
            java.util.List<net.minecraft.network.chat.Component> tooltip) {
        var layers = stack.get(net.minecraft.core.component.DataComponents.BANNER_PATTERNS);
        if (layers == null) return;
        Minecraft client = Minecraft.getInstance();
        var context = client.level == null ? net.minecraft.world.item.Item.TooltipContext.EMPTY
                : net.minecraft.world.item.Item.TooltipContext.of(client.level);
        layers.addToTooltip(context, tooltip::add, net.minecraft.world.item.TooltipFlag.NORMAL, stack);
    }

    /** ItemStack.canElytraFly(entity) asked the equipped item, whose NeoForge hooks are adapted on Item. */
    public static boolean canElytraFly(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return dev.universalcraft.forge.ForgeItemHooks.item(stack.getItem()).canElytraFly(stack, entity);
    }

    /** ModelResourceLocation.standalone(Identifier) / getVariant() / id() -> Identifier has no variants in 26.4. */
    public static Identifier standaloneModel(Identifier id) {
        return id;
    }

    public static String modelVariant(Identifier id) {
        return "standalone";
    }

    public static Identifier modelId(Identifier id) {
        return id;
    }

    /** ModelResourceLocation(Identifier, String) collapsed onto Identifier in 26.4. */
    public static Identifier modelLocation(Identifier id, String variant) {
        return dev.universalcraft.models.NeoModelSwap.itemLocation(id, variant);
    }

    /** NeoForge 1.21.1 BlockState.getAppearance(...): default returns the state itself. */
    public static net.minecraft.world.level.block.state.BlockState getAppearance(
            net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.client.renderer.block.BlockAndTintGetter level,
            net.minecraft.core.BlockPos pos,
            net.minecraft.core.Direction side,
            net.minecraft.world.level.block.state.BlockState queryState,
            net.minecraft.core.BlockPos queryPos) {
        return state;
    }

    private static final com.mojang.blaze3d.vertex.VertexFormat OLD_BLOCK_FORMAT =
            com.mojang.blaze3d.vertex.VertexFormat.builder(0)
                    .addAttribute("Position", com.mojang.renderpearl.api.GpuFormat.RGB32_FLOAT)
                    .addAttribute("Color", com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM)
                    .addAttribute("UV0", com.mojang.renderpearl.api.GpuFormat.RG32_FLOAT)
                    .addAttribute("UV2", com.mojang.renderpearl.api.GpuFormat.RG16_SINT)
                    .addAttribute("Normal", com.mojang.renderpearl.api.GpuFormat.RGBA8_SNORM)
                    .build();

    /** MeshData.DrawState.format() (removed in 26.x): returns 1.21.1's 32-byte BLOCK layout. */
    public static com.mojang.blaze3d.vertex.VertexFormat drawStateFormat(com.mojang.blaze3d.vertex.MeshData.DrawState state) {
        return OLD_BLOCK_FORMAT;
    }

    /** DefaultVertexFormat.BLOCK for pre-26.x mods: 32 bytes (8 ints/vertex), matching ModelsVertices.STRIDE. */
    public static com.mojang.blaze3d.vertex.VertexFormat blockFormat() {
        return OLD_BLOCK_FORMAT;
    }

    /** MeshData.vertexBuffer(): adapts 26.4's 28-byte BLOCK buffer to 1.21.1's 32-byte layout for older mods. */
    public static java.nio.ByteBuffer meshVertexBuffer(com.mojang.blaze3d.vertex.MeshData meshData) {
        return dev.universalcraft.neo.BlockVertexLayout.convertBlock28To32(
                meshData.vertexBuffer(), meshData.drawState().vertexCount());
    }

    /** Lighting.setupFor3DItems() (replaced by GameRenderer.lighting().setupFor(ITEMS_3D) in 26.x). */
    public static void setupFor3DItems() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gameRenderer != null && mc.gameRenderer.lighting() != null) {
            mc.gameRenderer.lighting().setupFor(com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_3D);
        }
    }

    /** Lighting.setupForFlatItems() (replaced by GameRenderer.lighting().setupFor(ITEMS_FLAT) in 26.x). */
    public static void setupForFlatItems() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gameRenderer != null && mc.gameRenderer.lighting() != null) {
            mc.gameRenderer.lighting().setupFor(com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_FLAT);
        }
    }

    /** RenderSystem.enableCull() / disableCull() (removed in 26.x): culling is part of the render pipeline. */
    public static void enableCull() { }

    public static void disableCull() { }

    /** Minecraft.renderBuffers() moved to GameRenderer.renderBuffers() in 26.x. */
    public static net.minecraft.client.renderer.RenderBuffers renderBuffers(Minecraft mc) {
        return mc.gameRenderer.renderBuffers();
    }

    /** RenderBuffers.bufferSource(): use GuiBufferSource during GUI drawing, Client29Level during world events. */
    public static RenderBufferSource bufferSource(net.minecraft.client.renderer.RenderBuffers buffers) {
        net.minecraft.client.gui.GuiGraphicsExtractor g = GuiBufferSource.frame();
        if (g != null) return GuiBufferSource.of(g);
        return Client29Level.bufferSource(buffers);
    }

    /** FirstPersonHandsAndItemsRenderer.offHandItem / mainHandItem (moved to render state in 26.x). */
    public static net.minecraft.world.item.ItemStack offHandItem(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer renderer) {
        var player = Minecraft.getInstance().player;
        return player != null ? player.getOffhandItem() : net.minecraft.world.item.ItemStack.EMPTY;
    }

    public static net.minecraft.world.item.ItemStack mainHandItem(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer renderer) {
        var player = Minecraft.getInstance().player;
        return player != null ? player.getMainHandItem() : net.minecraft.world.item.ItemStack.EMPTY;
    }

    /** Minecraft.getTimer() (renamed to getDeltaTracker() in 26.x). */
    public static net.minecraft.client.DeltaTracker timer(Minecraft mc) {
        return mc.getDeltaTracker();
    }

    /** AbstractWidget.isHoveredOrFocused() (removed in 26.x). */
    public static boolean isHoveredOrFocused(net.minecraft.client.gui.components.AbstractWidget widget) {
        return widget.isHovered() || widget.isFocused();
    }

    /** BookModel.setupAnim took the four numbers itself before 26.4 put them in a state. */
    public static void bookSetupAnim(net.minecraft.client.model.object.book.BookModel model, float time, float rightPage,
            float leftPage, float open) {
        model.setupAnim(net.minecraft.client.model.object.book.BookModel.State.forAnimation(time, rightPage, leftPage, open));
    }

    /** Model.render drew the model into a buffer; 26.4 calls it renderToBuffer. */
    public static void bookRender(net.minecraft.client.model.object.book.BookModel model, com.mojang.blaze3d.vertex.PoseStack pose,
            com.mojang.blaze3d.vertex.VertexConsumer buffer, int light, int overlay, int color) {
        model.renderToBuffer(pose, buffer, light, overlay, color);
    }

    public static double guiScale(com.mojang.blaze3d.platform.Window window) {
        return window.getGuiScale();
    }

    /** ModelPart.copyFrom copied the pose, which loadPose and storePose do now. */
    public static void copyFrom(net.minecraft.client.model.geom.ModelPart part, net.minecraft.client.model.geom.ModelPart from) {
        part.loadPose(from.storePose());
    }

    /** The block entity render dispatcher kept the camera it drew for. */
    public static net.minecraft.client.Camera dispatcherCamera(
            net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher dispatcher) {
        return net.minecraft.client.Minecraft.getInstance().gameRenderer.mainCamera();
    }

    /** Camera.forwardVector gave out a vector; it is read-only now. */
    public static org.joml.Vector3f forwardVector(net.minecraft.client.Camera camera) {
        return new org.joml.Vector3f(camera.forwardVector());
    }

    /** Camera.upVector gave out a vector; it is read-only now. */
    public static org.joml.Vector3f upVector(net.minecraft.client.Camera camera) {
        return new org.joml.Vector3f(camera.upVector());
    }

    /** Camera.leftVector gave out a vector; it is read-only now. */
    public static org.joml.Vector3f leftVector(net.minecraft.client.Camera camera) {
        return new org.joml.Vector3f(camera.leftVector());
    }


    /** Whether the fabulous transparency shaders are on, which the level renderer answers for itself now. */
    public static boolean useShaderTransparency() {
        return false;
    }

    /** Minecraft.getOverlay(), which the gui answers for now. */
    public static net.minecraft.client.gui.screens.Overlay getOverlay(net.minecraft.client.Minecraft minecraft) {
        return minecraft.gui.overlay();
    }

    /** Minecraft.getEntityModels() for mods set up before the game has made its model manager: vanilla's layers. */
    public static net.minecraft.client.model.geom.EntityModelSet getEntityModels(net.minecraft.client.Minecraft minecraft) {
        return minecraft.getModelManager() == null
                ? net.minecraft.client.model.geom.EntityModelSet.vanilla() : minecraft.getEntityModels();
    }

    /** ItemRenderer.getBlockEntityRenderer(): the renderer items used by default, which no longer exists. */
    public static Object getBlockEntityRenderer(ClientItemRenderer renderer) {
        return new LegacyItemRenderer(null, null);
    }

    /** Quark's accessor for ModelManager's baked models, which has nothing to reach here: the models mods registered. */
    public static java.util.Map<?, ?> getBakedRegistry(Object modelManager) {
        return dev.universalcraft.models.ModelsLegacyModels.bakedMap();
    }

    /** LanguageManager.getJavaLocale() */
    public static java.util.Locale getJavaLocale(net.minecraft.client.resources.language.LanguageManager languages) {
        String[] code = languages.getSelected().split("_", 2);
        return code.length < 2 ? java.util.Locale.of(code[0]) : java.util.Locale.of(code[0], code[1].toUpperCase(java.util.Locale.ROOT));
    }

    /** NativeImage.read(format, stream): the format is the file's now. */
    public static com.mojang.blaze3d.platform.NativeImage readImage(com.mojang.blaze3d.platform.NativeImage.Format format,
            java.io.InputStream stream) throws java.io.IOException {
        return com.mojang.blaze3d.platform.NativeImage.read(stream);
    }

    /** Minecraft.renderNames(): names are drawn while the HUD is. */
    public static boolean renderNames() {
        return !net.minecraft.client.Minecraft.getInstance().gui.hud.isHidden();
    }

    /** I18n's field of the loaded language, which mods open with an access transformer. */
    public static net.minecraft.locale.Language i18nLanguage() {
        return net.minecraft.locale.Language.getInstance();
    }

    private static boolean handEventBroken;

    /**
     * NeoForge's RenderHandEvent, before the game draws a hand in first person: whether a mod cancelled it, having
     * drawn the hand itself (TaCZ's guns). What it writes into the buffers goes to this frame.
     */
    public static boolean renderHand(net.minecraft.world.InteractionHand hand, com.mojang.blaze3d.vertex.PoseStack pose,
            net.minecraft.client.renderer.SubmitNodeCollector collector, int light, float partialTick, float pitch, float swing,
            float equip, net.minecraft.world.item.ItemStack stack) {
        if (handEventBroken || dev.universalcraft.neo.NeoMods.converted().isEmpty()) return false;
        RenderCapture capture = new RenderCapture(collector);
        Client29CaptureSource buffers = new Client29CaptureSource(capture);
        Client29CaptureSource was = Client29Level.drawing(buffers);
        try {
            Class<?> type = Class.forName("net.neoforged.neoforge.client.event.RenderHandEvent", false, NeoClientCalls.class.getClassLoader());
            // Its own copy: a listener that fails between push and pop must not leave the game's unbalanced.
            var own = S33Guard.copy(pose);
            var event = (net.neoforged.bus.api.Event) type.getConstructors()[0].newInstance(hand, own, buffers, light, partialTick,
                    pitch, swing, equip, stack);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
            capture.submit();
            boolean canceled = ((net.neoforged.bus.api.ICancellableEvent) event).isCanceled();
            if (!canceled) pose.last().set(own.last()); // what a listener moved the vanilla hand by
            return canceled;
        } catch (ClassNotFoundException absent) {
            handEventBroken = true; // no mod here listens for it
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            handEventBroken = true;
            org.slf4j.LoggerFactory.getLogger("UniversalCraft").error("UniversalCraft: a mod's first-person hand drawing failed; hands are drawn as usual", e);
            return false;
        } finally {
            Client29Level.drawing(was);
        }
    }

    /** ModelPart.getAllParts(), a stream before 26.4. */
    public static java.util.stream.Stream<net.minecraft.client.model.geom.ModelPart> getAllParts(net.minecraft.client.model.geom.ModelPart part) {
        return part.getAllParts().stream();
    }

    /** PlayerRenderer.renderRightHand(pose, buffers, light, player): the bare arm and its sleeve. */
    public static void renderRightHand(net.minecraft.client.renderer.entity.player.AvatarRenderer renderer, com.mojang.blaze3d.vertex.PoseStack pose,
            RenderBuffers buffers, int light, net.minecraft.client.player.AbstractClientPlayer player) {
        if (buffers instanceof Client29CaptureSource source) renderer.submitRightHand(pose, source.collector(), light, player.getSkin().body().texturePath(),
                player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.RIGHT_SLEEVE));
    }

    /** PlayerRenderer.renderLeftHand(pose, buffers, light, player): the bare arm and its sleeve. */
    public static void renderLeftHand(net.minecraft.client.renderer.entity.player.AvatarRenderer renderer, com.mojang.blaze3d.vertex.PoseStack pose,
            RenderBuffers buffers, int light, net.minecraft.client.player.AbstractClientPlayer player) {
        if (buffers instanceof Client29CaptureSource source) renderer.submitLeftHand(pose, source.collector(), light, player.getSkin().body().texturePath(),
                player.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.LEFT_SLEEVE));
    }

    /** RenderType.energySwirl, which 26.4 keeps in RenderTypes. */
    public static net.minecraft.client.renderer.rendertype.RenderType energySwirl(net.minecraft.resources.Identifier texture, float u, float v) {
        return net.minecraft.client.renderer.rendertype.RenderTypes.energySwirl(texture, u, v);
    }

    /** NeoForge's KeyMapping.isActiveAndMatches: bound to this key, where the binding applies now. */
    public static boolean isActiveAndMatches(net.minecraft.client.KeyMapping mapping, com.mojang.blaze3d.platform.InputConstants.Key key) {
        return key != com.mojang.blaze3d.platform.InputConstants.UNKNOWN && key.equals(InputBridge.boundKey(mapping))
                && InputForge.contextOf(mapping).isActive() && InputForge.modifierHeld(mapping);
    }

    /** ClientLevel.addParticle(options, overrideLimiter, ...): 26.4 also asks whether it is always shown. */
    public static void addParticle(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.core.particles.ParticleOptions options,
            boolean overrideLimiter, double x, double y, double z, double dx, double dy, double dz) {
        level.addParticle(options, overrideLimiter, false, x, y, z, dx, dy, dz);
    }

    /** new PackMetadataSection(description, packFormat), which now takes the range of formats. */
    public static net.minecraft.server.packs.metadata.pack.PackMetadataSection packMetadata(net.minecraft.network.chat.Component description, int format) {
        return new net.minecraft.server.packs.metadata.pack.PackMetadataSection(description, W26World.packFormats(format, java.util.Optional.empty()));
    }

    /** new CrossedArmsItemLayer(parent, itemInHandRenderer): the layer draws the item from the render state now. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer crossedArmsItemLayer(
            net.minecraft.client.renderer.entity.RenderLayerParent parent, net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer items) {
        return new net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer(parent);
    }

    /** new ArrowLayer(context, renderer), whose arguments 26.4 takes the other way round. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static net.minecraft.client.renderer.entity.layers.ArrowLayer arrowLayer(
            net.minecraft.client.renderer.entity.EntityRendererProvider.Context context, net.minecraft.client.renderer.entity.LivingEntityRenderer renderer) {
        return new net.minecraft.client.renderer.entity.layers.ArrowLayer(renderer, context);
    }

    /** The renderer of worn equipment, which WingsLayer is handed since 26.4. */
    public static net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer equipmentLayers() {
        var game = net.minecraft.client.Minecraft.getInstance();
        try {
            var field = net.minecraft.client.renderer.entity.EntityRenderDispatcher.class.getDeclaredField("equipmentAssets");
            field.setAccessible(true);
            var assets = (net.minecraft.client.resources.model.EquipmentAssetManager) field.get(game.getEntityRenderDispatcher());
            return new net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer(assets, game.getPalettedTextureManager());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** new BeeStingerLayer(renderer): 26.4 also hands it the context the renderer is made from. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static net.minecraft.client.renderer.entity.layers.BeeStingerLayer beeStingerLayer(
            net.minecraft.client.renderer.entity.LivingEntityRenderer renderer) {
        return new net.minecraft.client.renderer.entity.layers.BeeStingerLayer(renderer, S33Renderers.making);
    }
}
