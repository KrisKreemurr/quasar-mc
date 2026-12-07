package io.github.kriskreemurr.quasarmc.unbound.thirst;

/**
 * The local player's thirst as last sent by the server (0..20). Plain field in a common
 * class so the packet handler never touches client-only classes on a dedicated server.
 */
public final class ThirstClientState {
    public static volatile int value = Thirst.MAX;
    /** The current point is at least half drained: the HUD shows a quarter drop less. */
    public static volatile boolean half = false;

    private ThirstClientState() {}
}
