package dev.universalcraft.shim;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/** Gives NeoForge mods' fluids the fluid models of the textures their type's initializeClient hands over. */
public final class NeoFluidModels {
    private NeoFluidModels() { }

    public static void register() {
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            if (BuiltInRegistries.FLUID.getKey(fluid).getNamespace().equals("minecraft")) continue;
            try {
                Object type = NeoFluidTypes.of(fluid);
                IClientFluidTypeExtensions extensions = extensions(type);
                if (extensions == null || extensions.getStillTexture() == null) continue;
                Identifier still = extensions.getStillTexture(), flowing = extensions.getFlowingTexture(),
                        overlay = extensions.getOverlayTexture();
                FluidRenderingRegistry.register(fluid, new FluidModel.Unbaked(new Material(still),
                        new Material(flowing == null ? still : flowing), overlay == null ? null : new Material(overlay),
                        new Tint(extensions)));
            } catch (Exception | LinkageError e) {
                LoggerFactory.getLogger("UniversalCraft").warn("Fluid {} keeps no textures: {}",
                        BuiltInRegistries.FLUID.getKey(fluid), e.toString());
            }
        }
    }

    private static IClientFluidTypeExtensions extensions(Object type) throws ReflectiveOperationException {
        for (Method method : type.getClass().getMethods()) {
            if (!method.getName().equals("initializeClient") || method.getParameterCount() != 1) continue;
            IClientFluidTypeExtensions[] given = new IClientFluidTypeExtensions[1];
            Consumer<Object> take = extensions -> given[0] = (IClientFluidTypeExtensions) extensions;
            method.setAccessible(true);
            method.invoke(type, take);
            return given[0];
        }
        return null;
    }

    private record Tint(IClientFluidTypeExtensions extensions) implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            return extensions.getTintColor();
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return extensions.getTintColor(state.getFluidState(), level, pos);
        }
    }
}
