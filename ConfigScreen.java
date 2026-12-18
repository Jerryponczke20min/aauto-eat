package pl.anarchyauto;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

public class ConfigScreen extends Screen {
    private final Screen parent;

    public ConfigScreen(Screen parent) {
        super(Text.literal("Anarchy AutoEat"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Config c = Config.I;
        int w = 150, step = 24;
        int lx = width / 2 - 155, rx = width / 2 + 5;
        int y = 34;

        // ---- lewa kolumna: jedzenie ----
        addDrawableChild(toggle(lx, y, w, "Auto-eat", () -> c.autoEat, v -> c.autoEat = v));
        addDrawableChild(new Slider(lx, y + step, w, 0, 19, c.eatStart,
                v -> "Zacznij jeść przy: " + v + "/20", v -> c.eatStart = v));
        addDrawableChild(new Slider(lx, y + step * 2, w, 1, 20, c.eatUntil,
                v -> "Jedz do: " + v + "/20", v -> c.eatUntil = v));
        addDrawableChild(toggle(lx, y + step * 3, w, "Jedz z offhand", () -> c.useOffhand, v -> c.useOffhand = v));
        addDrawableChild(toggle(lx, y + step * 4, w, "Jedzenie z EQ", () -> c.takeFromInventory, v -> c.takeFromInventory = v));
        addDrawableChild(toggle(lx, y + step * 5, w, "Złote jabłka", () -> c.allowGapples, v -> c.allowGapples = v));

        // ---- prawa kolumna: ucieczka ----
        addDrawableChild(toggle(rx, y, w, "Ucieczka pod ziemię", () -> c.escapeEnabled, v -> c.escapeEnabled = v));
        addDrawableChild(new Slider(rx, y + step, w, 1, Config.CAP_HEARTS * 2, c.panicHalf,
                v -> String.format(Locale.ROOT, "Uciekaj gdy HP ≤ %.1f♥", v / 2f), v -> c.panicHalf = v));
        addDrawableChild(new Slider(rx, y + step * 2, w, 2, Config.CAP_HEARTS * 2, c.resumeHalf,
                v -> String.format(Locale.ROOT, "Wyjdź gdy HP ≥ %.1f♥", v / 2f), v -> c.resumeHalf = v));
        addDrawableChild(new Slider(rx, y + step * 3, w, -180, 180, Math.round(MathHelper.wrapDegrees(c.lookYaw)),
                v -> "Kierunek: " + Config.compass(v), v -> c.lookYaw = v));
        addDrawableChild(ButtonWidget.builder(Text.literal("Kierunek = tam gdzie patrzę"), b -> {
            if (client != null && client.player != null) {
                c.lookYaw = MathHelper.wrapDegrees(client.player.getYaw());
                clearAndInit();
            }
        }).dimensions(rx, y + step * 4, w, 20).build());
        addDrawableChild(toggle(rx, y + step * 5, w, "Hologram kierunku", () -> c.hologram, v -> c.hologram = v));
        addDrawableChild(toggle(rx, y + step * 6, w, "HUD serc", () -> c.hud, v -> c.hud = v));

        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(width / 2 - 75, y + step * 7 + 6, 150, 20).build());
    }

    private static ButtonWidget toggle(int x, int y, int w, String name, BooleanSupplier get, Consumer<Boolean> set) {
        return ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(label(name, get.getAsBoolean()));
        }).dimensions(x, y, w, 20).build();
    }

    private static Text label(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "§aON" : "§cOFF"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Jedzenie"), width / 2 - 80, 24, 0xAAAAAA);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("Ucieczka"), width / 2 + 80, 24, 0xAAAAAA);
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
