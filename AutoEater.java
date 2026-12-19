package pl.anarchyauto;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;

final class AutoEater {
    private boolean eating;
    private Hand hand = Hand.MAIN_HAND;
    private int prevSlot = -1, swapInv = -1, swapHot = -1, ticks;

    boolean isEating() { return eating; }

    void reset() {
        eating = false;
        prevSlot = swapInv = swapHot = -1;
    }

    void tick(MinecraftClient mc, boolean blocked) {
        ClientPlayerEntity p = mc.player;
        Config c = Config.I;

        if (!c.autoEat || blocked || !p.isAlive() || p.isCreative() || p.isSpectator()) {
            if (eating) stop(mc);
            return;
        }

        int hunger = p.getHungerManager().getFoodLevel();
        int until = Math.min(20, Math.max(c.eatUntil, c.eatStart + 1));

        if (!eating) {
            if (mc.currentScreen != null || p.isUsingItem()) return;
            if (hunger > c.eatStart || hunger >= 20) return;
            if (!prepare(mc)) return;
            eating = true;
            ticks = 0;
        }

        if (mc.currentScreen != null || ++ticks > 800 || hunger >= until) {
            stop(mc);
            return;
        }

        // Trzymamy klawisz użycia TYLKO gdy faktycznie coś jemy - dzięki temu gra nigdy
        // nie "kliknie" prawym przyciskiem blokiem z głównej ręki (np. przy jedzeniu z offhand).
        if (p.isUsingItem()) {
            mc.options.useKey.setPressed(true);
            return;
        }
        mc.options.useKey.setPressed(false);
        if (!Util.isFood(p.getStackInHand(hand)) && !prepare(mc)) {
            stop(mc);
            return;
        }
        mc.interactionManager.interactItem(p, hand);
        if (p.isUsingItem()) mc.options.useKey.setPressed(true);
    }

    /** Wybiera rękę / slot z jedzeniem. Offhand (np. totem) nigdy nie jest ruszany. */
    private boolean prepare(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        PlayerInventory inv = p.getInventory();
        Config c = Config.I;

        restoreSwap(mc);

        if (c.useOffhand && Util.isFood(p.getOffHandStack())) {
            hand = Hand.OFF_HAND;
            return true;
        }

        int best = -1;
        float bs = -1;
        for (int i = 0; i < 9; i++) {
            if (Util.isFood(inv.getStack(i)) && Util.foodScore(inv.getStack(i)) > bs) {
                bs = Util.foodScore(inv.getStack(i));
                best = i;
            }
        }
        if (best >= 0) {
            if (prevSlot == -1) prevSlot = inv.selectedSlot;
            inv.selectedSlot = best;
            hand = Hand.MAIN_HAND;
            return true;
        }

        if (!c.takeFromInventory) return false;
        int bi = -1;
        bs = -1;
        for (int i = 9; i < 36; i++) {
            if (Util.isFood(inv.getStack(i)) && Util.foodScore(inv.getStack(i)) > bs) {
                bs = Util.foodScore(inv.getStack(i));
                bi = i;
            }
        }
        if (bi < 0) return false;

        if (prevSlot == -1) prevSlot = inv.selectedSlot;
        mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, bi, inv.selectedSlot, SlotActionType.SWAP, p);
        swapInv = bi;
        swapHot = inv.selectedSlot;
        hand = Hand.MAIN_HAND;
        return Util.isFood(p.getMainHandStack());
    }

    private void restoreSwap(MinecraftClient mc) {
        if (swapInv >= 0) {
            ClientPlayerEntity p = mc.player;
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, swapInv, swapHot, SlotActionType.SWAP, p);
            swapInv = swapHot = -1;
        }
    }

    private void stop(MinecraftClient mc) {
        restoreSwap(mc);
        if (prevSlot >= 0) {
            mc.player.getInventory().selectedSlot = prevSlot;
            prevSlot = -1;
        }
        eating = false;
        KeyBinding.updatePressedStates();
    }
}
