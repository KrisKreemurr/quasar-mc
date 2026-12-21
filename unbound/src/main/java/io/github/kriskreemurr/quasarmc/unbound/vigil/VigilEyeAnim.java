package io.github.kriskreemurr.quasarmc.unbound.vigil;

/** Client-side animation state of one Vigil Eye (plain data; the renderer moves it every frame). */
public final class VigilEyeAnim {
    public long lastNanos;
    /** iris offset in eye pixels, eased toward the target */
    public float gazeX, gazeY;
    /** small random flicks added on top of the gaze */
    public float jitterX, jitterY;
    public double nextJitter;
    /** 0 = open as the mood wants, 1 = shut */
    public float lid = 1f;
    /** 0..1, how far the brow sags into the angry arch */
    public float anger;
    public double blinkStart = -10, nextBlink;
    /** portal swirl */
    public double phase;
    public float portalSpeed = 0.6f, portalBright = 0.55f, portalViolet, portalPupil = 0.18f, portalDrift;
    public double time;
    public int lastTarget = -1;
    public int[] cells;
    public double nextSwirl;
    /** client-only swirl texture (VigilPortalTexture), closed when the block entity goes away */
    public AutoCloseable portalTexture;
}
