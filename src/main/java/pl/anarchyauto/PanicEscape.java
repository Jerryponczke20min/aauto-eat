package pl.anarchyauto;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Niskie HP -> kop 3 bloki w dół -> zakryj się blokiem nad głową -> czekaj na regenerację
 * -> odkop się -> wyjdź pillarem -> spójrz w ustawiony kierunek.
 */
final class PanicEscape {
    enum S { IDLE, DIG, SEAL, HIDE, OPEN, PILLAR }

    S s = S.IDLE;
    private int startY, ticks, cooldown, prevSlot = -1;
    private int sealGhosts;          // ile razy serwer cofnął blok nad głową
    private Vec3d aimPoint;         // losowy punkt na ścianie / podporze, w który "celujemy"
    private int aimedFor, reaction = 3, waitClick;
    private boolean sealFailed;      // serwer nie przyjmuje bloku -> chowamy się bez zakrycia

    boolean busy() {
        return s == S.DIG || s == S.SEAL || s == S.OPEN || s == S.PILLAR;
    }

    void reset() {
        s = S.IDLE;
        ticks = 0;
    }

    /** Krótki opis do HUD, null gdy nic się nie dzieje. */
    String status() {
        return switch (s) {
            case IDLE -> null;
            case DIG -> "Ucieczka: kopię w dół";
            case SEAL -> "Ucieczka: zakrywam się";
            case HIDE -> "Ukryty: regeneruję HP";
            case OPEN -> "Ucieczka: odkopuję się";
            case PILLAR -> "Ucieczka: wychodzę";
        };
    }

    /** @param paused true gdy AutoEat właśnie je - jedzenie ma pierwszeństwo, ucieczka czeka. */
    void tick(MinecraftClient mc, boolean paused) {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        Config c = Config.I;

        if (cooldown > 0) cooldown--;
        if (!c.escapeEnabled || !p.isAlive() || p.isCreative() || p.isSpectator()) {
            if (s != S.IDLE) release(mc);
            s = S.IDLE;
            return;
        }

        if (paused) {
            // nie dotykamy useKey - należy teraz do AutoEat
            mc.options.attackKey.setPressed(false);
            mc.options.jumpKey.setPressed(false);
            return;
        }

        ticks++;
        float hp = p.getHealth();
        BlockPos feet = p.getBlockPos();

        switch (s) {
            case IDLE -> {
                if (cooldown == 0 && hp > 0 && hp <= c.panicHalf && p.isOnGround()
                        && !p.isTouchingWater() && !p.isInLava() && !p.hasVehicle()
                        && mc.currentScreen == null) {
                    if (!Util.hasPlaceBlock(p)) {
                        cooldown = 200;
                        msg(p, "Brak bloku do zakrycia się!");
                        return;
                    }
                    startY = feet.getY();
                    sealGhosts = 0;
                    sealFailed = false;
                    aimPoint = null;
                    aimedFor = 0;
                    prevSlot = p.getInventory().selectedSlot;
                    s = S.DIG;
                    ticks = 0;
                    msg(p, "Niskie HP - kopię w dół!");
                }
            }

            case DIG -> {
                if (ticks > 400 || p.isTouchingWater() || p.isInLava()) { abort(mc, "Przerwano kopanie"); return; }
                if (feet.getY() <= startY - 3) {
                    mc.options.attackKey.setPressed(false);
                    s = S.SEAL;
                    ticks = 0;
                    return;
                }
                BlockPos below = feet.down();
                if (unsafe(w, below)) { abort(mc, "Niebezpiecznie pod nogami (lawa/woda/bedrock)"); return; }
                selectTool(mc, w.getBlockState(below));
                p.setPitch(90f);
                mc.options.attackKey.setPressed(true);
            }

            case SEAL -> {
                mc.options.attackKey.setPressed(false);
                mc.options.jumpKey.setPressed(false);
                mc.options.sneakKey.setPressed(true); // sneak = blok się stawia, nic się nie otwiera
                BlockPos top = feet.up(2);
                if (!w.getBlockState(top).isReplaceable()) {
                    mc.options.useKey.setPressed(false);
                    s = S.HIDE;
                    ticks = 0;
                    return;
                }
                // Poczekaj aż wylądujesz i serwer dogoni Twoją pozycję, inaczej cofa blok.
                if (ticks < 10 || !p.isOnGround()) {
                    mc.options.useKey.setPressed(false);
                    return;
                }
                if (ticks > 120) { abort(mc, "Nie mogę postawić bloku nad głową"); return; }
                if (!Util.equipBest(mc, Util::placeScore)) { abort(mc, "Brak bloku"); return; }

                Direction wall = null;
                BlockPos n = null;
                for (Direction d : Direction.Type.HORIZONTAL) {
                    BlockPos q = top.offset(d);
                    if (w.getBlockState(q).isSolidBlock(w, q)) { wall = d; n = q; break; }
                }
                if (wall == null) { mc.options.useKey.setPressed(false); return; }

                if (aimPoint == null) aimPoint = facePoint(n, wall.getOpposite());
                HumanAim.step(mc, aimPoint);

                boolean aimed = mc.crosshairTarget instanceof BlockHitResult bhr
                        && bhr.getBlockPos().equals(n) && bhr.getSide() == wall.getOpposite();
                if (waitClick > 0) waitClick--;
                aimedFor = aimed ? aimedFor + 1 : 0;

                // klik dopiero po "czasie reakcji" od ustawienia celownika, potem przerwa jak u człowieka
                boolean click = aimed && waitClick == 0 && aimedFor >= reaction;
                mc.options.useKey.setPressed(click);
                if (click) {
                    reaction = HumanAim.rnd(2, 6);
                    waitClick = HumanAim.rnd(8, 14);
                    aimedFor = 0;
                    aimPoint = null; // następne celowanie w inne miejsce ściany
                }
            }

            case HIDE -> {
                mc.options.sneakKey.setPressed(false);
                mc.options.useKey.setPressed(false);
                if (!sealFailed && w.getBlockState(feet.up(2)).isReplaceable()) {
                    // blok zniknął zaraz po postawieniu = serwer go cofnął (ghost block)
                    if (ticks < 60 && ++sealGhosts >= 3) {
                        sealFailed = true;
                        msg(p, "Serwer cofa bloki - chowam się bez zakrycia");
                    } else {
                        s = S.SEAL;
                        ticks = 0;
                        return;
                    }
                }
                float target = Math.min(Math.max(c.resumeHalf, c.panicHalf + 1), p.getMaxHealth() - 0.01f);
                if (hp >= target) {
                    msg(p, "Zregenerowano - wychodzę");
                    s = S.OPEN;
                    ticks = 0;
                }
            }

            case OPEN -> {
                BlockPos top = feet.up(2);
                BlockState st = w.getBlockState(top);
                if (st.getCollisionShape(w, top).isEmpty()) {
                    mc.options.attackKey.setPressed(false);
                    s = S.PILLAR;
                    ticks = 0;
                    aimPoint = null;
                    aimedFor = 0;
                    return;
                }
                if (ticks > 300) { abort(mc, "Nie mogę się odkopać"); return; }
                selectTool(mc, st);
                p.setPitch(-90f);
                mc.options.attackKey.setPressed(true);
            }

            case PILLAR -> {
                if (feet.getY() >= startY && p.isOnGround()) { finish(mc); return; }
                if (ticks > 160) { abort(mc, "Serwer nie przyjmuje bloków - nie mogę wyjść pillarem"); return; }
                if (!Util.equipBest(mc, Util::placeScore)) { abort(mc, "Brak bloków do wyjścia"); return; }
                mc.options.sneakKey.setPressed(false);
                mc.options.jumpKey.setPressed(true);

                BlockPos below = feet.down();
                BlockPos support = below.down();
                // celujemy w losowy punkt wierzchu podpory, kamera schodzi w dół płynnie
                if (aimPoint == null || !aimFor.equals(support)) {
                    aimFor = support;
                    aimPoint = facePoint(support, Direction.UP);
                }
                HumanAim.step(mc, aimPoint);

                boolean aimed = mc.crosshairTarget instanceof BlockHitResult bhr
                        && bhr.getBlockPos().equals(support) && bhr.getSide() == Direction.UP;
                boolean canPlace = w.getBlockState(below).isReplaceable() && !w.getBlockState(support).isReplaceable();
                if (waitClick > 0) waitClick--;
                aimedFor = (aimed && canPlace) ? aimedFor + 1 : 0;

                boolean click = aimed && canPlace && waitClick == 0 && aimedFor >= reaction;
                mc.options.useKey.setPressed(click);
                if (click) {
                    reaction = HumanAim.rnd(1, 3);
                    waitClick = HumanAim.rnd(3, 6);
                    aimedFor = 0;
                    aimPoint = null;
                }
            }
        }
    }

    private BlockPos aimFor = BlockPos.ORIGIN;

    /** Losowy punkt na ścianie bloku (nie zawsze środek), jak przy ręcznym celowaniu. */
    private static Vec3d facePoint(BlockPos b, Direction face) {
        Vec3d c = Vec3d.ofCenter(b).offset(face, 0.5);
        double u = HumanAim.rndF(-0.28f, 0.28f), v = HumanAim.rndF(-0.28f, 0.28f);
        return switch (face.getAxis()) {
            case Y -> c.add(u, 0, v);
            case X -> c.add(0, u, v);
            case Z -> c.add(u, v, 0);
        };
    }

    private boolean unsafe(ClientWorld w, BlockPos below) {
        if (below.getY() <= w.getBottomY() + 4) return true;
        for (int i = 0; i <= 2; i++) {
            BlockPos b = below.down(i);
            if (!w.getFluidState(b).isEmpty()) return true;
            if (w.getBlockState(b).isOf(Blocks.BEDROCK)) return true;
        }
        return false;
    }

    private void selectTool(MinecraftClient mc, BlockState state) {
        var inv = mc.player.getInventory();
        int best = inv.selectedSlot;
        float bs = inv.getStack(best).getMiningSpeedMultiplier(state);
        for (int i = 0; i < 9; i++) {
            ItemStack st = inv.getStack(i);
            float sp = st.getMiningSpeedMultiplier(state);
            if (sp > bs) { bs = sp; best = i; }
        }
        inv.selectedSlot = best;
    }

    private void finish(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        release(mc);
        p.setYaw(Config.I.lookYaw);
        p.setPitch(0f);
        s = S.IDLE;
        cooldown = 100;
        msg(p, "Wyszedłem - patrzę na " + Config.compass(Config.I.lookYaw));
    }

    private void abort(MinecraftClient mc, String why) {
        release(mc);
        s = S.IDLE;
        cooldown = 200;
        msg(mc.player, "Ucieczka przerwana: " + why);
    }

    private void release(MinecraftClient mc) {
        mc.options.attackKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
        mc.options.sneakKey.setPressed(false);
        mc.options.useKey.setPressed(false);
        KeyBinding.updatePressedStates();
        if (prevSlot >= 0) {
            mc.player.getInventory().selectedSlot = prevSlot;
            prevSlot = -1;
        }
    }

    private void msg(ClientPlayerEntity p, String m) {
        p.sendMessage(Text.literal("[AutoEat] " + m), true);
    }
}
