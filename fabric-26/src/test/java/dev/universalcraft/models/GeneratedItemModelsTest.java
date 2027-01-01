package dev.universalcraft.models;

import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.resources.model.ClientItemInfoLoader.LoadedClientInfos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class GeneratedItemModelsTest {
    @Test
    void linksOnlyRegisteredLegacyItemsWithAnActualModelAndNoDefinition() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var dynamic = Identifier.parse("example:wood/boat");
        var names = Set.of(dynamic, Identifier.parse("example:other"), Identifier.parse("example:missing"),
                Identifier.parse("native:wood/boat"));
        var files = Set.of(Identifier.parse("example:models/item/wood/boat.json"),
                Identifier.parse("example:models/item/other.json"), Identifier.parse("example:items/other.json"),
                Identifier.parse("native:models/item/wood/boat.json"));
        var loaded = new LoadedClientInfos(Map.of());
        var completed = GeneratedItemModels.complete(loaded, names, Set.of("example"), files::contains);
        assertEquals(Set.of(dynamic), completed.contents().keySet());
        var model = (CuboidItemModelWrapper.Unbaked) completed.contents().get(dynamic).model();
        assertEquals(Identifier.parse("example:item/wood/boat"), model.model());
        assertSame(completed, GeneratedItemModels.complete(completed, names, Set.of("example"), files::contains));
    }
}
