package dev.universalcraft.legacy.forge.fml.common.network.simpleimpl;

public interface IMessageHandler<Q extends IMessage, R extends IMessage> {
    R onMessage(Q message, MessageContext context);
}
