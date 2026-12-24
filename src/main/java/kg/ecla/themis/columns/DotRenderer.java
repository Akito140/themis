package kg.ecla.themis.columns;

import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.List;
import javafx.scene.image.Image;
import javafx.scene.image.PixelBuffer;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

/**
 * Draws dots into an array of pixels. JavaFX has no WebGL, so what the graphics card did in the web project
 * is done here in plain Java. The size of a dot depends on the light: large in the light, small in the shadow.
 */
final class DotRenderer {
    private static final int CELL = 4; // one cell of the depth map covers 4x4 pixels
    private static final double DEPTH_GAP = 0.45; // a dot is hidden if something is closer by at least this much

    private final Palette palette;
    private int width;
    private int height;
    private double pixelScale = 1; // 1.5 on a screen with 150% scaling
    private double edgeFade; // dots dissolve this close to the left and right edge, in pixels
    private int[] pixels = new int[0];
    private PixelBuffer<IntBuffer> buffer;
    private WritableImage image;

    // Depth map: how far the closest surface is in every cell of the picture
    private float[] depths = new float[0];
    private int cellsInRow;

    private Camera camera;
    private Lamp lamp;
    private double time;

    // The dot we are working on now: its place in the scene, its normal and how much of it is built
    private double x;
    private double y;
    private double z;
    private double nx;
    private double nz;
    private double built;

    DotRenderer(Palette palette) {
        this.palette = palette;
    }

    void setEdgeFade(double edgeFade) {
        this.edgeFade = edgeFade;
    }

    void resize(int newWidth, int newHeight, double newPixelScale) {
        width = newWidth;
        height = newHeight;
        pixelScale = newPixelScale;
        pixels = new int[width * height];
        buffer = new PixelBuffer<>(width, height, IntBuffer.wrap(pixels), PixelFormat.getIntArgbPreInstance());
        image = new WritableImage(buffer);
        cellsInRow = width / CELL + 1;
        depths = new float[cellsInRow * (height / CELL + 1)];
    }

    Image image() {
        return image;
    }

    /** Two passes: first we find what is in front, then we draw the dots that nothing hides. */
    void draw(List<Figure> figures, Camera newCamera, Lamp newLamp, double newTime) {
        camera = newCamera;
        lamp = newLamp;
        time = newTime;
        Arrays.fill(pixels, 0);
        Arrays.fill(depths, Float.MAX_VALUE);
        for (Figure figure : figures) {
            if (figure.shape.kind() == DotShape.Kind.COLUMN) {
                figure.shape.dots().forEach(dot -> cover(figure, dot));
                figure.shape.covers().forEach(dot -> cover(figure, dot));
            }
        }
        for (Figure figure : figures) {
            figure.shape.dots().forEach(dot -> drawDot(figure, dot));
        }
        buffer.updateBuffer(changed -> null); // null means the whole picture changed
    }

    /** First pass: a dot writes its distance into the cells around it. */
    private void cover(Figure figure, Dot dot) {
        Part part = figure.parts[dot.part()];
        if (part.build < Part.BUILT || part.visibility < 0.01) {
            return; // a part that is still flying hides nothing
        }
        place(figure, part, dot);
        if (facing(dot) <= 0) {
            return;
        }
        camera.project(x, y, z);
        double half = figure.shape.step() * figure.scale * camera.pixelsPerUnit() * 0.7;
        int left = Math.max(0, (int) (camera.screenX - half) / CELL);
        int right = Math.min(width - 1, (int) (camera.screenX + half)) / CELL;
        int top = Math.max(0, (int) (camera.screenY - half) / CELL);
        int bottom = Math.min(height - 1, (int) (camera.screenY + half)) / CELL;
        for (int row = top; row <= bottom; row++) {
            for (int column = left; column <= right; column++) {
                int cell = row * cellsInRow + column;
                depths[cell] = Math.min(depths[cell], (float) camera.depth);
            }
        }
    }

    /** Second pass. */
    private void drawDot(Figure figure, Dot dot) {
        Part part = figure.parts[dot.part()];
        DotShape.Kind kind = figure.shape.kind();
        place(figure, part, dot);
        double visibility = part.visibility * built;
        boolean backSide = kind == DotShape.Kind.COLUMN && built == 1 && facing(dot) < 0.04;
        if (visibility < 0.01 || backSide) {
            return;
        }
        camera.project(x, y, z);
        if (isHidden()) {
            return;
        }
        double light = kind == DotShape.Kind.DUST ? 0.3 + 0.5 * dot.seed() : lightOn(dot);
        double ink = palette.drawsShadow ? 1 - light * 0.82 : light;
        double size = figure.shape.step() * figure.dotSize * figure.scale * camera.pixelsPerUnit() * (0.3 + 0.62 * ink);
        double opacity = visibility * airAt(camera.depth) * edgeAt(camera.screenX);
        if (kind == DotShape.Kind.DUST) {
            opacity *= 0.55;
        } else if (kind == DotShape.Kind.FLOOR) {
            opacity *= dot.shade();
        }
        double smallest = 1.1 * pixelScale;
        if (size < smallest) { // too small to see: draw it larger but paler
            opacity *= size / smallest;
            size = smallest;
        }
        fillSquare(camera.screenX, camera.screenY, size, palette.color(ink, part.glow), opacity);
    }

    /** Moves a dot from its shape to its place in the scene. */
    private void place(Figure figure, Part part, Dot dot) {
        built = 1;
        double px = dot.x();
        double py = dot.y();
        double pz = dot.z();
        double angle = part.turn;
        if (figure.shape.kind() == DotShape.Kind.DUST) { // dust slowly goes up and starts again from the floor
            py = (py + time * (0.12 + dot.seed() * 0.25)) % figure.shape.height();
            px += Math.sin(time * 0.3 + dot.seed() * 40) * 0.3;
        } else if (part.build < Part.BUILT) { // the dot flies between its place and a random point around
            built = part.builtShare(py / figure.shape.height(), dot.seed());
            double away = 1 - built;
            px += (noise(dot.seed()) - 0.5) * 11 * away;
            py += ((noise(dot.seed() + 1.7) - 0.5) * 5 - 2.5) * away;
            pz += (noise(dot.seed() + 3.1) - 0.5) * 9 * away;
            angle += away * 1.6;
        }
        double cos = angle == 0 ? 1 : Math.cos(angle);
        double sin = angle == 0 ? 0 : Math.sin(angle);
        x = (px * cos - pz * sin) * figure.scale + figure.x;
        y = (py + part.lift) * figure.scale;
        z = (px * sin + pz * cos) * figure.scale + figure.z;
        nx = dot.nx() * cos - dot.nz() * sin;
        nz = dot.nx() * sin + dot.nz() * cos;
    }

    /** More than 0 if the surface looks at the camera (cosine of the angle between them). */
    private double facing(Dot dot) {
        return cosine(dot, camera.x - x, camera.y - y, camera.z - z);
    }

    /** Light of the lamp: the more directly the surface looks at the lamp, the brighter. It breathes slowly. */
    private double lightOn(Dot dot) {
        double direct = Math.max(0, cosine(dot, lamp.x - x, lamp.y - y, lamp.z - z));
        double light = Math.min(1, direct * dot.shade() * 1.08 + 0.05);
        return light * (0.94 + 0.06 * Math.sin(time * 0.8 - y * 0.9 + dot.seed() * 1.5));
    }

    /** Cosine of the angle between the normal of the dot and a direction. */
    private double cosine(Dot dot, double dx, double dy, double dz) {
        return (nx * dx + dot.ny() * dy + nz * dz) / Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private boolean isHidden() {
        int column = (int) camera.screenX / CELL;
        int row = (int) camera.screenY / CELL;
        if (camera.screenX < 0 || camera.screenX >= width || camera.screenY < 0 || camera.screenY >= height) {
            return true;
        }
        return camera.depth > depths[row * cellsInRow + column] + DEPTH_GAP;
    }

    /** Far dots dissolve in the air: 1 near the columns, 0 far behind them. */
    private double airAt(double depth) {
        double far = (depth - camera.distance() - 3) / 19;
        return 1 - Math.clamp(far, 0, 1);
    }

    private double edgeAt(double screenX) {
        if (edgeFade == 0) {
            return 1;
        }
        return Math.clamp(Math.min(screenX, width - screenX) / (edgeFade * pixelScale), 0, 1);
    }

    /** A number from 0 to 1 that looks random but is always the same for the same dot. */
    private static double noise(double seed) {
        double value = Math.sin(seed * 127.1) * 43758.5453;
        return value - Math.floor(value);
    }

    /** A square with smooth edges: a pixel that is covered by a half gets half of the colour. */
    private void fillSquare(double centerX, double centerY, double size, int color, double opacity) {
        double left = centerX - size / 2;
        double right = centerX + size / 2;
        double top = centerY - size / 2;
        double bottom = centerY + size / 2;
        int lastX = Math.min(width - 1, (int) right);
        int lastY = Math.min(height - 1, (int) bottom);
        for (int py = Math.max(0, (int) top); py <= lastY; py++) {
            double rowShare = Math.min(py + 1, bottom) - Math.max(py, top);
            for (int px = Math.max(0, (int) left); px <= lastX; px++) {
                double share = rowShare * (Math.min(px + 1, right) - Math.max(px, left));
                blend(py * width + px, color, (int) (share * opacity * 256));
            }
        }
    }

    /** Puts a colour over the old one. weight 256 replaces it, 128 mixes them half and half. */
    private void blend(int index, int color, int weight) {
        int old = pixels[index];
        int keep = 256 - weight;
        int alpha = (255 * weight + (old >>> 24) * keep) >> 8;
        int red = ((color >> 16 & 0xff) * weight + (old >> 16 & 0xff) * keep) >> 8;
        int green = ((color >> 8 & 0xff) * weight + (old >> 8 & 0xff) * keep) >> 8;
        int blue = ((color & 0xff) * weight + (old & 0xff) * keep) >> 8;
        pixels[index] = alpha << 24 | red << 16 | green << 8 | blue;
    }
}
