package kg.ecla.themis.columns;

/** Perspective: finds where a point of the scene is on the picture. Far things look smaller. */
final class Camera {
    private final double eyeY;
    private final double distance;
    private double unit; // pixels in one unit of length at the distance of the columns
    private double centerX;
    private double centerY;

    // The eye and three directions of the camera: right, up and back (from the target to the eye)
    double x;
    double y;
    double z;
    private double rightX;
    private double rightZ;
    private double upX;
    private double upY;
    private double upZ;
    private double backX;
    private double backY;
    private double backZ;

    // The answer of project()
    double screenX;
    double screenY;
    double depth;

    Camera(double eyeY, double distance) {
        this.eyeY = eyeY;
        this.distance = distance;
        moveTo(0, 0);
    }

    /** The point (0, 0, 0) of the scene will be at (baseX, baseY) of the picture. */
    void setFrame(double unit, double baseX, double baseY) {
        this.unit = unit;
        centerX = baseX;
        centerY = baseY - eyeY * unit;
    }

    /** Moves the eye to the side and up. It still looks at the same point of the scene. */
    void moveTo(double sideways, double upwards) {
        x = sideways;
        y = eyeY + upwards;
        z = Math.sqrt(distance * distance - sideways * sideways);
        double length = Math.sqrt(x * x + upwards * upwards + z * z);
        backX = x / length;
        backY = upwards / length;
        backZ = z / length;
        // right and up are at 90 degrees to back and to each other (cross products)
        double flat = Math.hypot(backX, backZ);
        rightX = backZ / flat;
        rightZ = -backX / flat;
        upX = backY * rightZ;
        upY = backZ * rightX - backX * rightZ;
        upZ = -backY * rightX;
    }

    void project(double px, double py, double pz) {
        double dx = px - x;
        double dy = py - y;
        double dz = pz - z;
        depth = -(dx * backX + dy * backY + dz * backZ);
        double zoom = pixelsPerUnit();
        screenX = centerX + (dx * rightX + dz * rightZ) * zoom;
        screenY = centerY - (dx * upX + dy * upY + dz * upZ) * zoom;
    }

    /** Pixels in one unit of length at the point that was projected last. */
    double pixelsPerUnit() {
        return unit * distance / depth;
    }

    double distance() {
        return distance;
    }

    /** The way back: from the picture to the plane where the columns stand. */
    double sceneX(double pictureX) {
        return (pictureX - centerX) / unit;
    }

    double sceneY(double pictureY) {
        return (centerY - pictureY) / unit + eyeY;
    }
}
