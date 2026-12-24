package kg.ecla.themis.columns;

/** How one part of a column looks right now. The scenes change these numbers in every frame. */
final class Part {
    static final double BUILT = 1.2; // from this value on every dot is in its place

    double lift; // how high the part hangs above its place
    double turn; // rotation around the axis, in radians
    double visibility = 1;
    double glow; // 1 paints the part with the accent colour
    double build = BUILT; // 0: the dots are scattered in the air

    /**
     * How close one dot is to its place, 0 to 1. Lower dots arrive first.
     *
     * @param level height of the dot in the column, 0 to 1
     */
    double builtShare(double level, double seed) {
        double share = (build - level * 0.5 - seed * 0.18) / 0.42;
        if (share >= 1) {
            return 1;
        }
        return share <= 0 ? 0 : 1 - Math.pow(1 - share, 3);
    }
}
