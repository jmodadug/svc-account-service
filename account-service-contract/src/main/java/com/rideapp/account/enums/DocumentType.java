package com.rideapp.account.enums;

/** Documents a driver uploads before an admin can approve them. */
public enum DocumentType {
    /** Driver's licence. Needs an expiry date. */
    LICENSE(true),
    /** Vehicle insurance. Needs an expiry date. */
    INSURANCE(true),
    /** Vehicle registration. Needs an expiry date. */
    REGISTRATION(true),
    /** Photo of the car with the number plate visible. */
    VEHICLE_PHOTO(false),
    /** Driver's face, shown to riders at pickup. */
    PROFILE_PHOTO(false);

    private final boolean expires;

    DocumentType(boolean expires) {
        this.expires = expires;
    }

    /** True when the upload must say when the document expires. */
    public boolean expires() {
        return expires;
    }
}
