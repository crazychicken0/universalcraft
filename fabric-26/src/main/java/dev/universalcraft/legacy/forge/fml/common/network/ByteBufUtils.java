package dev.universalcraft.legacy.forge.fml.common.network;

import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;

public class ByteBufUtils {
    public static void writeUTF8String(ByteBuf buf, String text) {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        net.minecraft.network.VarInt.write(buf, data.length);
        buf.writeBytes(data);
    }

    public static String readUTF8String(ByteBuf buf) {
        byte[] data = new byte[net.minecraft.network.VarInt.read(buf)];
        buf.readBytes(data);
        return new String(data, StandardCharsets.UTF_8);
    }
}
