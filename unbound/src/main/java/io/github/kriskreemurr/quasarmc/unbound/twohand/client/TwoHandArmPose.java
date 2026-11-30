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
    /** arms forward, radians (about 63 degrees up from hanging) */
    static final float FORWARD = -1.1f;
    /**
     * arms turned toward the block, radians. Negative = spread outward: the block is nearly shoulder-wide, so the
     * hands go around it and grip its sides (about 13 degrees out puts them just outside its 6 px half-width at 0.75).
     */
    static final float INWARD = -0.23f;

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
