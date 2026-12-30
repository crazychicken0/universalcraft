package dev.universalcraft.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The game's block of one 1.12.2 block: it asks the old object for everything. */
public class PeerBlock extends net.minecraft.world.level.block.Block implements BlockPeer {
    /** What the game's Block constructor needs from the old block before any field of the peer can be set. */
    private static final ThreadLocal<Block> MAKING = new ThreadLocal<>();
    private static int made;

    private final Block old;

    private PeerBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.old = MAKING.get();
    }

    static net.minecraft.world.level.block.Block create(Block old) {
        Block before = MAKING.get();
        MAKING.set(old);
        try {
            // The name a mod gives comes later, so the game's own id-derived name and loot table are not used.
            BlockBehaviour.Properties p = BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("universalcraft", "legacy_" + made++)))
                    .noOcclusion().noLootTable().dynamicShape().randomTicks();
            return old instanceof ITileEntityProvider ? new WithEntity(p) : new PeerBlock(p);
        } finally {
            MAKING.set(before);
        }
    }

    @Override
    public Block old() {
        return old;
    }

    private String label(String op) {
        return "block " + old.getRegistryName() + " (" + old.getClass().getName() + ") " + op;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        for (Property<?> p : MAKING.get().field_176227_L.properties) builder.add(p);
    }

    @Override
    protected java.util.Optional<ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet>> getSounds(BlockState state) {
        return java.util.Optional.of(old.soundType.key);
    }

    @Override
    public MutableComponent getName() {
        return Legacy.guard(label("getName"), super.getName().copy(), () -> old.name().copy());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Legacy.guard(label("getShape"), super.getShape(state, world, pos, context), () -> {
            AABB box = old.func_185496_a(state, world, pos);
            return box == null ? Shapes.empty() : Shapes.create(box);
        });
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Legacy.guard(label("getCollisionShape"), super.getCollisionShape(state, world, pos, context), () -> {
            List<AABB> boxes = new ArrayList<>();
            AABB around = new AABB(pos).inflate(2);
            if (world instanceof Level level) {
                old.func_185477_a(state, level, pos, around, boxes, null, false);
            } else {
                Block.func_185492_a(pos, around, boxes, old.func_180646_a(state, world, pos));
            }
            VoxelShape shape = Shapes.empty();
            for (AABB box : boxes) shape = Shapes.or(shape, Shapes.create(box.move(-pos.getX(), -pos.getY(), -pos.getZ())));
            return shape;
        });
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter world, BlockPos pos) {
        float hardness = old.field_149782_v;
        return hardness < 0 ? 0 : player.getDestroySpeed(state) / Math.max(hardness, 0.001F) / 30;
    }

    @Override
    public float getExplosionResistance() {
        return Legacy.guard(label("getExplosionResistance"), super.getExplosionResistance(), () -> old.func_149638_a(null));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return Legacy.guard(label("useItemOn"), InteractionResult.PASS, () -> {
            boolean used = old.func_180639_a(world, pos, state, player, hand, hit.getDirection(), (float) (hit.getLocation().x - pos.getX()),
                    (float) (hit.getLocation().y - pos.getY()), (float) (hit.getLocation().z - pos.getZ()));
            return used ? InteractionResult.SUCCESS : InteractionResult.PASS;
        });
    }

    @Override
    protected void attack(BlockState state, Level world, BlockPos pos, Player player) {
        Legacy.guard(label("attack"), () -> old.func_180649_a(world, pos, player));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return Legacy.guard(label("getStateForPlacement"), super.getStateForPlacement(context), () -> {
            Level world = context.getLevel();
            BlockPos pos = context.getClickedPos();
            if (!old.func_176198_a(world, pos, context.getClickedFace())) return null;
            var hit = context.getClickLocation();
            int meta = context.getItemInHand().getOrDefault(Components.META, 0);
            return old.getStateForPlacement(world, pos, context.getClickedFace(), (float) (hit.x - pos.getX()), (float) (hit.y - pos.getY()),
                    (float) (hit.z - pos.getZ()), meta, context.getPlayer(), context.getHand());
        });
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        Legacy.guard(label("setPlacedBy"), () -> old.func_180633_a(world, pos, state, placer, stack));
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState before, boolean moved) {
        if (!before.is(this)) Legacy.guard(label("onPlace"), () -> old.func_176213_c(world, pos, state));
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos, boolean moved) {
        Legacy.guard(label("removal"), () -> old.func_180663_b(world, pos, state));
    }

    @Override
    public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        Legacy.guard(label("playerWillDestroy"), () -> old.func_176208_a(world, pos, state, player));
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader world, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return Legacy.guard(label("updateShape"), state, () -> {
            BlockState now = old.func_176221_a(state, world, pos);
            return now.is(this) ? now : state;
        });
    }

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, net.minecraft.world.level.block.Block block, Orientation orientation, boolean moved) {
        // 26.4 no longer says which neighbour: the block's own position stands for "somewhere next to it".
        Legacy.guard(label("neighborChanged"), () -> old.func_189540_a(state, world, pos, Block.of(block), pos));
    }

    @Override
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        Legacy.guard(label("tick"), () -> old.func_180650_b(world, pos, state, new Random(random.nextLong())));
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (old.field_149789_z) Legacy.guard(label("randomTick"), () -> old.func_180650_b(world, pos, state, new Random(random.nextLong())));
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return Legacy.guard(label("getDrops"), List.of(), () -> {
            NonNullList<ItemStack> drops = NonNullList.create();
            old.getDrops(drops, builder.getLevel(), BlockPos.ZERO, state, 0);
            return drops;
        });
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return Legacy.guard(label("hasAnalogOutputSignal"), false, () -> old.func_149740_M(state));
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, Direction side) {
        return Legacy.guard(label("getAnalogOutputSignal"), 0, () -> old.func_180641_l(state, world, pos));
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return Legacy.guard(label("isSignalSource"), false, () -> old.func_149744_f(state));
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
        return Legacy.guard(label("getSignal"), 0, () -> old.func_180656_a(state, world, pos, side));
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter world, BlockPos pos, Direction side) {
        return Legacy.guard(label("getDirectSignal"), 0, () -> old.func_176211_b(state, world, pos, side));
    }

    /** A block with a tile entity. */
    private static final class WithEntity extends PeerBlock implements EntityBlock {
        private WithEntity(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return Legacy.guard(label("newBlockEntity"), null, () -> {
                TileEntity entity = ((ITileEntityProvider) old()).func_149915_a(null, old().func_176201_c(state));
                return entity == null ? null : PeerBlockEntity.of(entity, pos, state);
            });
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
            return (level, pos, at, entity) -> {
                if (entity instanceof PeerBlockEntity peer && !peer.broken && peer.tile instanceof ITickable ticking) {
                    try {
                        ticking.func_73660_a();
                    } catch (LinkageError e) {
                        peer.broken = true;
                        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(at.getBlock());
                        Legacy.linkageError("block entity " + id + " (mod " + id.getNamespace() + ", " + peer.tile.getClass().getName() + ") at " + pos.toShortString(), e);
                    }
                }
            };
        }
    }
}
