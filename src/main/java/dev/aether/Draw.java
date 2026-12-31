package dev.aether;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;

public final class Draw {
    final MatrixStack matrices;
    final VertexConsumerProvider consumers;
    final Vec3d eye;
    final float delta;
    private final Camera camera;

    Draw(MatrixStack matrices, VertexConsumerProvider consumers, Camera camera, float delta) {
        this.matrices = matrices;
        this.consumers = consumers;
        this.camera = camera;
        this.eye = camera.getCameraPos();
        this.delta = delta;
    }

    public void box(Box box, int color) {
        Box relative = box.offset(-eye.x, -eye.y, -eye.z);
        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());
        VertexRendering.drawOutline(matrices, lines, VoxelShapes.cuboid(relative),
            0, 0, 0, color, 1.0f);
    }

    public void line(Vec3d start, Vec3d end, int color) {
        Vec3d from = start.subtract(eye);
        Vec3d to = end.subtract(eye);
        float red = ((color >> 16) & 0xFF) / 255f;
        float green = ((color >> 8) & 0xFF) / 255f;
        float blue = (color & 0xFF) / 255f;
        float alpha = ((color >>> 24) & 0xFF) / 255f;
        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());
        MatrixStack.Entry entry = matrices.peek();
        lines.vertex(entry, (float) from.x, (float) from.y, (float) from.z)
            .color(red, green, blue, alpha)
            .normal(entry, (float) to.subtract(from).normalize().getX(),
                (float) to.subtract(from).normalize().getY(), (float) to.subtract(from).normalize().getZ());
        lines.vertex(entry, (float) to.x, (float) to.y, (float) to.z)
            .color(red, green, blue, alpha)
            .normal(entry, (float) to.subtract(from).normalize().getX(),
                (float) to.subtract(from).normalize().getY(), (float) to.subtract(from).normalize().getZ());
    }
}
