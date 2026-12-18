package pl.anarchyauto;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Hologram w świecie: strzałka + nazwa kierunku, w który spojrzysz po wyjściu z kryjówki. */
final class Hologram {
    private Hologram() {}

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    static void render(WorldRenderContext ctx) {
        if (!Config.I.hologram) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        MatrixStack m = ctx.matrixStack();
        VertexConsumerProvider vc = ctx.consumers();
        if (p == null || m == null || vc == null) return;

        Camera cam = ctx.camera();
        Vec3d camPos = cam.getPos();
        Quaternionf rot = cam.getRotation();
        TextRenderer tr = mc.textRenderer;
        float td = ctx.tickCounter().getTickDelta(false);

        float yaw = Config.I.lookYaw;
        double rad = Math.toRadians(yaw);
        Vec3d dir = new Vec3d(-Math.sin(rad), 0, Math.cos(rad));
        Vec3d base = p.getLerpedPos(td).add(0, 1.2, 0);

        // strzałka względem tego, gdzie patrzy kamera
        float rel = MathHelper.wrapDegrees(yaw - cam.getYaw());
        String arrow = ARROWS[Math.floorMod(Math.round(rel / 45f), 8)];

        // 3 szewrony prowadzące w stronę kierunku
        double[] dist = {1.6, 2.4, 3.2};
        int[] colors = {0xAAFFFFFF, 0xCCFFFF55, 0xFFFFAA00};
        for (int i = 0; i < 3; i++) {
            label(m, vc, tr, base.add(dir.multiply(dist[i])).add(0, -0.45, 0), camPos, rot,
                    Text.literal(arrow), 0.045f, colors[i]);
        }

        // główna etykieta
        float pulse = 1f + 0.06f * (float) Math.sin(System.currentTimeMillis() / 250.0);
        Vec3d top = base.add(dir.multiply(4.2));
        label(m, vc, tr, top, camPos, rot, Text.literal(arrow + " " + Config.compass(yaw)), 0.05f * pulse, 0xFFFFFF55);
        label(m, vc, tr, top.add(0, -0.4, 0), camPos, rot, Text.literal("kierunek po wyjściu"), 0.028f, 0xFFBBBBBB);
    }

    private static void label(MatrixStack m, VertexConsumerProvider vc, TextRenderer tr, Vec3d pos,
                              Vec3d cam, Quaternionf rot, Text text, float scale, int color) {
        m.push();
        m.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
        m.multiply(rot);
        m.scale(-scale, -scale, scale);
        Matrix4f mat = m.peek().getPositionMatrix();
        float x = -tr.getWidth(text) / 2f;
        tr.draw(text, x, 0f, color, false, mat, vc, TextRenderer.TextLayerType.SEE_THROUGH,
                0x66000000, LightmapTextureManager.MAX_LIGHT_COORDINATE);
        m.pop();
    }
}
