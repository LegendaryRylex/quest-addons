package dev.rylex.questaddons.net;

import java.util.function.BooleanSupplier;

public final class ServerChannel {
    private static BooleanSupplier probe = () -> true;

    private ServerChannel() {}

    public static void setProbe(BooleanSupplier serverHasQuestAddons) {
        probe = serverHasQuestAddons;
    }

    public static boolean serverHasQuestAddons() {
        return probe.getAsBoolean();
    }
}
