package pl.anarchyauto;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

public class ConfigScreen extends Screen {
    private static final int ROW = 22, W = 150, PANEL_H = 228;
    private static final String[] CORNERS = {"lewy góra", "prawy góra", "lewy dół", "prawy dół"};

    private final Screen parent;
    private Slider startSlider, untilSlider;
    private int px0, py0, px1, lx, rx, wy;

    public ConfigScreen(Screen parent) {
        super(Text.literal("Anarchy AutoEat"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.I;
        int cx = width / 2;
        px0 = cx - 170;
        px1 = cx + 170;
        py0 = Math.max(6, (height - PANEL_H) / 2);
        lx = cx - 160;
        rx = cx + 10;
        wy = py0 + 40;

        // ---- lewa kolumna: jedzenie ----
        addDrawableChild(toggle(lx, wy, "Auto-eat", () -> c.autoEat, v -> c.autoEat = v));

        startSlider = new Slider(lx, wy + ROW, W, 0, 19, c.eatStart,
                v -> "Zacznij jeść przy: " + v + "/20",
                v -> {
                    c.eatStart = v;
                    if (c.eatUntil <= v) { // cel zawsze wyżej niż start
                        c.eatUntil = v + 1;
                        untilSlider.setInt(v + 1);
                    }
                });
        untilSlider = new Slider(lx, wy + ROW * 2, W, 1, 20, c.eatUntil,
                v -> "Jedz do: " + v + "/20",
                v -> {
                    c.eatUntil = v;
                    if (c.eatStart >= v) {
                        c.eatStart = v - 1;
                        startSlider.setInt(v - 1);
                    }
                });
        addDrawableChild(startSlider);
        addDrawableChild(untilSlider);
        addDrawableChild(toggle(lx, wy + ROW * 3, "Jedz z offhand", () -> c.useOffhand, v -> c.useOffhand = v));
        addDrawableChild(toggle(lx, wy + ROW * 4, "Jedzenie z EQ", () -> c.takeFromInventory, v -> c.takeFromInventory = v));
        addDrawableChild(toggle(lx, wy + ROW * 5, "Złote jabłka", () -> c.allowGapples, v -> c.allowGapples = v));
        // wiersz 6 po lewej: podgląd serc (rysowany w renderBackground)

        // ---- prawa kolumna: ucieczka ----
        addDrawableChild(toggle(rx, wy, "Ucieczka pod ziemię", () -> c.escapeEnabled, v -> c.escapeEnabled = v));
        addDrawableChild(new Slider(rx, wy + ROW, W, 1, Config.CAP_HEARTS * 2, c.panicHalf,
                v -> String.format(Locale.ROOT, "Uciekaj gdy HP ≤ %.1f♥", v / 2f),
                v -> {
                    c.panicHalf = v;
                    if (c.resumeHalf <= v) c.resumeHalf = Math.min(Config.CAP_HEARTS * 2, v + 1);
                }));
        addDrawableChild(new Slider(rx, wy + ROW * 2, W, 2, Config.CAP_HEARTS * 2, c.resumeHalf,
                v -> String.format(Locale.ROOT, "Wyjdź gdy HP ≥ %.1f♥", v / 2f),
                v -> c.resumeHalf = v));
        addDrawableChild(new Slider(rx, wy + ROW * 3, W, -180, 180, Math.round(MathHelper.wrapDegrees(c.lookYaw)),
                v -> "Kierunek: " + Config.compass(v), v -> c.lookYaw = v));
        addDrawableChild(ButtonWidget.builder(Text.literal("Kierunek = tam gdzie patrzę"), b -> {
            if (client != null && client.player != null) {
                c.lookYaw = MathHelper.wrapDegrees(client.player.getYaw());
                clearAndInit();
            }
        }).dimensions(rx, wy + ROW * 4, W, 20).build());
        addDrawableChild(toggle(rx, wy + ROW * 5, "Hologram kierunku", () -> c.hologram, v -> c.hologram = v));
        addDrawableChild(ButtonWidget.builder(hudLabel(), b -> {
            if (!c.hud) { c.hud = true; c.hudCorner = 0; }
            else if (c.hudCorner < 3) c.hudCorner++;
            else c.hud = false;
            b.setMessage(hudLabel());
        }).dimensions(rx, wy + ROW * 6, W, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(cx - 75, py0 + 200, 150, 20).build());
    }

    private static Text hudLabel() {
        Config c = Config.I;
        return Text.literal("HUD serc: " + (c.hud ? "§a" + CORNERS[c.hudCorner] : "§cOFF"));
    }

    private static ButtonWidget toggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        return ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(label(name, get.getAsBoolean()));
        }).dimensions(x, y, W, 20).build();
    }

    private static Text label(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "§aON" : "§cOFF"));
    }

    /** Tło + panele + nagłówki + podgląd serc. Widgety rysuje potem Screen.render. */
    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        Config c = Config.I;
        int cx = width / 2;
        int py1 = py0 + PANEL_H;

        // panel główny
        ctx.fill(px0, py0, px1, py1, 0xE0101018);
        ctx.drawBorder(px0, py0, px1 - px0, PANEL_H, 0xFF3C3C5A);
        // pasek tytułowy
        ctx.fill(px0 + 1, py0 + 1, px1 - 1, py0 + 22, 0xFF1E1E32);
        ctx.fill(px0 + 1, py0 + 22, px1 - 1, py0 + 23, 0xFF55FF88);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("♥ Anarchy AutoEat + Panic ♥"), cx, py0 + 7, 0xFFFFFF);

        // karty kolumn
        ctx.fill(cx - 165, py0 + 28, cx - 5, py0 + 194, 0x50000000);
        ctx.fill(cx + 5, py0 + 28, cx + 165, py0 + 194, 0x50000000);
        ctx.fill(cx - 165, py0 + 28, cx - 5, py0 + 29, 0xFFE0A030);
        ctx.fill(cx + 5, py0 + 28, cx + 165, py0 + 29, 0xFF55AAFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("JEDZENIE"), cx - 85, py0 + 31, 0xFFE0A030);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("UCIECZKA"), cx + 85, py0 + 31, 0xFF55AAFF);

        drawHeartPreview(ctx, c, lx, wy + ROW * 6);

        // stopka
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Kierunek po wyjściu: " + Config.compass(c.lookYaw)), cx, py0 + 217, 0xFFAAAAAA);
    }

    /** Pasek skali 0..limit serwera: HP teraz, maks. teraz oraz progi ucieczki (czerwony) i wyjścia (zielony). */
    private void drawHeartPreview(DrawContext ctx, Config c, int x, int y) {
        ClientPlayerEntity p = client != null ? client.player : null;
        float hp = p != null ? p.getHealth() : 28f;
        float max = p != null ? p.getMaxHealth() : 40f;
        float cap = Config.CAP_HEARTS * 2f;
        int inner = W - 2;

        ctx.fill(x, y, x + W, y + 20, 0xFF14141E);
        ctx.fill(x + 1, y + 1, x + 1 + Math.round(inner * clamp01(max / cap)), y + 19, 0xFF2E2E48);
        ctx.fill(x + 1, y + 1, x + 1 + Math.round(inner * clamp01(hp / cap)), y + 19, 0xFF2F9E44);
        int pm = x + 1 + Math.round(inner * clamp01(c.panicHalf / cap));
        int rm = x + 1 + Math.round(inner * clamp01(c.resumeHalf / cap));
        ctx.fill(pm, y, pm + 1, y + 20, 0xFFFF5555);
        ctx.fill(rm, y, rm + 1, y + 20, 0xFF55FF55);
        ctx.drawBorder(x, y, W, 20, 0xFF55557A);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal(String.format(Locale.ROOT, "♥ %.1f / %.1f  (limit %d)", hp / 2f, max / 2f, Config.CAP_HEARTS)),
                x + W / 2, y + 6, 0xFFFFFF);
    }

    private static float clamp01(float v) {
        return v < 0 ? 0 : Math.min(v, 1f);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public void close() {
        Config.save();
        client.setScreen(parent);
    }

    private static class Slider extends SliderWidget {
        private final int min, max;
        private final IntFunction<String> label;
        private final IntConsumer setter;

        Slider(int x, int y, int w, int min, int max, int cur, IntFunction<String> label, IntConsumer setter) {
            super(x, y, w, 20, Text.empty(), (MathHelper.clamp(cur, min, max) - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.label = label;
            this.setter = setter;
            updateMessage();
        }

        private int val() {
            return min + (int) Math.round(value * (max - min));
        }

        /** Ustawia suwak z kodu (np. gdy drugi suwak wymusza zakres). */
        void setInt(int v) {
            value = (MathHelper.clamp(v, min, max) - min) / (double) (max - min);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label.apply(val())));
        }

        @Override
        protected void applyValue() {
            setter.accept(val());
        }
    }
}
