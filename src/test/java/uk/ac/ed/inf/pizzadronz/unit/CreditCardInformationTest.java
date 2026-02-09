package uk.ac.ed.inf.pizzadronz.unit;

import org.junit.jupiter.api.Test;
import uk.ac.ed.inf.pizzadronz.data.CreditCardInformation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link CreditCardInformation} masking to reduce accidental sensitive-data exposure in logs.
 */
class CreditCardInformationTest {

    /**
     * Tests that toString() masks the full card number and CVV while retaining only the last 4 digits.
     */
    @Test
    void toString_ShouldMaskCardNumberAndCvv() {
        CreditCardInformation info = new CreditCardInformation("4190065019976286", "03/26", "081");

        String s = info.toString();

        assertFalse(s.contains("4190065019976286"));
        assertFalse(s.contains("081"));
        assertTrue(s.contains("6286"));
        assertTrue(s.contains("cvv='***'"));
    }
}

