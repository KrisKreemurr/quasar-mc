package io.github.kriskreemurr.quasarmc.unbound.twohand.client;

import net.minecraft.client.model.HumanoidModel;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/**
 * Carrying a block with both hands (third person): both arms forward and a little inward, locked (walking doesn't
 * swing them). Two-handed, so it also poses the offhand arm. Added to {@code HumanoidModel.ArmPose} through NeoForge's
 * enum extension (META-INF/enumextensions.json). Client only.
 */
public final class TwoHandArmPose {
    /** arms forward, radians (about 54 degrees down from straight ahead) */
    static final float FORWARD = -0.95f;
    /** arms turned in toward the block, radians */
    static final float INWARD = 0.2f;

    public static final EnumProxy<HumanoidModel.ArmPose> HOLD = new EnumProxy<>(HumanoidModel.ArmPose.class,
        true, true, (IArmPoseTransformer) (model, state, arm) -> {
            // both arms at once (the offhand arm is not posed on its own for a two-handed pose)
            model.rightArm.xRot = FORWARD;
            model.rightArm.yRot = -INWARD;
            model.rightArm.zRot = 0f;
            model.leftArm.xRot = FORWARD;
            model.leftArm.yRot = INWARD;
            model.leftArm.zRot = 0f;
        });

    private TwoHandArmPose() {}
}
