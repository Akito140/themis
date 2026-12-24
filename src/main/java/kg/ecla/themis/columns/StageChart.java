package kg.ecla.themis.columns;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import kg.ecla.themis.model.CaseStage;

/** The report by stage: four columns on white, the height of each shaft shows the number of cases. */
public class StageChart extends DotScene {
    private static final CaseStage[] STAGES = CaseStage.values();
    private static final double TALLEST_SHAFT = 9;
    private static final double TALLEST_DRUM = 2.4;
    private static final int MOST_DRUMS = 10; // with more cases single drums would be too thin to count
    private static final double PLACE = 4.6; // width of the place for one column
    private static final double TEXT_HEIGHT = 72;
    private static final double BUILD_SECONDS = 1.6;

    private final Camera camera = new Camera(5, 200);
    private final Lamp lamp = new Lamp(-9, 13, 14);
    private final List<Figure> columns = new ArrayList<>();
    private final Label[] numbers = new Label[STAGES.length];
    private final VBox[] captions = new VBox[STAGES.length];

    public StageChart() {
        super(Palette.ON_WHITE);
        for (int i = 0; i < STAGES.length; i++) {
            numbers[i] = new Label();
            numbers[i].getStyleClass().add("h3");
            captions[i] = new VBox(2, numbers[i], new Label(STAGES[i].toString()));
            captions[i].setAlignment(Pos.TOP_CENTER);
        }
        getChildren().addAll(captions);
        setPrefSize(640, 400);
        setMinSize(480, 260);
        setCounts(Map.of());
    }

    public void setCounts(Map<CaseStage, Integer> counts) {
        int most = 1;
        for (int count : counts.values()) {
            most = Math.max(most, count);
        }
        columns.clear();
        for (int i = 0; i < STAGES.length; i++) {
            int count = counts.getOrDefault(STAGES[i], 0);
            columns.add(buildColumn(i, count, most));
            numbers[i].setText(String.valueOf(count));
        }
        time = 0;
        refresh();
    }

    /** One drum per case. For large numbers the shaft is one piece, but its height still fits the count. */
    private static Figure buildColumn(int place, int count, int most) {
        double shaft = count * Math.min(TALLEST_DRUM, TALLEST_SHAFT / most);
        int drums = most <= MOST_DRUMS ? count : Math.min(count, 1);
        ColumnShape shape = new ColumnShape(16, 3, shaft, drums);
        Figure column = new Figure(shape, (place - (STAGES.length - 1) / 2.0) * PLACE, 0, 1);
        column.parts[shape.capitalPart()].visibility = count == 0 ? 0 : 1; // no cases: only the base
        return column;
    }

    @Override
    protected double pictureHeight() {
        return Math.max(0, getHeight() - TEXT_HEIGHT);
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        double unit = unit(getWidth(), pictureHeight());
        double place = PLACE * unit;
        for (int i = 0; i < STAGES.length; i++) {
            double center = getWidth() / 2 + columns.get(i).x * unit;
            captions[i].resizeRelocate(center - place / 2, pictureHeight() + 8, place, TEXT_HEIGHT - 8);
        }
    }

    @Override
    protected void arrange(double width, double height) {
        double unit = unit(width, height);
        camera.setFrame(unit, width / 2, height - unit * 0.3);
    }

    private static double unit(double width, double height) {
        double tallest = ColumnShape.BASE_HEIGHT + TALLEST_SHAFT + ColumnShape.CAPITAL_HEIGHT + 0.6;
        return Math.min(height / tallest, width / (PLACE * STAGES.length));
    }

    @Override
    protected List<Figure> nextFigures() {
        for (int i = 0; i < columns.size(); i++) {
            columns.get(i).setBuild(time / BUILD_SECONDS - i * 0.1);
        }
        return columns;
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
        return time < BUILD_SECONDS * 2;
    }
}
