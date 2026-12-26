package fClient.flamr.fr.am;

import java.util.HashMap;
import java.util.Map;

final class Anim {
    private final Map<Object, Float> values = new HashMap<>();
    private long last = System.nanoTime();
    private float dt;

    void frame() {
        long now = System.nanoTime();
        dt = Math.min(0.05f, (now - last) / 1_000_000_000f);
        last = now;
    }

    float to(Object key, float start, float target, float speed) {
        float v = values.getOrDefault(key, start);
        v += (target - v) * (float) (1 - Math.exp(-dt * speed));
        if (Math.abs(target - v) < 0.002f) v = target;
        values.put(key, v);
        return v;
    }

    static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = a >>> shift & 255, to = b >>> shift & 255;
            out |= Math.round(from + (to - from) * t) << shift;
        }
        return out;
    }
}
