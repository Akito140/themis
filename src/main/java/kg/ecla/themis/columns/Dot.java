package kg.ecla.themis.columns;

/**
 * One dot on the surface of a shape.
 *
 * @param x     position; the unit of length is the radius of a column at the bottom
 * @param nx    normal: the direction the surface looks at this point
 * @param part  which part of the column the dot belongs to: 0 is the base, then the drums, then the capital
 * @param shade 1 in the open, less inside a flute, where less light comes in
 * @param seed  a random number from 0 to 1, so that dots do not all move together
 */
record Dot(double x, double y, double z, double nx, double ny, double nz, int part, double shade, double seed) {
}
