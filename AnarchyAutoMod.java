package pl.anarchyauto;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class AnarchyAutoMod implements ClientModInitializer {
    static final AutoEater EATER = new AutoEater();
    static final PanicEscape PANIC = new PanicEscape();

    private static KeyBinding openGui;
    private static KeyBinding setDir;

    @Override
    public void onInitializeClient() {
        Config.load();

        openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anarchyauto.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.anarchyauto"));
        setDir = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.anarchyauto.setdir", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.anarchyauto"));

        ClientTickEvents.END_CLIENT_TICK.register(AnarchyAutoMod::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            EATER.reset();
            PANIC.reset();
        });
        HudRenderCallback.EVENT.register(HeartsHud::render);
        WorldRenderEvents.AFTER_ENTITIES.register(Hologram::render);
    }

    private static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            EATER.reset();
            PANIC.reset();
            return;
        }

        while (openGui.wasPressed()) {
            if (mc.currentScreen == null) mc.setScreen(new ConfigScreen(null));
        }
        while (setDir.wasPressed()) {
            Config.I.lookYaw = MathHelper.wrapDegrees(p.getYaw());
            Config.save();
            p.sendMessage(Text.literal("[AutoEat] Kierunek: " + Config.compass(Config.I.lookYaw)), true);
        }

        // Jedzenie ma pierwszeństwo: gdy AutoEat je, ucieczka czeka i wraca po zjedzeniu.
        EATER.tick(mc, false);
        PANIC.tick(mc, EATER.isEating());
    }
}
