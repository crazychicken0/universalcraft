package dev.universalcraft.render.mixin.client;

/**
 * Not a mixin on 26.4. On 1.21.10 this adds NeoForge 21.10's getRenderType to BlockModelPart, which 26.4 no longer has
 * (its parts are BlockStateModelPart, with other methods), so mods that call it on a BlockModelPart are reported as
 * blocked by the missing class. This empty class takes the place of the 1.21.10 one in the 26.4 jar, because the port
 * refuses a mixin whose target is gone; it is not listed in fabric-26's universalcraft.render.mixins.json.
 */
final class BlockModelPartMixin {
    private BlockModelPartMixin() {}
}
