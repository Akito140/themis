package kg.ecla.themis.columns;

import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/** The TH sign made of square dots on a 5x7 grid. White, so it needs a dark surface behind it. */
public class Logo extends Region {
    private static final String[][] LETTERS = { // # is a dot of the letter, . is an empty cell
        {"#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."},
        {"#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"}
    };
    private static final int CELL = 6; // distance between dots
    private static final int LETTER_WIDTH = 36; // five cells and the space after the letter
    private static final int DOT = 4;
    private static final int EMPTY_DOT = 2;

    public Logo() {
        for (int letter = 0; letter < LETTERS.length; letter++) {
            for (int row = 0; row < LETTERS[letter].length; row++) {
                for (int column = 0; column < LETTERS[letter][row].length(); column++) {
                    boolean on = LETTERS[letter][row].charAt(column) == '#';
                    addDot(letter * LETTER_WIDTH + column * CELL, row * CELL, on);
                }
            }
        }
        setMinSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setPrefSize(LETTER_WIDTH + 4 * CELL + DOT, 6 * CELL + DOT); // 64 x 40
        setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        setAccessibleText("Themis");
    }

    /** An empty cell gets a small pale dot in its middle. */
    private void addDot(int x, int y, boolean on) {
        int size = on ? DOT : EMPTY_DOT;
        int shift = (DOT - size) / 2;
        Rectangle dot = new Rectangle(x + shift, y + shift, size, size);
        dot.setFill(Color.WHITE);
        dot.setOpacity(on ? 1 : 0.3);
        getChildren().add(dot);
    }
}
