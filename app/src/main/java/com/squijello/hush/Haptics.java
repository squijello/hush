package com.squijello.hush;

/** One pulse on release, two distinct pulses on activation. */
final class Haptics {
    static long[] timings(boolean active) {
        return active?new long[]{0,38,75,38}:new long[]{0,22};
    }

    static int[] amplitudes(boolean active,int strength) {
        int amplitude=strength==0?0:strength==1?95:210;
        return active?new int[]{0,amplitude,0,amplitude}:new int[]{0,amplitude};
    }
}
