package net.minecraftforge.fluids;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.universalcraft.forge.ForgeFluids;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.Optional;

/** An amount of a fluid in millibuckets (1000 to a bucket), with optional extra data, as Forge 1.20.1 has it. */
public class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    public static final Codec<FluidStack> CODEC = RecordCodecBuilder.create(i -> i.group(
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("FluidName").forGetter(FluidStack::getFluid),
            Codec.INT.fieldOf("Amount").forGetter(FluidStack::getAmount),
            CompoundTag.CODEC.optionalFieldOf("Tag").forGetter(s -> Optional.ofNullable(s.tag))
    ).apply(i, (fluid, amount, tag) -> new FluidStack(fluid, amount, tag.orElse(null))));

    private boolean isEmpty;
    private int amount;
    private CompoundTag tag;
    private final Fluid fluid;

    public FluidStack(Fluid fluid, int amount) {
        if (fluid == null) throw new IllegalArgumentException("Cannot create a fluidstack from a null fluid");
        if (fluid != Fluids.EMPTY && BuiltInRegistries.FLUID.getKey(fluid).equals(BuiltInRegistries.FLUID.getDefaultKey())) {
            throw new IllegalArgumentException("Cannot create a fluidstack from an unregistered fluid");
        }
        this.fluid = fluid;
        this.amount = amount;
        updateEmpty();
    }

    public FluidStack(Fluid fluid, int amount, CompoundTag nbt) {
        this(fluid, amount);
        if (nbt != null) tag = nbt.copy();
    }

    public FluidStack(FluidStack stack, int amount) {
        this(stack.getFluid(), amount, stack.tag);
    }

    /** Reads Forge's format: FluidName, Amount and an optional Tag. */
    public static FluidStack loadFluidStackFromNBT(CompoundTag nbt) {
        if (nbt == null) return EMPTY;
        String name = nbt.getStringOr("FluidName", "");
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id == null || !BuiltInRegistries.FLUID.containsKey(id)) return EMPTY;
        Fluid fluid = BuiltInRegistries.FLUID.getValue(id);
        FluidStack stack = new FluidStack(fluid, nbt.getIntOr("Amount", 0));
        nbt.getCompound("Tag").ifPresent(t -> stack.tag = t);
        return stack;
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {
        nbt.putString("FluidName", BuiltInRegistries.FLUID.getKey(getFluid()).toString());
        nbt.putInt("Amount", amount);
        if (tag != null) nbt.put("Tag", tag);
        return nbt;
    }

    public void writeToPacket(FriendlyByteBuf buf) {
        buf.writeVarInt(BuiltInRegistries.FLUID.getId(getFluid()));
        buf.writeVarInt(getAmount());
        buf.writeNbt(tag);
    }

    public static FluidStack readFromPacket(FriendlyByteBuf buf) {
        Fluid fluid = BuiltInRegistries.FLUID.byId(buf.readVarInt());
        int amount = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        if (fluid == null || fluid == Fluids.EMPTY) return EMPTY;
        return new FluidStack(fluid, amount, tag);
    }

    public final Fluid getFluid() {
        return isEmpty ? Fluids.EMPTY : fluid;
    }

    public final Fluid getRawFluid() {
        return fluid;
    }

    public boolean isEmpty() {
        return isEmpty;
    }

    protected void updateEmpty() {
        isEmpty = getRawFluid() == Fluids.EMPTY || amount <= 0;
    }

    public int getAmount() {
        return isEmpty ? 0 : amount;
    }

    public void setAmount(int amount) {
        if (fluid == Fluids.EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
        this.amount = amount;
        updateEmpty();
    }

    public void grow(int amount) {
        setAmount(this.amount + amount);
    }

    public void shrink(int amount) {
        setAmount(this.amount - amount);
    }

    public boolean hasTag() {
        return tag != null;
    }

    public CompoundTag getTag() {
        return tag;
    }

    public void setTag(CompoundTag tag) {
        if (fluid == Fluids.EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
        this.tag = tag;
    }

    public CompoundTag getOrCreateTag() {
        if (tag == null) setTag(new CompoundTag());
        return tag;
    }

    public CompoundTag getChildTag(String childName) {
        return tag == null ? null : tag.getCompound(childName).orElse(null);
    }

    public CompoundTag getOrCreateChildTag(String childName) {
        CompoundTag parent = getOrCreateTag();
        Optional<CompoundTag> child = parent.getCompound(childName);
        if (child.isPresent()) return child.get();
        CompoundTag made = new CompoundTag();
        parent.put(childName, made);
        return made;
    }

    public void removeChildTag(String childName) {
        if (tag != null) dev.universalcraft.forge.ForgeGame.removeKey(tag, childName);
    }

    public Component getDisplayName() {
        return ForgeFluids.type(getFluid()).getDescription(this);
    }

    public String getTranslationKey() {
        return ForgeFluids.type(getFluid()).getDescriptionId(this);
    }

    public FluidStack copy() {
        return new FluidStack(getFluid(), amount, tag);
    }

    /** Same fluid and same extra data; the amount does not count. */
    public boolean isFluidEqual(FluidStack other) {
        return getFluid() == other.getFluid() && areFluidStackTagsEqual(this, other);
    }

    public static boolean areFluidStackTagsEqual(FluidStack a, FluidStack b) {
        return a.tag == null ? b.tag == null : b.tag != null && a.tag.equals(b.tag);
    }

    public boolean containsFluid(FluidStack other) {
        return isFluidEqual(other) && amount >= other.amount;
    }

    public boolean isFluidStackIdentical(FluidStack other) {
        return isFluidEqual(other) && amount == other.amount;
    }

    public boolean isFluidEqual(ItemStack other) {
        return ForgeFluids.contained(other).map(this::isFluidEqual).orElse(false);
    }

    @Override
    public final int hashCode() {
        int code = 1;
        code = 31 * code + getFluid().hashCode();
        code = 31 * code + amount;
        if (tag != null) code = 31 * code + tag.hashCode();
        return code;
    }

    /** As in Forge, equal stacks have the same fluid and data, whatever their amounts. */
    @Override
    public final boolean equals(Object o) {
        return o instanceof FluidStack other && isFluidEqual(other);
    }
}
