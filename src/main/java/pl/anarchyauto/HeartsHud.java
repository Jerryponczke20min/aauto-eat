package pl.anarchyauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;

import java.util.Locale;

/** Mały panel: ile serc masz, ile maksymalnie masz teraz i ile można osiągnąć (limit serwera). */
final class HeartsHud {
    private HeartsHud() {}

    static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        Config c = Config.I;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (!c.hud || p == null || mc.options.hudHidden || mc.currentScreen instanceof ConfigScreen) return;

        TextRenderer tr = mc.textRenderer;
        float hp = p.getHealth();
        float max = p.getMaxHealth();
        float abs = p.getAbsorptionAmount();
        float cap = Config.CAP_HEARTS * 2f;

        String l1 = String.format(Locale.ROOT, "♥ %.1f / %.1f", hp / 2f, max / 2f);
        if (abs > 0) l1 += String.format(Locale.ROOT, "  +%.1f", abs / 2f);
        String l3 = String.format(Locale.ROOT, "Maks. możliwe: %d♥ (teraz %.0f♥)", Config.CAP_HEARTS, max / 2f);
        String status = status();

        int w = Math.max(112, Math.max(tr.getWidth(l1), tr.getWidth(l3)) + 10);
        int h = status != null ? 48 : 38;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int m = 4;
        int x = (c.hudCorner % 2 == 0) ? m : sw - w - m;
        int y = (c.hudCorner < 2) ? m : sh - h - m;

        ctx.fill(x, y, x + w, y + h, 0x90000000);
        ctx.drawBorder(x, y, w, h, 0xFF3C3C5A);

        float ratio = max <= 0 ? 0 : hp / max;
        int col = ratio > 0.5f ? 0xFF55FF55 : ratio > 0.25f ? 0xFFFFFF55 : 0xFFFF5555;
        ctx.drawText(tr, l1, x + 5, y + 4, col, true);

        // pasek: skala = limit serwera
        int bx = x + 5, by = y + 15, bw = w - 10, bh = 6;
        ctx.fill(bx, by, bx + bw, by + bh, 0xFF1A1A24);
        ctx.fill(bx, by, bx + Math.round(bw * clamp01(max / cap)), by + bh, 0xFF3A3A5A);
        ctx.fill(bx, by, bx + Math.round(bw * clamp01(hp / cap)), by + bh, col);
        if (abs > 0) {
            int a0 = bx + Math.round(bw * clamp01(hp / cap));
            int a1 = bx + Math.round(bw * clamp01((hp + abs) / cap));
            ctx.fill(a0, by, a1, by + bh, 0xFFFFD34D);
        }
        for (int i = 1; i < 6; i++) { // co 5 serc
            int tx = bx + bw * i / 6;
            ctx.fill(tx, by, tx + 1, by + bh, 0x80000000);
        }
        ctx.drawBorder(bx - 1, by - 1, bw + 2, bh + 2, 0xFF55557A);

        ctx.drawText(tr, l3, x + 5, y + 25, 0xFFAAAAAA, true);
        if (status != null) ctx.drawText(tr, status, x + 5, y + 36, 0xFF55AAFF, true);
    }

    private static String status() {
        String s = AnarchyAutoMod.PANIC.status();
        if (s != null) return s;
        if (AnarchyAutoMod.EATER.isEating()) return "Jem...";
        return null;
    }

    private static float clamp01(float v) {
        return v < 0 ? 0 : Math.min(v, 1f);
    }
}
