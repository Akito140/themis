package kg.ecla.themis.columns;

import java.util.List;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.stage.Window;

/**
 * A picture made of dots that can move. It runs only while its window is open.
 * If Windows is set to show no animations, it draws one finished picture instead.
 */
abstract class DotScene extends Region {
    protected static final double ALWAYS = Double.POSITIVE_INFINITY;
    private static final double LONGEST_FRAME = 0.06; // after a pause the picture must not jump
    private static final double FINISHED = 60; // seconds: by this time everything has arrived

    protected final DotRenderer renderer;
    private final ImageView view = new ImageView();
    private final ObservableValue<Boolean> showing;
    private final AnimationTimer timer = new AnimationTimer() {
        @Override
        public void handle(long now) {
            nextFrame(now);
        }
    };

    protected double time; // seconds since the picture appeared
    private double frameTime; // seconds since the last frame
    private double pixelScale = 1;
    private long lastFrame;
    private final double movingSeconds;
    private double restAt; // when the timer stops, in seconds of "time"

    /** @param movingSeconds how long the picture moves after a change; ALWAYS never stops */
    protected DotScene(Palette palette, double movingSeconds) {
        this.movingSeconds = movingSeconds;
        renderer = new DotRenderer(palette);
        view.setManaged(false);
        getChildren().add(view);
        showing = sceneProperty().flatMap(Scene::windowProperty).flatMap(Window::showingProperty).orElse(false);
        showing.subscribe(this::start);
    }

    /** Called when the size changes. The size is in pixels of the screen. */
    protected abstract void arrange(double width, double height);

    /** Moves everything a little and returns what to draw. */
    protected abstract List<Figure> nextFigures();

    protected abstract Camera camera();

    protected abstract Lamp lamp();

    /** How much of the region the picture takes. The chart leaves space for its text. */
    protected double pictureHeight() {
        return getHeight();
    }

    /** Call it after new data: the picture moves to the new state, or is redrawn at once without animation. */
    protected final void refresh() {
        if (isStill()) {
            time = FINISHED;
            paint();
        } else {
            lastFrame = 0;
            restAt = time + movingSeconds;
            timer.start();
        }
    }

    /** Moves a number to its goal: fast at first, then slower. The speed is the same on every monitor. */
    protected final double approach(double from, double to, double speed) {
        return isStill() ? to : to + (from - to) * Math.exp(-speed * frameTime);
    }

    /** Moves a number to its goal with the same speed all the way. */
    protected final double slide(double from, double to, double speed) {
        double step = speed * frameTime;
        return isStill() ? to : from + Math.clamp(to - from, -step, step);
    }

    protected final double toPixels(double position) {
        return position * pixelScale;
    }

    @Override
    protected void layoutChildren() {
        Window window = getScene() == null ? null : getScene().getWindow();
        double newScale = window == null ? 1 : Math.clamp(window.getRenderScaleX(), 1, 2);
        int width = (int) Math.ceil(getWidth() * newScale);
        int height = (int) Math.ceil(pictureHeight() * newScale);
        Image old = renderer.image();
        boolean sameSize = old != null && old.getWidth() == width && old.getHeight() == height;
        if (width < 1 || height < 1 || sameSize && newScale == pixelScale) {
            return;
        }
        pixelScale = newScale;
        renderer.resize(width, height, pixelScale);
        view.setImage(renderer.image());
        view.setFitWidth(width / pixelScale);
        view.setFitHeight(height / pixelScale);
        arrange(width, height);
        paint();
    }

    private void start(boolean isShowing) {
        if (isShowing) {
            time = 0;
            refresh();
        } else {
            timer.stop();
        }
    }

    private boolean isStill() {
        return !showing.getValue() || Platform.getPreferences().isReducedMotion();
    }

    private void nextFrame(long now) {
        frameTime = lastFrame == 0 ? 1 / 60.0 : Math.min((now - lastFrame) / 1e9, LONGEST_FRAME);
        lastFrame = now;
        time += frameTime;
        paint();
        if (time >= restAt) {
            timer.stop();
        }
    }

    private void paint() {
        if (renderer.image() == null) {
            return; // the size is not known yet
        }
        if (isStill()) {
            time = FINISHED;
        }
        List<Figure> figures = nextFigures();
        renderer.draw(figures, camera(), lamp(), time);
    }
}
