package kg.ecla.themis.columns;

import javafx.scene.layout.Region;
import kg.ecla.themis.model.CaseStage;

/** One column on white: its four drums are the stages of a case. Later stages are only a faint outline. */
public class StageColumn extends Region {
    /** null means no case is selected. */
    public void setStage(CaseStage stage) {
    }
}
