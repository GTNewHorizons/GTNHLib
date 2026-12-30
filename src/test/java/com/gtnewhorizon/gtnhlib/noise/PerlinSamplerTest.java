package com.gtnewhorizon.gtnhlib.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

class PerlinSamplerTest {

    private static final long[] SEEDS = { 100, 1, 12345 };

    @Test
    void noise3dHasNoSeams() {
        for (long seed : SEEDS) {
            PerlinSampler noise = new PerlinSampler(seed);
            Random rand = new Random(0);
            for (double seam : new double[] { -256, 0, 256, 512 }) {
                for (int i = 0; i < 1000; i++) {
                    double a = rand.nextDouble() * 256;
                    double b = rand.nextDouble() * 256;
                    double before = seam - 1e-7;
                    double after = seam + 1e-7;
                    assertEquals(noise.sample(before, a, b), noise.sample(after, a, b), 1e-5, "x = " + seam);
                    assertEquals(noise.sample(a, before, b), noise.sample(a, after, b), 1e-5, "y = " + seam);
                    assertEquals(noise.sample(a, b, before), noise.sample(a, b, after), 1e-5, "z = " + seam);
                }
            }
        }
    }

    @Test
    void noise3dIsCenteredAndDoesNotRepeat() {
        for (long seed : SEEDS) {
            PerlinSampler noise = new PerlinSampler(seed);
            Random rand = new Random(0);
            int samples = 200_000;
            double sum = 0;
            double squares = 0;
            double products = 0;
            for (int i = 0; i < samples; i++) {
                double x = rand.nextDouble() * 256;
                double y = rand.nextDouble() * 256;
                double z = rand.nextDouble() * 256;
                double value = noise.sample(x, y, z);
                sum += value;
                squares += value * value;
                products += value * noise.sample(x + 1, y - 1, z);
            }
            assertEquals(0, sum / samples, 0.01, "average");
            // A badly shuffled table gives nearly the same noise one block further along the diagonal
            assertEquals(0, products / squares, 0.1, "similarity to the diagonal neighbour");
        }
    }

    /** The values from before the 3D table was fixed */
    @Test
    void noise2dIsUnchanged() {
        PerlinSampler noise = new PerlinSampler(100);
        assertEquals(-0.1483914516866207, noise.sample(0.5, 0.5));
        assertEquals(0.2874464055645421, noise.sample(12.3, -45.6));
        assertEquals(-0.09842388415279035, noise.sample(-1000.25, 777.7));

        noise = new PerlinSampler(12345);
        assertEquals(-0.02141513302922249, noise.sample(0.5, 0.5));
        assertEquals(-0.1586980419964834, noise.sample(12.3, -45.6));
        assertEquals(-0.3927657884359793, noise.sample(-1000.25, 777.7));

        noise = new PerlinSampler(-987654321);
        assertEquals(0.5779560497030616, noise.sample(0.5, 0.5));
        assertEquals(-0.2396008942534552, noise.sample(12.3, -45.6));
        assertEquals(-0.17971593101949268, noise.sample(-1000.25, 777.7));
    }
}
