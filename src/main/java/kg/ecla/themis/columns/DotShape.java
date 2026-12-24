package kg.ecla.themis.columns;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Something made of dots: a column, the floor or the dust in the air. */
class DotShape {
    enum Kind { COLUMN, FLOOR, DUST }

    private final Kind kind;
    private final double step;
    private final double height;
    private final List<Dot> dots = new ArrayList<>();
    private final List<Dot> covers = new ArrayList<>();
    private final Random random = new Random(7); // a fixed start gives the same picture every time

    DotShape(Kind kind, double step, double height) {
        this.kind = kind;
        this.step = step;
        this.height = height;
    }

    /** A flat grid of dots. It dissolves at the sides and near the viewer. */
    static DotShape floor(double halfWidth, double back, double front, double gap) {
        DotShape floor = new DotShape(Kind.FLOOR, 0.1, 1);
        for (double x = -halfWidth; x <= halfWidth; x += gap) {
            double side = 1 - Math.pow(Math.abs(x / halfWidth), 3);
            for (double z = back; z <= front; z += gap) {
                floor.add(x, 0, z, 0, 1, 0, 0, side * Math.min(1, (front - z) / 3));
            }
        }
        return floor;
    }

    static DotShape dust(int count, double width, double height, double depth) {
        DotShape dust = new DotShape(Kind.DUST, 0.09, height);
        for (int i = 0; i < count; i++) {
            double x = (dust.random.nextDouble() - 0.5) * width;
            double z = (dust.random.nextDouble() - 0.5) * depth;
            dust.add(x, dust.random.nextDouble() * height, z, 0, 0, 1, 0, 1);
        }
        return dust;
    }

    protected final void add(double x, double y, double z, double nx, double ny, double nz, int part, double shade) {
        dots.add(new Dot(x, y, z, nx, ny, nz, part, shade, random.nextDouble()));
    }

    /** An invisible dot: it is not drawn, but it hides what is behind it. */
    protected final void addCover(double x, double y, double z, double nz, int part) {
        covers.add(new Dot(x, y, z, 0, 0, nz, part, 1, 0));
    }

    Kind kind() {
        return kind;
    }

    /** The distance between neighbour dots. */
    double step() {
        return step;
    }

    double height() {
        return height;
    }

    List<Dot> dots() {
        return dots;
    }

    List<Dot> covers() {
        return covers;
    }
}
