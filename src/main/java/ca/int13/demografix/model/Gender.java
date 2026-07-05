package ca.int13.demografix.model;

import java.util.Optional;

/**
 * The gender predicted for a name.
 *
 * <p>The API may be unable to predict a gender, in which case
 * {@link GenderizeResult#getGender()} returns an empty {@link Optional} rather than a value
 * of this enum.
 */
public enum Gender {

    MALE("male"),
    FEMALE("female");

    private final String apiValue;

    Gender(String apiValue) {
        this.apiValue = apiValue;
    }

    /** The lowercase string the API uses to represent this gender ({@code "male"} / {@code "female"}). */
    public String apiValue() {
        return apiValue;
    }

    /**
     * Parses the raw API string into a {@link Gender}.
     *
     * @param raw the value from the {@code gender} field, possibly {@code null}
     * @return the matching gender, or empty if {@code raw} is {@code null}, blank, or unrecognised
     */
    public static Optional<Gender> fromApiValue(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        for (Gender g : values()) {
            if (g.apiValue.equalsIgnoreCase(raw.trim())) {
                return Optional.of(g);
            }
        }
        return Optional.empty();
    }
}
