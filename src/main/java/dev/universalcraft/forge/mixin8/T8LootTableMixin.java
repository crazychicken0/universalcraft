package dev.universalcraft.forge.mixin8;

import dev.universalcraft.forge.ForgeLoot;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Forge's LootTable: its id, and global loot modifiers run on what a table rolls (ForgeLoot.modify). As in Forge, every
 * roll into a list or a consumer goes through the list, whose stacks are split to stack size first and then modified;
 * the raw rolls, which nested tables use, are not modified. With no modifiers loaded the game's own code runs.
 */
@Mixin(LootTable.class)
abstract class T8LootTableMixin implements ForgeLoot.Table {
    @Shadow @Final private List<LootPool> pools;
    @Unique private ResourceLocation universalcraft$id;

    @Shadow
    public abstract ObjectArrayList<ItemStack> getRandomItems(LootParams params, long seed);

    @Shadow
    public abstract ObjectArrayList<ItemStack> getRandomItems(LootParams params);

    @Shadow
    private ObjectArrayList<ItemStack> getRandomItems(LootContext context) {
        throw new AssertionError();
    }

    @Shadow
    public abstract void getRandomItemsRaw(LootContext context, Consumer<ItemStack> output);

    @Override
    public ResourceLocation universalcraft$id() {
        return universalcraft$id;
    }

    @Override
    public void universalcraft$setId(ResourceLocation id) {
        universalcraft$id = id;
    }

    @Override
    public List<LootPool> universalcraft$pools() {
        return pools;
    }

    @Inject(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
            at = @At("RETURN"), cancellable = true)
    private void universalcraft$modify(LootContext context, CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir) {
        cir.setReturnValue(ForgeLoot.modify((LootTable) (Object) this, cir.getReturnValue(), context));
    }

    /** The list is rolled as the game rolls into a consumer, without the hook below. */
    @Redirect(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V"))
    private void universalcraft$rollList(LootTable self, LootContext context, Consumer<ItemStack> output) {
        getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), output));
    }

    @Inject(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;JLjava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    private void universalcraft$seeded(LootParams params, long seed, Consumer<ItemStack> output, CallbackInfo ci) {
        if (!ForgeLoot.active()) return;
        getRandomItems(params, seed).forEach(output);
        ci.cancel();
    }

    @Inject(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;Ljava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    private void universalcraft$params(LootParams params, Consumer<ItemStack> output, CallbackInfo ci) {
        if (!ForgeLoot.active()) return;
        getRandomItems(params).forEach(output);
        ci.cancel();
    }

    @Inject(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    private void universalcraft$context(LootContext context, Consumer<ItemStack> output, CallbackInfo ci) {
        if (!ForgeLoot.active()) return;
        getRandomItems(context).forEach(output);
        ci.cancel();
    }
}
