package net.minecraftforge.common.extensions;

/**
 * tinkers17: Forge 1.20.1's IForgeBlockEntity, the interface Forge's BlockEntity implemented. Its methods (onLoad,
 * getPersistentData, getModelData, ...) are on every block entity here through the layer's mixins (H26Hooks,
 * T13PersistentBlockEntityMixin, ForgeBlockEntity), not through this type, so it declares none: a mod interface that
 * extends it (Tinkers' IServantLogic) only needs the type to exist. A call made through this interface type would not
 * link, and the verifier reports it.
 */
public interface IForgeBlockEntity {
}
