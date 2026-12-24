package kg.ecla.themis.columns;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import kg.ecla.themis.FxThread;
import org.junit.jupiter.api.Test;

class ColumnsTest {
    @Test
    void columnHasBaseDrumsAndCapital() {
        ColumnShape column = new ColumnShape(16, 4, 10, 5);
        assertEquals(7, column.partCount());
        assertEquals(2, column.drumHeight());
        for (int part = 0; part < column.partCount(); part++) {
            int wanted = part;
            assertTrue(column.dots().stream().anyMatch(dot -> dot.part() == wanted), "part " + part);
        }
    }

    @Test
    void columnWithoutCasesHasNoShaft() {
        ColumnShape column = new ColumnShape(16, 3, 0, 0);
        assertEquals(2, column.partCount());
        assertTrue(column.dots().stream().allMatch(dot -> Double.isFinite(dot.x() + dot.y() + dot.z())));
    }

    @Test
    void dotsArriveFromTheBottomUp() {
        Part part = new Part();
        assertEquals(1, part.builtShare(1, 1));
        part.build = 0.4;
        assertTrue(part.builtShare(0.1, 0.5) > part.builtShare(0.6, 0.5));
        part.build = 0;
        assertEquals(0, part.builtShare(0, 0));
    }

    @Test
    void cameraPutsTheBaseWhereItWasAskedAndMakesFarThingsSmaller() {
        Camera camera = new Camera(5, 30);
        camera.setFrame(40, 300, 700);
        camera.project(0, 0, 0);
        assertEquals(300, camera.screenX, 0.001);
        assertEquals(700, camera.screenY, 0.001);
        assertEquals(40, camera.pixelsPerUnit(), 0.001);

        camera.project(0, 0, -10);
        assertTrue(camera.pixelsPerUnit() < 40);
        assertEquals(2, camera.sceneX(380), 0.001);
        assertEquals(1, camera.sceneY(660), 0.001);
    }

    /** A dot behind a column must not be drawn, a dot next to it must be. */
    @Test
    void columnHidesWhatIsBehindIt() throws Exception {
        FxThread.start();
        long columnOnly = FxThread.call(() -> paintedPixels(false, 0));
        long dotBehind = FxThread.call(() -> paintedPixels(true, 0));
        long dotBeside = FxThread.call(() -> paintedPixels(true, 3));
        assertEquals(columnOnly, dotBehind);
        assertTrue(dotBeside > columnOnly);
    }

    private static long paintedPixels(boolean withDot, double dotX) {
        DotRenderer renderer = new DotRenderer(Palette.ON_LAPIS);
        renderer.resize(400, 400, 1);
        Camera camera = new Camera(5, 60);
        camera.setFrame(30, 200, 380);
        Figure column = new Figure(new ColumnShape(16, 4, 9, 4), 0, 0, 1);
        DotShape behind = new DotShape(DotShape.Kind.FLOOR, 0.5, 1);
        if (withDot) {
            behind.add(dotX, 5, -3, 0, 0, 1, 0, 1);
        }
        renderer.draw(List.of(new Figure(behind, 0, 0, 1), column), camera, new Lamp(0, 5, 20), 0);
        long painted = 0;
        for (int y = 0; y < 400; y++) {
            for (int x = 0; x < 400; x++) {
                painted += renderer.image().getPixelReader().getArgb(x, y) != 0 ? 1 : 0;
            }
        }
        return painted;
    }
}
