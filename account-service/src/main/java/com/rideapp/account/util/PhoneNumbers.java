package com.rideapp.account.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import com.rideapp.account.exception.ApiException;

/** US phone numbers only for now. Stored as E.164: +1XXXXXXXXXX. */
@NoArgsConstructor(access = AccessLevel.PRIVATE)   // static helpers only
public final class PhoneNumbers {

    /** Accepts (479) 555-0100, 479-555-0100, +1 479 555 0100 and similar. */
    public static String normalizeUs(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("\\D", "");
        if (digits.length() == 11 && digits.startsWith("1")) {
            digits = digits.substring(1);
        }
        // NANP: area code and exchange can't start with 0 or 1.
        if (digits.length() != 10 || digits.charAt(0) < '2' || digits.charAt(3) < '2') {
            throw ApiException.badRequest("Enter a 10-digit US phone number");
        }
        return "+1" + digits;
    }
}
