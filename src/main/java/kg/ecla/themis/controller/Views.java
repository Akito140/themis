package kg.ecla.themis.controller;

import java.io.IOException;
import java.io.UncheckedIOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import kg.ecla.themis.App;

/** Loads FXML files from the resources folder of the app. */
public final class Views {
    private Views() {
    }

    /** A loaded FXML file: what to show and the controller that runs it. */
    public record Loaded<C>(Node root, C controller) {
    }

    /** The name is the file name without ".fxml", for example "login". */
    public static <C> Loaded<C> load(String name) {
        FXMLLoader loader = new FXMLLoader(App.class.getResource(name + ".fxml"));
        try {
            Node root = loader.load();
            return new Loaded<>(root, loader.getController());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load " + name + ".fxml", e);
        }
    }

    public static String stylesheet() {
        return App.class.getResource("theme.css").toExternalForm();
    }
}
