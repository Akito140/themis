package kg.ecla.themis.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import kg.ecla.themis.model.Client;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ClientRulesTest {
    private static final Client CLIENT = new Client(1, "Aibek Asanov", "+996555123456");

    @Test
    void nameIsRequiredAndNotTooLong() {
        assertNotNull(ClientFormController.checkName(""));
        assertNull(ClientFormController.checkName("A".repeat(100)));
        assertNotNull(ClientFormController.checkName("A".repeat(101)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"+996 555 123 456", "+996 (555) 12-34-56", " +996555123456 "})
    void differentWaysToTypeAPhoneGiveOneForm(String typed) {
        assertEquals("+996555123456", ClientFormController.tidyPhone(typed));
    }

    @ParameterizedTest
    @ValueSource(strings = {"+1234567890", "+996555123456", "+123456789012345"})
    void goodPhones(String phone) {
        assertNull(ClientFormController.checkPhone(phone));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "+", "0555123456", "996555123456", "+123456789", "+1234567890123456", "+99655512345a", "++996555123456"})
    void wrongPhones(String phone) {
        assertNotNull(ClientFormController.checkPhone(phone));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "aibek", "ASAN", " Asanov ", "555", "+996 555", "(555) 12-34"})
    void searchFinds(String search) {
        assertTrue(ClientsController.matches(CLIENT, search));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Nurgul", "777", "-", "()"})
    void searchDoesNotFind(String search) {
        assertFalse(ClientsController.matches(CLIENT, search));
    }
}
