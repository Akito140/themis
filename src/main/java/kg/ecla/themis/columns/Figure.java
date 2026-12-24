package kg.ecla.themis.columns;

/** A shape that stands at some place of a scene. One shape can be used for several figures. */
final class Figure {
    final DotShape shape;
    final double x;
    final double z;
    final double scale;
    final Part[] parts;
    double dotSize = 1;

    Figure(DotShape shape, double x, double z, double scale) {
        this.shape = shape;
        this.x = x;
        this.z = z;
        this.scale = scale;
        parts = new Part[shape instanceof ColumnShape column ? column.partCount() : 1];
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new Part();
        }
    }

    void setBuild(double build) {
        for (Part part : parts) {
            part.build = build;
        }
    }
}
