package dev.universalcraft.neo;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** What NeoForge's attachments need of the game: their registry, the level's registries, and marking things changed. */
public final class NeoAttachments {
    private static final Logger LOG = LoggerFactory.getLogger("UniversalCraft/Attachments");
    private static final Set<String> SAID = ConcurrentHashMap.newKeySet();

    private static volatile @Nullable Registry<AttachmentType<?>> registry;

    private NeoAttachments() { }

    /** NeoForge's registry of them, there only when NeoForge's classes are. */
    @SuppressWarnings("unchecked")
    private static @Nullable Registry<AttachmentType<?>> registry() {
        if (registry == null) {
            try {
                registry = (Registry<AttachmentType<?>>) Class.forName("net.neoforged.neoforge.registries.NeoForgeRegistries")
                        .getField("ATTACHMENT_TYPES").get(null);
            } catch (ReflectiveOperationException | LinkageError e) {
                if (SAID.add("registry")) LOG.warn("NeoForge's registry of attachments is not there, so saved ones are kept unread", e);
            }
        }
        return registry;
    }

    public static @Nullable String id(AttachmentType<?> type) {
        Registry<AttachmentType<?>> all = registry();
        Object id = all == null ? null : all.getKey(type);
        return id == null ? null : id.toString();
    }

    public static @Nullable AttachmentType<?> type(String id) {
        Registry<AttachmentType<?>> all = registry();
        if (all != null) for (AttachmentType<?> type : all) if (id.equals(id(type))) return type;
        return null;
    }

    public static HolderLookup.Provider registries(IAttachmentHolder holder) {
        Object object = holder;
        Level level = object instanceof Entity e ? e.level() : object instanceof BlockEntity b ? b.getLevel()
                : object instanceof LevelChunk c ? c.getLevel() : object instanceof Level l ? l : null;
        return level != null ? level.registryAccess() : RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    public static void changed(IAttachmentHolder holder) {
        Object object = holder;
        if (object instanceof BlockEntity b) b.setChanged();
        else if (object instanceof ChunkAccess c) c.markUnsaved();
    }

    /** Says once per kind what does not work for it yet. */
    public static void used(IAttachmentHolder holder, AttachmentType<?> type, boolean saved, boolean synced) {
        if (saved && (Object) holder instanceof Level level && !level.isClientSide() && SAID.add("level " + id(type))) {
            LOG.warn("The attachment {} of a whole level is not saved with the world yet", id(type));
        }
        if (synced && SAID.add("sync " + id(type))) LOG.warn("The attachment {} is not sent to clients yet", id(type));
    }

    public static void failed(String what, String id, Throwable error) {
        if (SAID.add(what + " " + id)) LOG.error("Could not {} the attachment {}; what was saved of it is kept", what, id, error);
    }

    /** What the mixins keep with a chunk on its way to or from the disk. */
    public interface ChunkData {
        @Nullable CompoundTag universalcraft$attachmentTag();

        void universalcraft$attachmentTag(@Nullable CompoundTag tag);
    }
}
