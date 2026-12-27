package dev.universalcraft.models;

/**
 * A vertex consumer that needs to know where a vertex ends, as VertexConsumer.endVertex told it before 1.21. The
 * fabric-26 RenderVertices.endVertex, which takes the place of old mods' endVertex calls, tells consumers of this kind.
 */
public interface ModelsVertexEnd {
    void universalcraft$endVertex();
}
