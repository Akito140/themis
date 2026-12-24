package kg.ecla.themis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import kg.ecla.themis.model.CaseStage;
import kg.ecla.themis.model.Category;
import kg.ecla.themis.model.LegalCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CaseRulesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 24);
    private static final LegalCase CASE = new LegalCase(1, 1, "Aibek Asanov", "GD-1040/26", Category.CIVIL,
        CaseStage.FILED, TODAY, "Secret note");

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "gd-1040", "1040/26", "AIBEK", "sanov", " Aibek "})
    void searchFinds(String search) {
        assertTrue(CasesController.matches(CASE, search));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Nurgul", "1041", "secret", "civil"})
    void searchDoesNotFind(String search) {
        assertFalse(CasesController.matches(CASE, search));
    }

    @Test
    void numberIsRequiredShortAndUnique() {
        assertNotNull(CaseFormController.checkNumber("", false));
        assertNull(CaseFormController.checkNumber("1".repeat(40), false));
        assertNotNull(CaseFormController.checkNumber("1".repeat(41), false));
        assertNotNull(CaseFormController.checkNumber("GD-1", true));
    }

    @Test
    void dateIsRealAndNotInTheFuture() {
        assertNull(CaseFormController.checkOpenedOn(TODAY, TODAY));
        assertNotNull(CaseFormController.checkOpenedOn(TODAY.plusDays(1), TODAY));
        assertNotNull(CaseFormController.checkOpenedOn(null, TODAY));
    }

    @Test
    void readsTypedDates() {
        assertEquals(TODAY, CaseFormController.parseDate(" 2026-12-24 "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "nonsense", "24.12.2026", "2026-02-30", "2026-13-01", "2026-1-5"})
    void nonsenseIsNotADate(String typed) {
        assertNull(CaseFormController.parseDate(typed));
    }

    @Test
    void notesHaveALimit() {
        assertNull(CaseFormController.checkNotes(""));
        assertNull(CaseFormController.checkNotes("a".repeat(2000)));
        assertNotNull(CaseFormController.checkNotes("a".repeat(2001)));
    }

    @Test
    void questionBeforeDeletingCountsHearings() {
        assertTrue(CasesController.describeDeletion(CASE, 0).contains("no hearings"));
        assertTrue(CasesController.describeDeletion(CASE, 1).contains("1 hearing will"));
        assertTrue(CasesController.describeDeletion(CASE, 3).contains("3 hearings will"));
    }
}
