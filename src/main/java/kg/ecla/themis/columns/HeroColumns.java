package kg.ecla.themis.columns;

import java.util.Arrays;
import java.util.List;
import javafx.scene.input.MouseEvent;

/** Three dotted columns on the login screen. The middle one has five drums, one per login attempt. */
public class HeroColumns extends DotScene {
    private static final int DRUMS = 5;
    private static final double SHAFT = 12.4;
    private static final double GAP = 0.85; // free space between two drums of the middle column
    private static final double BUILD_SECONDS = 2.6;

    private final Camera camera = new Camera(5.4, 30);
    private final Lamp lamp = new Lamp(-8, 13, 11);
    private final Figure left;
    private final Figure middle;
    private final Figure right;
    private final List<Figure> figures;

    private int attempts = DRUMS;
    private final double[] drumBuild = new double[DRUMS]; // Part.BUILT: in place, 0: scattered
    private double stack = DRUMS; // follows attempts slowly, so the capital comes down softly
    private double swayX;
    private double swayY;
    private boolean mouseInside;
    private double mouseX;
    private double mouseY;

    public HeroColumns() {
        super(Palette.ON_LAPIS);
        ColumnShape sideShape = new ColumnShape(16, 4, SHAFT, 4);
        left = new Figure(sideShape, -4.5, -1.2, 1);
        middle = new Figure(new ColumnShape(16, 4, SHAFT, DRUMS), 0, 0.6, 0.74);
        right = new Figure(sideShape, 4.5, 0, 1);
        Figure floor = new Figure(DotShape.floor(16, -9, 6, 0.55), 0, 0, 1);
        floor.dotSize = 0.55;
        Figure dust = new Figure(DotShape.dust(70, 20, 18, 12), 0, 0, 1);
        figures = List.of(floor, left, middle, right, dust);
        Arrays.fill(drumBuild, Part.BUILT);

        renderer.setEdgeFade(90);
        setPrefSize(700, 780);
        setMinSize(0, 0);
        setOnMouseMoved(this::followMouse);
        setOnMouseExited(event -> mouseInside = false);
    }

    /** How many drums the middle column keeps, 0 to 5. */
    public void setAttemptsLeft(int newAttempts) {
        attempts = Math.clamp(newAttempts, 0, DRUMS);
        refresh();
    }

    private void followMouse(MouseEvent event) {
        mouseInside = true;
        mouseX = toPixels(event.getX());
        mouseY = toPixels(event.getY());
    }

    @Override
    protected void arrange(double width, double height) {
        double unit = Math.min(height / 17, width / 13);
        camera.setFrame(unit, width / 2, height - unit * 1.1);
    }

    @Override
    protected List<Figure> nextFigures() {
        moveCamera();
        moveLamp();
        double build = time / BUILD_SECONDS; // the columns come together from scattered dots
        left.setBuild(build);
        right.setBuild(build + 0.05);
        moveMiddleColumn(build);
        return figures;
    }

    /** The camera moves a little after the mouse, or by itself: it shows that the columns have volume. */
    private void moveCamera() {
        double goalX = Math.sin(time * 0.22) * 1.4;
        double goalY = 0;
        if (mouseInside) {
            goalX = Math.clamp(camera.sceneX(mouseX) / 12, -1, 1) * 4;
            goalY = Math.clamp((camera.sceneY(mouseY) - 6) / 10, -0.8, 1) * 1.4;
        }
        swayX = approach(swayX, goalX, 2.2);
        swayY = approach(swayY, goalY, 2.2);
        camera.moveTo(swayX, swayY);
    }

    private void moveLamp() {
        double goalX = -8 + Math.sin(time * 0.35) * 4;
        double goalY = 13 + Math.cos(time * 0.27) * 2;
        double goalZ = 11;
        if (mouseInside) {
            goalX = camera.sceneX(mouseX);
            goalY = camera.sceneY(mouseY);
            goalZ = 7.5;
        }
        double speed = mouseInside ? 5 : 1.6;
        lamp.x = approach(lamp.x, goalX, speed);
        lamp.y = approach(lamp.y, goalY, speed);
        lamp.z = approach(lamp.z, goalZ, speed);
    }

    /** The drums hang one above another and breathe. A lost attempt scatters the top one. */
    private void moveMiddleColumn(double build) {
        ColumnShape shape = (ColumnShape) middle.shape;
        double gap = GAP * (0.82 + 0.18 * Math.sin(time * 0.7));
        middle.parts[0].build = build;
        for (int i = 0; i < DRUMS; i++) {
            drumBuild[i] = slide(drumBuild[i], i < attempts ? Part.BUILT : 0, 0.9);
            Part drum = middle.parts[i + 1];
            drum.build = Math.min(build, drumBuild[i]);
            drum.lift = i == 0 ? 0 : i * gap + Math.sin(time * 0.9 + i * 1.3) * 0.12;
            drum.turn = 0.2 + (i == 0 ? 0 : (0.35 + Math.sin(time * 0.3 + i) * 0.4) * (i % 2 == 0 ? -1 : 1));
        }
        // The capital rests on the drums that are left: it moves down by the height of the lost ones
        stack = approach(stack, attempts, 2.5);
        Part capital = middle.parts[shape.capitalPart()];
        capital.build = build;
        capital.lift = stack * gap - (DRUMS - stack) * shape.drumHeight();
        capital.turn = 0.2 + 0.25 * Math.sin(time * 0.25);
    }

    @Override
    protected Camera camera() {
        return camera;
    }

    @Override
    protected Lamp lamp() {
        return lamp;
    }

    @Override
    protected boolean isMoving() {
        return true;
    }
}
