package io.github.kriskreemurr.quasarmc.unbound.twohand.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.kriskreemurr.quasarmc.unbound.twohand.TwoHanded;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Drawing two-handed blocks: a bigger block held in front with both hands, the offhand item put away (the shield stays
 * on the arm in third person). The numbers below are the ones to tune by eye.
 */
public final class TwoHandedClient {
    private TwoHandedClient() {}

    // ---- first person (view space: x right, y up, -z forward) ----
    /** where the hands and block sit, locked in place (not following your pitch like a map does) */
    static final float FP_Y = -0.46f, FP_Z = -0.72f;
    /** the hands' tilt (a two-handed map's tilt when looking straight ahead) */
    static final float FP_HANDS_TILT = -85f;
    /** block centre relative to that spot */
    static final float FP_BLOCK_Y = 0.06f, FP_BLOCK_Z = -0.16f;
    /** block size (vanilla's first-person block is 0.4) and turn so you see two faces */
    static final float FP_BLOCK_SCALE = 0.5f, FP_BLOCK_YAW = 25f;

    // ---- third person (model space, pixels / 16: y down, -z forward, relative to the body) ----
    // Lethal Company style hip carry (user, 2026-11-30): 0.75 of a block (12 px) low on the main-hand side, in front
    // of the hip; only a corner of your own view when you look down (first-person body mods), face stays visible.
    // X is toward the main-hand side (mirrored for left-handed).
    static final float TP_BLOCK_X = 5f / 16f, TP_BLOCK_Y = 10f / 16f, TP_BLOCK_Z = -8f / 16f; // back face flush with the chest (z -2), was 1 px inside
    static final float TP_BLOCK_SCALE = 0.75f;

    public static float fpY() { return FP_Y; }
    public static float fpZ() { return FP_Z; }
    public static float fpHandsTilt() { return FP_HANDS_TILT; }

    /** set while extracting the local player's first-person hands; read by the hand renderer the same frame */
    public static boolean firstPerson;

    /** first-person extraction: decide, and give the block the plain (untransformed) model */
    public static void firstPersonExtract(Player player, ItemStack mainHand, ItemStackRenderState mainState) {
        firstPerson = TwoHanded.blocksOffhand(player, mainHand);
        if (!firstPerson) return;
        mainState.clear();
        Minecraft.getInstance().getItemModelResolver()
            .updateForTopItem(mainState, mainHand, ItemDisplayContext.NONE, player.level(), player, player.getId() + 31);
    }

    /** the block, after the hands were drawn at the hold spot (see the renderer mixin) */
    public static void firstPersonBlock(PoseStack ps, SubmitNodeCollector out, int light, ItemStackRenderState block) {
        ps.translate(0f, FP_BLOCK_Y, FP_BLOCK_Z);
        ps.rotateDegrees(Axis.YP, FP_BLOCK_YAW);
        ps.scale(FP_BLOCK_SCALE, FP_BLOCK_SCALE, FP_BLOCK_SCALE);
        block.submit(ps, out, light, OverlayTexture.NO_OVERLAY, 0);
    }

    /** the attack swing for both hands together (like a two-handed map), plus the swap dip */
    public static void firstPersonSwing(PoseStack ps, float attack, float inverseArmHeight) {
        float sqrt = Mth.sqrt(attack);
        float ySwing = -0.2f * Mth.sin(attack * (float) Math.PI);
        float zSwing = -0.4f * Mth.sin(sqrt * (float) Math.PI);
        ps.translate(0f, -ySwing / 2f + inverseArmHeight * -0.6f, zSwing);
    }

    /** third-person extraction: pose both arms, put the offhand away, plain model for the block */
    public static void thirdPersonExtract(Avatar avatar, AvatarRenderState state) {
        if (!(avatar instanceof Player player) || !TwoHanded.blocksOffhand(player)) return;
        var pose = TwoHandArmPose.HOLD.getValue();
        state.rightArmPose = pose;
        state.leftArmPose = pose;
        boolean mainRight = state.mainArm == HumanoidArm.RIGHT;
        ItemStackRenderState mainState = mainRight ? state.rightHandItemState : state.leftHandItemState;
        ItemStackRenderState offState = mainRight ? state.leftHandItemState : state.rightHandItemState;
        if (!TwoHanded.shield(player.getOffhandItem())) {
            offState.clear();
            if (mainRight) state.leftHandItemStack = ItemStack.EMPTY;
            else state.rightHandItemStack = ItemStack.EMPTY;
        }
        mainState.clear();
        Minecraft.getInstance().getItemModelResolver()
            .updateForLiving(mainState, player.getMainHandItem(), ItemDisplayContext.NONE, player);
    }

    /** this arm's item is the carried block (drawn in front of the body, not in the hand) */
    public static boolean carriedBlock(AvatarRenderState state, HumanoidArm arm) {
        return arm == state.mainArm && state.getArmPose(arm) == TwoHandArmPose.HOLD.getValue();
    }

    /** the carried block in front of the chest, following the body (crouching, swing turn) */
    public static void thirdPersonBlock(HumanoidModel<?> model, AvatarRenderState state, ItemStackRenderState block,
            PoseStack ps, SubmitNodeCollector out, int light) {
        ps.pushPose();
        model.root().translateAndRotate(ps);
        model.body.translateAndRotate(ps);
        // model space: the right arm is on -x
        ps.translate(state.mainArm == HumanoidArm.RIGHT ? -TP_BLOCK_X : TP_BLOCK_X, TP_BLOCK_Y, TP_BLOCK_Z);
        // model space is upside down and mirrored; flip back so the block sits the right way up
        ps.scale(-TP_BLOCK_SCALE, -TP_BLOCK_SCALE, TP_BLOCK_SCALE);
        block.submit(ps, out, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        ps.popPose();
    }
}
