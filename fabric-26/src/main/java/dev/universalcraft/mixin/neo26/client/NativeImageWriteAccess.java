package dev.universalcraft.mixin.neo26.client;

import com.mojang.blaze3d.platform.NativeImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.io.IOException;
import java.nio.channels.WritableByteChannel;

@Mixin(NativeImage.class)
public interface NativeImageWriteAccess {
    @Invoker("writeToChannel")
    boolean universalcraft$writePng(WritableByteChannel channel) throws IOException;
}
