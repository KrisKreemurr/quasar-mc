package io.github.kriskreemurr.quasarmc.unbound.twohand.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/**
 * Carrying a block with both hands (third person), Lethal Company style: the block rides low on the main-hand hip.
 * The main arm reaches down and out to hold it from the outside, the other arm crosses the body to steady its top
 * front. Locked (walking doesn't swing them). Two-handed, so it also poses the offhand arm. Added to
 * {@code HumanoidModel.ArmPose} through NeoForge's enum extension (META-INF/enumextensions.json). Client only.
 *
 * <p>Angles are radians, written for a right-handed player and mirrored for left-handed. yRot sign: for the right arm
 * negative turns it toward the body's centre, for the left arm positive does.
 */
public final class TwoHandArmPose {
    /**
     * main arm: down and out, hand on the block's outer side. MAIN_Z tilts it away from the body (right arm: positive
     * = outward, like vanilla's idle arm sway) so it hugs the outside instead of clipping in (user, 2026-11-30).
     */
    static final float MAIN_X = -0.9f, MAIN_Y = 1.0f, MAIN_Z = 0.3f;
    /** other arm: across the body, hand on the block's top front */
    static final float OFF_X = -1.27f, OFF_Y = 0.68f;

    public static final EnumProxy<HumanoidModel.ArmPose> HOLD = new EnumProxy<>(HumanoidModel.ArmPose.class,
        true, true, (IArmPoseTransformer) (model, state, arm) -> {
            // both arms at once (the offhand arm is not posed on its own for a two-handed pose)
            boolean right = state.mainArm == HumanoidArm.RIGHT;
            float m = right ? 1f : -1f;
            var main = right ? model.rightArm : model.leftArm;
            var off = right ? model.leftArm : model.rightArm;
            main.xRot = MAIN_X;
            main.yRot = MAIN_Y * m;
            main.zRot = MAIN_Z * m;
            off.xRot = OFF_X;
            off.yRot = OFF_Y * m;
            off.zRot = 0f;
        });

    private TwoHandArmPose() {}
}
