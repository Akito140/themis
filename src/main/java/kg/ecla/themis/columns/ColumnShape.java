package kg.ecla.themis.columns;

/**
 * An Ionic column made of dots: a base, a shaft of several drums with flutes, and a capital with two scrolls.
 *
 * Credit: this is a Java port of src/columns/shapes.js from our team web project "Software Engineering",
 * where my teammate ummsssadi-lang first committed it. New here: any number of drums.
 */
final class ColumnShape extends DotShape {
    static final double BASE_HEIGHT = 0.92;
    static final double CAPITAL_HEIGHT = 1.12;
    static final double HALF_WIDTH = 1.64; // from the axis to the edge of a scroll
    private static final double FULL_TURN = Math.PI * 2;
    private static final double FLUTE_DEPTH = 0.075;
    private static final double JOINT = 0.02; // half of the thin line between two drums

    private final int flutes;
    private final int around; // dots in one ring
    private final double shaft;
    private final int drums;

    ColumnShape(int flutes, int dotsPerFlute, double shaft, int drums) {
        super(Kind.COLUMN, FULL_TURN / (flutes * dotsPerFlute), BASE_HEIGHT + shaft + CAPITAL_HEIGHT);
        this.flutes = flutes;
        this.around = flutes * dotsPerFlute;
        this.shaft = shaft;
        this.drums = drums;
        buildBase();
        for (int drum = 1; drum <= drums; drum++) {
            buildDrum(drum);
        }
        buildCapital();
    }

    /** How many parts the column has: the base, the drums and the capital. */
    int partCount() {
        return drums + 2;
    }

    int capitalPart() {
        return drums + 1;
    }

    double drumHeight() {
        return drums == 0 ? 0 : shaft / drums;
    }

    /** A square plate with two round rings on it. */
    private void buildBase() {
        box(0, 0.15, 1.42, 0.15, 1.42, 0);
        ring(1.18, 0.47, 0.17, 0);
        band(1.18, 0.64, 1.08, 0.66, 0);
        band(1.08, 0.66, 1.06, 0.67, 0);
        ring(1.06, 0.78, 0.11, 0);
        band(1.06, 0.89, 1, BASE_HEIGHT, 0);
    }

    private void buildDrum(int drum) {
        double bottom = BASE_HEIGHT + drumHeight() * (drum - 1) + JOINT;
        double top = BASE_HEIGHT + drumHeight() * drum - JOINT;
        int rows = Math.max(1, (int) Math.round((top - bottom) / step()));
        for (int row = 0; row < rows; row++) {
            double y = bottom + (row + 0.5) / rows * (top - bottom);
            for (int k = 0; k < around; k++) {
                addFlutedDot(k * step(), y, drum);
            }
        }
        // The flat top of the drum is visible while the next drum hangs above it
        for (double r = radiusAt(top) * 0.96; r > 0.15; r -= step() * 1.5) {
            int count = (int) Math.round(FULL_TURN * r / (step() * 1.5));
            for (int k = 0; k < count; k++) {
                double angle = FULL_TURN * k / count;
                add(Math.cos(angle) * r, top, Math.sin(angle) * r, 0, 1, 0, drum, 0.8);
            }
        }
    }

    /** groove is 0 on the edge between two flutes and 1 at the bottom of a flute. */
    private void addFlutedDot(double angle, double y, int drum) {
        double groove = 0.5 - 0.5 * Math.cos(angle * flutes);
        double r = radiusAt(y) * (1 - FLUTE_DEPTH * groove);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        // The wall of a flute is turned a little to the side, so the normal is tilted too
        double tilt = FLUTE_DEPTH * 0.75 * flutes * Math.sin(angle * flutes);
        double length = Math.hypot(1, tilt);
        add(cos * r, y, sin * r, (cos - sin * tilt) / length, 0.02, (sin + cos * tilt) / length, drum, 1 - 0.6 * groove);
    }

    /** The shaft gets a little thinner to the top. */
    private double radiusAt(double y) {
        return 1 - 0.14 * Math.pow((y - BASE_HEIGHT) / shaft, 1.6);
    }

    /** A thin ring, a bowl, two plates and a scroll on each side. */
    private void buildCapital() {
        int part = capitalPart();
        double y = BASE_HEIGHT + shaft;
        ring(0.88, y + 0.07, 0.07, part);
        band(0.88, y + 0.14, 0.86, y + 0.16, part);
        band(0.86, y + 0.16, 0.98, y + 0.32, part);
        band(0.98, y + 0.32, 1.12, y + 0.46, part);
        band(1.12, y + 0.46, 1.14, y + 0.6, part);
        box(0, y + 0.76, 1.14, 0.15, 0.93, part);
        box(0, y + 1.02, 1.38, 0.1, 1.1, part);
        buildScroll(-1, y + 0.44, part);
        buildScroll(1, y + 0.44, part);
    }

    private void buildScroll(int side, double cy, int part) {
        double cx = side * 1.14;
        double radius = 0.5;
        double front = 0.95;
        for (int face = -1; face <= 1; face += 2) {
            spiral(side, cx, cy, radius, face * front, face, part);
            coverDisc(cx, cy, radius * 0.9, face * (front - 0.05), face, part);
        }
        // The roll between the front and the back spiral, thinner in the middle
        int count = (int) Math.round(FULL_TURN * radius / step());
        for (double z = -front; z <= front; z += step()) {
            double r = radius * (0.72 + 0.28 * Math.pow(z / front, 2));
            for (int k = 0; k < count; k++) {
                double angle = FULL_TURN * k / count;
                add(cx + Math.cos(angle) * r, cy + Math.sin(angle) * r, z, Math.cos(angle), Math.sin(angle), 0, part, 1);
            }
        }
    }

    /** Two rows of dots: the outer row catches the light, the inner row is in the shadow. */
    private void spiral(int side, double cx, double cy, double radius, double z, int face, int part) {
        double end = FULL_TURN * 2.4;
        double turn = 0;
        while (turn < end) {
            double r = radius * Math.pow(0.3, turn / end);
            double angle = Math.PI / 2 - side * turn;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double inner = r - step() * 0.8;
            add(cx + cos * r, cy + sin * r, z, cos * 0.6, sin * 0.6, face * 0.75, part, 1);
            add(cx + cos * inner, cy + sin * inner, z, -cos * 0.4, -sin * 0.4, face * 0.85, part, 0.6);
            turn += step() * 0.9 / r;
        }
        add(cx, cy, z, 0, 0, face, part, 1);
    }

    /** Fills the gaps of a spiral, so the back of the column does not show through it. */
    private void coverDisc(double cx, double cy, double radius, double z, int face, int part) {
        for (double x = -radius; x <= radius; x += step()) {
            for (double y = -radius; y <= radius; y += step()) {
                if (Math.hypot(x, y) <= radius) {
                    addCover(cx + x, cy + y, z, face, part);
                }
            }
        }
    }

    /** A round ring with a half-circle profile. */
    private void ring(double radius, double y, double size, int part) {
        for (int i = 1; i <= 4; i++) {
            double from = (-0.5 + (i - 1) / 4.0) * Math.PI;
            double to = (-0.5 + i / 4.0) * Math.PI;
            band(radius + Math.cos(from) * size, y + Math.sin(from) * size,
                radius + Math.cos(to) * size, y + Math.sin(to) * size, part);
        }
    }

    /** Turns a straight line from (r0, y0) to (r1, y1) around the axis of the column. */
    private void band(double r0, double y0, double r1, double y1, int part) {
        double length = Math.hypot(r1 - r0, y1 - y0);
        double out = (y1 - y0) / length;
        double up = (r0 - r1) / length;
        int rows = Math.max(1, (int) Math.round(length / step()));
        for (int row = 0; row < rows; row++) {
            double t = (row + 0.5) / rows;
            double r = r0 + (r1 - r0) * t;
            for (int k = 0; k < around; k++) {
                double cos = Math.cos(k * step());
                double sin = Math.sin(k * step());
                add(cos * r, y0 + (y1 - y0) * t, sin * r, cos * out, up, sin * out, part, 1);
            }
        }
    }

    /** The six sides of a box. halfX, halfY and halfZ are half of its width, height and depth. */
    private void box(double cx, double cy, double halfX, double halfY, double halfZ, int part) {
        double[] xs = split(halfX);
        double[] ys = split(halfY);
        double[] zs = split(halfZ);
        for (int side = -1; side <= 1; side += 2) {
            for (double y : ys) {
                for (double x : xs) {
                    add(cx + x, cy + y, side * halfZ, 0, 0, side, part, 1);
                }
                for (double z : zs) {
                    add(cx + side * halfX, cy + y, z, side, 0, 0, part, 1);
                }
            }
            for (double x : xs) {
                for (double z : zs) {
                    add(cx + x, cy + side * halfY, z, 0, side, 0, part, 1);
                }
            }
        }
    }

    /** Even positions from -half to half, about one step apart. */
    private double[] split(double half) {
        int count = Math.max(1, (int) Math.round(2 * half / step()));
        double[] places = new double[count];
        for (int i = 0; i < count; i++) {
            places[i] = -half + (i + 0.5) / count * 2 * half;
        }
        return places;
    }
}
