package taiga;

import java.util.function.BiPredicate;

/** Template-local coordinates. Positive Z points out through the entrance. */
final class Patrol {
    record Offset(int x, int z) {
        Offset rotate(int direction) {
            return switch (direction) {
                case 1 -> new Offset(-z, x);
                case 2 -> new Offset(-x, -z);
                case 3 -> new Offset(z, -x);
                default -> this;
            };
        }
    }

    private static final Offset[] MINE = {
        new Offset(0,4), new Offset(0,10), new Offset(0,15),
        new Offset(0,19), new Offset(0,10), new Offset(0,4)
    };
    private static final Offset[] STOCKADE = {
        new Offset(0,8), new Offset(0,16), new Offset(12,18),
        new Offset(20,8), new Offset(15,0), new Offset(9,0)
    };

    // Both sentries stand one block to either side of the centre line.
    static int facing(boolean mine, BiPredicate<Integer,Integer> marker) {
        for (int q = 0; q < 4; q++) {
            for (int side : new int[]{-1,1}) {
                Offset p = new Offset(side, mine ? 10 : -6).rotate(q);
                if (marker.test(p.x, p.z)) return q;
            }
        }
        return -1;
    }

    static Offset destination(boolean mine, int direction, int phase) {
        if (phase >= 6 || phase < 0 || direction < 0 || direction > 3) return new Offset(0,0);
        return (mine ? MINE : STOCKADE)[phase].rotate(direction);
    }
}
