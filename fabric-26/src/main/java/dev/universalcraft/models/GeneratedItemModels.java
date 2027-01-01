package dev.universalcraft.models;

import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.resources.model.ClientItemInfoLoader.LoadedClientInfos;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** Restore the implicit pre-1.21.4 item-to-model link for models supplied by runtime packs. */
public final class GeneratedItemModels {
    private GeneratedItemModels() {}

    public static LoadedClientInfos complete(LoadedClientInfos loaded, Set<Identifier> registered,
                                            Set<String> namespaces, Predicate<Identifier> present) {
        Map<Identifier, ClientItem> extended = null;
        for (Identifier id : registered) {
            if (!namespaces.contains(id.getNamespace()) || loaded.contents().containsKey(id)) continue;
            if (present.test(id.withPath("items/" + id.getPath() + ".json"))) continue;
            if (!present.test(id.withPath("models/item/" + id.getPath() + ".json"))) continue;
            if (extended == null) extended = new HashMap<>(loaded.contents());
            var model = new CuboidItemModelWrapper.Unbaked(id.withPath("item/" + id.getPath()), Optional.empty(), List.of());
            extended.put(id, new ClientItem(model, ClientItem.Properties.DEFAULT));
        }
        return extended == null ? loaded : new LoadedClientInfos(extended);
    }
}
