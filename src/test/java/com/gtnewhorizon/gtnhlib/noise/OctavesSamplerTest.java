package com.gtnewhorizon.gtnhlib.noise;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

class OctavesSamplerTest {

    /** Simplex noise is 0 at the corners of its grid, so layers that line up are all 0 at (0, 0) */
    @Test
    void simplexLayersDoNotLineUp() {
        for (long seed = 0; seed < 20; seed++) {
            OctavesSampler noise = new OctavesSampler(new Random(seed), 4);
            assertNotEquals(0, noise.sample(0, 0), 1e-6, "2D, seed " + seed);
            assertNotEquals(0, noise.sample(0, 0, 0), 1e-6, "3D, seed " + seed);
        }
    }
}
