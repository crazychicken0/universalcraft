package dev.universalcraft.legacy.forge.fml.common.network.simpleimpl;

public interface IMessage {
    void fromBytes(io.netty.buffer.ByteBuf buf);

    void toBytes(io.netty.buffer.ByteBuf buf);
}
