package dev.universalcraft.shim;

import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** BlockElementRotation of mods made before 1.21.2: one rotation about an axis through {@code origin} (pixels). */
public record ModelsBlockElementRotation(Vector3f origin, Direction.Axis axis, float angle, boolean rescale) {
}
