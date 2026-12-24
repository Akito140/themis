package kg.ecla.themis.columns;

import java.util.List;
import kg.ecla.themis.model.CaseStage;

/** One column on white: its four drums are the stages of a case. Later stages are only a faint outline. */
public class StageColumn extends DotScene {
    private static final int DRUMS = CaseStage.values().length;
    private static final double SHAFT = 6.4;
    private static final double FAINT = 0.22;
    private static final double MOVE_SECONDS = 4; // after a change the picture moves this long, then rests

    private final Camera camera = new Camera(4, 200);
    private final Lamp lamp = new Lamp(-9, 13, 12);
    private final ColumnShape shape = new ColumnShape(16, 3, SHAFT, DRUMS);
    private final Figure column = new Figure(shape, 0, 0, 1);
    private int reached; // how many drums are solid, 0 when no case is selected
    private double restAt = MOVE_SECONDS;

    public StageColumn() {
        super(Palette.ON_WHITE);
        setPrefSize(200, 440);
        setMinSize(120, 260);
    }

    /** null means no case is selected. */
    public void setStage(CaseStage stage) {
        reached = stage == null ? 0 : stage.ordinal() + 1;
        restAt = time + MOVE_SECONDS;
        setAccessibleText(stage == null ? "No case selected" : "Stage: " + stage);
        refresh();
    }

    @Override
    protected void arrange(double width, double height) {
        double unit = Math.min(height / (shape.height() + 0.7), width / 3.7);
        camera.setFrame(unit, width / 2, (height + shape.height() * unit) / 2);
    }

    @Override
    protected List<Figure> nextFigures() {
        column.setBuild(time / 1.6);
        show(column.parts[0], reached > 0, false);
        for (int drum = 1; drum <= DRUMS; drum++) {
            show(column.parts[drum], drum <= reached, drum == reached);
        }
        show(column.parts[shape.capitalPart()], reached == DRUMS, false); // a decided case gets its capital
        return List.of(column);
    }

    private void show(Part part, boolean solid, boolean current) {
        part.visibility = approach(part.visibility, solid ? 1 : FAINT, 4);
        part.glow = approach(part.glow, current ? 1 : 0, 4);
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
        return time < restAt;
    }
}
