package pl.anarchyauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

/**
 * Celowanie "jak człowiek": kamera obraca się płynnie, w kilku krokach, z hamowaniem przy celu,
 * małym drżeniem i ruchem w jednostkach takich jak prawdziwa mysz (czułość z ustawień gry).
 * Zgodne z regulaminem serwera: automatyczne stawianie ma przypominać działanie człowieka.
 */
final class HumanAim {
    private HumanAim() {}

    static final Random R = new Random();

    /** Losowa liczba z przedziału [min, max]. */
    static int rnd(int min, int max) {
        return min + R.nextInt(max - min + 1);
    }

    static float rndF(float min, float max) {
        return min + R.nextFloat() * (max - min);
    }

    /** Jeden krok obrotu w stronę punktu. Zwraca odległość kątową, która została do celu. */
    static float step(MinecraftClient mc, Vec3d target) {
        ClientPlayerEntity p = mc.player;
        Vec3d e = p.getEyePos();
        double dx = target.x - e.x, dy = target.y - e.y, dz = target.z - e.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float ty = (float) (MathHelper.atan2(dz, dx) * 57.29577951308232 - 90.0);
        float tp = (float) -(MathHelper.atan2(dy, h) * 57.29577951308232);

        float dYaw = MathHelper.wrapDegrees(ty - p.getYaw());
        float dPitch = tp - p.getPitch();
        float dist = MathHelper.hypot(dYaw, dPitch);
        if (dist < 0.05f) return dist;

        // ease-out: duży kąt = szybciej, przy celu zwalnia; prędkość lekko się waha
        float k = MathHelper.clamp(0.22f + rndF(-0.06f, 0.08f), 0.1f, 0.4f);
        float move = Math.min(dist, Math.max(dist * k, rndF(0.6f, 1.4f)));
        float f = move / dist;
        float wantYaw = dYaw * f + rndF(-0.12f, 0.12f);
        float wantPitch = dPitch * f + rndF(-0.12f, 0.12f);

        // zamiana na "kliknięcia myszy": jeden krok = tyle stopni co przy realnym ruchu myszką
        double sens = mc.options.getMouseSensitivity().getValue();
        double s = sens * 0.6 + 0.2;
        double g = s * s * s * 8.0;           // mnożnik jak w obsłudze myszy
        double degPerCount = g * 0.15;        // stopnie na jedno "kliknięcie"
        long cx = Math.round(wantYaw / degPerCount);
        long cy = Math.round(wantPitch / degPerCount);
        if (cx == 0 && cy == 0) {
            if (Math.abs(wantYaw) >= Math.abs(wantPitch)) cx = wantYaw >= 0 ? 1 : -1;
            else cy = wantPitch >= 0 ? 1 : -1;
        }
        p.changeLookDirection(cx * g, cy * g);

        float remYaw = MathHelper.wrapDegrees(ty - p.getYaw());
        return MathHelper.hypot(remYaw, tp - p.getPitch());
    }
}
