package pl.anarchyauto;

import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EmptyBlockView;

import java.util.Set;
import java.util.function.ToIntFunction;

final class Util {
    private Util() {}

    static final Set<Item> BAD_FOOD = Set.of(
            Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO, Items.PUFFERFISH,
            Items.CHICKEN, Items.CHORUS_FRUIT, Items.SUSPICIOUS_STEW);

    static boolean isFood(ItemStack s) {
        if (s.isEmpty() || !s.contains(DataComponentTypes.FOOD)) return false;
        Item i = s.getItem();
        if (BAD_FOOD.contains(i)) return false;
        if (!Config.I.allowGapples && (i == Items.GOLDEN_APPLE || i == Items.ENCHANTED_GOLDEN_APPLE)) return false;
        return true;
    }

    static float foodScore(ItemStack s) {
        FoodComponent f = s.get(DataComponentTypes.FOOD);
        return f == null ? -1 : f.nutrition() + f.saturation();
    }

    /** >0 = nadaje się do zakrycia dziury. Obsydian > cobble > reszta. */
    static int placeScore(ItemStack s) {
        if (s.isEmpty() || !(s.getItem() instanceof BlockItem bi)) return -1;
        Block b = bi.getBlock();
        if (b instanceof FallingBlock || b instanceof BlockWithEntity || b instanceof TntBlock) return -1;
        if (!b.getDefaultState().isFullCube(EmptyBlockView.INSTANCE, BlockPos.ORIGIN)) return -1;
        if (b == Blocks.OBSIDIAN) return 3;
        if (b == Blocks.COBBLESTONE || b == Blocks.COBBLED_DEEPSLATE) return 2;
        return 1;
    }

    /** Wybiera najlepszy przedmiot (score > 0) na hotbarze, a jak go nie ma - ściąga z EQ do wybranego slotu. */
    static boolean equipBest(MinecraftClient mc, ToIntFunction<ItemStack> score) {
        ClientPlayerEntity p = mc.player;
        PlayerInventory inv = p.getInventory();
        int best = -1, bs = 0;
        for (int i = 0; i < 9; i++) {
            int sc = score.applyAsInt(inv.getStack(i));
            if (sc > bs) { bs = sc; best = i; }
        }
        if (best >= 0) {
            inv.selectedSlot = best;
            return true;
        }
        for (int i = 9; i < 36; i++) {
            if (score.applyAsInt(inv.getStack(i)) > 0) {
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, i, inv.selectedSlot, SlotActionType.SWAP, p);
                return score.applyAsInt(inv.getStack(inv.selectedSlot)) > 0;
            }
        }
        return false;
    }

    static boolean hasPlaceBlock(ClientPlayerEntity p) {
        for (int i = 0; i < 36; i++) if (placeScore(p.getInventory().getStack(i)) > 0) return true;
        return false;
    }

    static void lookAt(ClientPlayerEntity p, Vec3d t) {
        Vec3d e = p.getEyePos();
        double dx = t.x - e.x, dy = t.y - e.y, dz = t.z - e.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        p.setYaw((float) (MathHelper.atan2(dz, dx) * 57.29577951308232 - 90.0));
        p.setPitch((float) -(MathHelper.atan2(dy, h) * 57.29577951308232));
    }
}
