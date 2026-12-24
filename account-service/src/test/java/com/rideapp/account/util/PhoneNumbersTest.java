package com.rideapp.account.util;

import com.rideapp.account.exception.ApiException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PhoneNumbersTest {

    @ParameterizedTest
    @ValueSource(strings = {"(479) 555-0100", "479-555-0100", "+1 479 555 0100", "14795550100", "4795550100"})
    void acceptsCommonUsFormats(String raw) {
        assertEquals("+14795550100", PhoneNumbers.normalizeUs(raw));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "12345", "079-555-0100", "479-155-0100", "+44 20 7946 0958"})
    void rejectsInvalidNumbers(String raw) {
        assertThrows(ApiException.class, () -> PhoneNumbers.normalizeUs(raw));
    }

    @Test
    void rejectsNull() {
        assertThrows(ApiException.class, () -> PhoneNumbers.normalizeUs(null));
    }
}
