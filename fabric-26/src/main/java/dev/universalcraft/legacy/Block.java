package dev.universalcraft.legacy;

import dev.universalcraft.legacy.forge.registries.IForgeRegistryEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A block as 1.12.2 knew it: the methods mods override and call, under their SRG names. Each stands for one block of the
 * game: a mod's own gets a {@link PeerBlock}, and the game's blocks are wrapped when a mod asks for them.
 */
public class Block extends IForgeRegistryEntry.Impl<Block> {
    private static final Map<net.minecraft.world.level.block.Block, Block> WRAPPED = new HashMap<>();

    public static final Random RANDOM = new Random();
    public static final RegistryNamespaced<net.minecraft.world.level.block.Block, Block> field_149771_c =
            new RegistryNamespaced<>(BuiltInRegistries.BLOCK, Block::of, Block::getRegistryName);
    public static final AABB field_185505_j = new AABB(0, 0, 0, 1, 1, 1);
    public static final AABB field_185506_k = null;

    /** The game's block this one stands for. */
    public final net.minecraft.world.level.block.Block peer;
    public final BlockStateContainer field_176227_L;
    public float field_149782_v;
    public float field_149781_w;
    public int field_149784_t;
    public String unlocalizedName = "";
    public CreativeTabs tab;
    public SoundType soundType = SoundType.field_185851_d;
    public boolean field_149789_z;
    public boolean field_149758_A;
    public final Material material;
    private BlockState defaultState;

    public Block(Material material) {
        this(material, material.color);
    }

    public Block(Material material, MapColor color) {
        this.material = material;
        this.field_176227_L = func_180661_e();
        this.peer = PeerBlock.create(this);
        this.defaultState = peer.defaultBlockState();
    }

    /** A wrapper of one of the game's own blocks. */
    Block(net.minecraft.world.level.block.Block peer) {
        this.material = Material.field_151576_e;
        this.field_176227_L = null;
        this.peer = peer;
        this.defaultState = peer.defaultBlockState();
    }

    public static Block of(net.minecraft.world.level.block.Block block) {
        if (block instanceof BlockPeer p) return p.old();
        return WRAPPED.computeIfAbsent(block, Block::wrap);
    }

    /** Old code holds a few of the game's blocks by their old classes. */
    private static Block wrap(net.minecraft.world.level.block.Block block) {
        if (block == net.minecraft.world.level.block.Blocks.WATER || block == net.minecraft.world.level.block.Blocks.LAVA) return new BlockStaticLiquid(block);
        if (block == net.minecraft.world.level.block.Blocks.FIRE) return new BlockFire(block);
        return new Block(block);
    }

    // ---- registry ----

    @Override
    public Identifier getRegistryName() {
        Identifier own = super.getRegistryName();
        return own != null ? own : BuiltInRegistries.BLOCK.getKey(peer);
    }

    // ---- states ----

    public BlockStateContainer func_180661_e() {
        return new BlockStateContainer(this, new Property<?>[0]);
    }

    public BlockState func_176223_P() {
        return defaultState;
    }

    public void func_180632_j(BlockState state) {
        defaultState = state;
    }

    public BlockState func_176203_a(int meta) {
        return func_176223_P();
    }

    public int func_176201_c(BlockState state) {
        return 0;
    }

    public BlockState func_176221_a(BlockState state, BlockGetter world, BlockPos pos) {
        return state;
    }

    // ---- settings ----

    public Block func_149711_c(float hardness) {
        field_149782_v = hardness;
        if (field_149781_w < hardness * 5) field_149781_w = hardness * 5;
        return this;
    }

    public Block func_149752_b(float resistance) {
        field_149781_w = resistance * 3;
        return this;
    }

    public Block func_149715_a(float light) {
        field_149784_t = (int) (15 * light);
        return this;
    }

    public Block func_149713_g(int opacity) {
        return this;
    }

    public Block func_149663_c(String name) {
        unlocalizedName = name;
        return this;
    }

    /** {@code tile.name.name}, as 1.12.2's lang files spell it. */
    public String func_149739_a() {
        return "tile." + unlocalizedName;
    }

    public Block func_149647_a(CreativeTabs tab) {
        this.tab = tab;
        return this;
    }

    public Block func_149672_a(SoundType sound) {
        soundType = sound;
        return this;
    }

    public Block func_149675_a(boolean random) {
        field_149789_z = random;
        return this;
    }

    public SoundType getSoundType(BlockState state, Level world, BlockPos pos, Entity entity) {
        return soundType;
    }

    public SoundType func_185467_w() {
        return soundType;
    }

    // ---- shape ----

    public AABB func_185496_a(BlockState state, BlockGetter world, BlockPos pos) {
        return field_185505_j;
    }

    public AABB func_180646_a(BlockState state, BlockGetter world, BlockPos pos) {
        return func_185496_a(state, world, pos);
    }

    public void func_185477_a(BlockState state, Level world, BlockPos pos, AABB entityBox, List<AABB> boxes, Entity entity, boolean actual) {
        func_185492_a(pos, entityBox, boxes, func_180646_a(state, world, pos));
    }

    public static void func_185492_a(BlockPos pos, AABB entityBox, List<AABB> boxes, AABB box) {
        if (box == null) return;
        AABB at = box.move(pos.getX(), pos.getY(), pos.getZ());
        if (entityBox.intersects(at)) boxes.add(at);
    }

    public RayTraceResult func_180636_a(BlockState state, Level world, BlockPos pos, Vec3 start, Vec3 end) {
        return func_185503_a(pos, start, end, func_185496_a(state, world, pos));
    }

    public RayTraceResult func_185503_a(BlockPos pos, Vec3 start, Vec3 end, AABB box) {
        return box.move(pos.getX(), pos.getY(), pos.getZ()).clip(start, end)
                .map(hit -> new RayTraceResult(hit, Direction.getApproximateNearest(start.subtract(end)), pos)).orElse(null);
    }

    public boolean func_149662_c(BlockState state) {
        return true;
    }

    public boolean func_149686_d(BlockState state) {
        return true;
    }

    public boolean func_149721_r(BlockState state) {
        return func_149686_d(state);
    }

    public boolean isNormalCube(BlockState state, BlockGetter world, BlockPos pos) {
        return func_149721_r(state);
    }

    public boolean isSideSolid(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
        return func_149662_c(state) && func_149686_d(state);
    }

    public BlockFaceShape func_193383_a(BlockGetter world, BlockState state, BlockPos pos, Direction side) {
        return BlockFaceShape.SOLID;
    }

    public BlockRenderLayer func_180664_k() {
        return BlockRenderLayer.SOLID;
    }

    public EnumBlockRenderType func_149645_b(BlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    public boolean func_176225_a(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
        return true;
    }

    public boolean func_149751_l(BlockState state) {
        return false;
    }

    public boolean func_185481_k(BlockState state) {
        return true;
    }

    public boolean canBeConnectedTo(BlockGetter world, BlockPos pos, Direction side) {
        return false;
    }

    // ---- placing and breaking ----

    public boolean func_176196_c(Level world, BlockPos pos) {
        return world.getBlockState(pos).canBeReplaced();
    }

    public boolean func_176198_a(Level world, BlockPos pos, Direction side) {
        return func_176196_c(world, pos);
    }

    public boolean func_176200_f(BlockGetter world, BlockPos pos) {
        return material.replaceable;
    }

    public BlockState func_180642_a(Level world, BlockPos pos, Direction side, float x, float y, float z, int meta, LivingEntity placer) {
        return func_176203_a(meta);
    }

    public BlockState getStateForPlacement(Level world, BlockPos pos, Direction side, float x, float y, float z, int meta, LivingEntity placer, InteractionHand hand) {
        return func_180642_a(world, pos, side, x, y, z, meta, placer);
    }

    public void func_180633_a(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
    }

    public void func_176213_c(Level world, BlockPos pos, BlockState state) {
    }

    public void func_180663_b(Level world, BlockPos pos, BlockState state) {
    }

    public void func_176208_a(Level world, BlockPos pos, BlockState state, Player player) {
    }

    public void func_176206_d(Level world, BlockPos pos, BlockState state) {
    }

    public void func_180657_a(Level world, Player player, BlockPos pos, BlockState state, TileEntity entity, ItemStack tool) {
    }

    public boolean removedByPlayer(BlockState state, Level world, BlockPos pos, Player player, boolean willHarvest) {
        func_176208_a(world, pos, state, player);
        return world.removeBlock(pos, false);
    }

    public Item func_180660_a(BlockState state, Random random, int fortune) {
        return Item.func_150898_a(this);
    }

    public int func_180651_a(BlockState state) {
        return 0;
    }

    public int func_149745_a(Random random) {
        return 1;
    }

    public static void func_180635_a(Level world, BlockPos pos, ItemStack stack) {
        if (!world.isClientSide() && !stack.isEmpty()) net.minecraft.world.level.block.Block.popResource(world, pos, stack);
    }

    /** Forge's: what breaking the block leaves. */
    public void getDrops(NonNullList<ItemStack> drops, BlockGetter world, BlockPos pos, BlockState state, int fortune) {
        Item item = func_180660_a(state, RANDOM, fortune);
        int count = func_149745_a(RANDOM);
        if (item == null || count <= 0 || item.peer == net.minecraft.world.item.Items.AIR) return;
        ItemStack stack = new ItemStack(item.peer, count);
        int meta = func_180651_a(state);
        if (meta != 0) stack.set(Components.META, meta);
        drops.add(stack);
    }

    public void func_176226_b(Level world, BlockPos pos, BlockState state, int fortune) {
        NonNullList<ItemStack> drops = NonNullList.create();
        getDrops(drops, world, pos, state, fortune);
        for (ItemStack stack : drops) func_180635_a(world, pos, stack);
    }

    public ItemStack getPickBlock(BlockState state, RayTraceResult target, Level world, BlockPos pos, Player player) {
        Item item = Item.func_150898_a(this);
        return item == null ? ItemStack.EMPTY : new ItemStack(item.peer);
    }

    public void func_149666_a(CreativeTabs tab, NonNullList<ItemStack> list) {
        Item item = Item.func_150898_a(this);
        if (item != null) list.add(new ItemStack(item.peer));
    }

    // ---- what happens to it ----

    public boolean func_180639_a(Level world, BlockPos pos, BlockState state, Player player, InteractionHand hand, Direction side, float x, float y, float z) {
        return false;
    }

    public void func_180649_a(Level world, BlockPos pos, Player player) {
    }

    public void func_189540_a(BlockState state, Level world, BlockPos pos, Block neighbour, BlockPos from) {
    }

    public void func_180650_b(Level world, BlockPos pos, BlockState state, Random random) {
    }

    public void func_180655_c(BlockState state, Level world, BlockPos pos, Random random) {
    }

    public int func_149738_a(Level world) {
        return 10;
    }

    public void func_180634_a(Level world, BlockPos pos, BlockState state, Entity entity) {
    }

    public void func_176216_a(Level world, Entity entity) {
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0, 1));
    }

    public void func_180658_a(Level world, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 1, world.damageSources().fall());
    }

    public boolean func_189539_a(BlockState state, Level world, BlockPos pos, int id, int param) {
        return false;
    }

    public boolean func_149740_M(BlockState state) {
        return false;
    }

    public int func_180641_l(BlockState state, Level world, BlockPos pos) {
        return 0;
    }

    public boolean func_149744_f(BlockState state) {
        return false;
    }

    public int func_180656_a(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
        return 0;
    }

    public int func_176211_b(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
        return 0;
    }

    public float func_149638_a(Entity exploder) {
        return field_149781_w / 5;
    }

    public void func_190948_a(ItemStack stack, Level world, List<String> lines, Object flag) {
    }

    public Component name() {
        return Component.translatable(func_149739_a() + ".name");
    }
}
