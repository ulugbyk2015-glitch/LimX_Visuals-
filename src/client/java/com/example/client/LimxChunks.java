package com.example.client;

import static com.example.client.ExampleModClient.*;

/** New chunk sections slide into place while vanilla fades them in. */
public final class LimxChunks {
    private static final int[] DEPTH = {16, 32, 64};

    public static int offset(float visibility) {
        if (!on(34) || visibility >= 1f) return 0;
        float rest = 1f - Math.max(0f, visibility);
        int distance = Math.round(DEPTH[set[21]] * rest * rest);
        return set[20] == 0 ? -distance : distance;
    }
}
