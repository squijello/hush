package com.squijello.hush;

/** Package installation is distinct from reboot. Neither should undo Pause. */
final class Startup {
    enum Decision { IGNORE, RESUME, RESET }
    static Decision decide(boolean boot, boolean update, boolean enabled, boolean afterBoot) {
        if (!enabled) return Decision.IGNORE;
        if (boot) return afterBoot ? Decision.RESUME : Decision.RESET;
        return update ? Decision.RESUME : Decision.IGNORE;
    }
}
