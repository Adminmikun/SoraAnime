package com.soramc.anime.model;

public enum ArmorTier {
    FREE,
    PREMIUM;

    public static ArmorTier fromString(String value) {
        if (value == null) {
            return null;
        }
        for (ArmorTier tier : values()) {
            if (tier.name().equalsIgnoreCase(value)) {
                return tier;
            }
        }
        return null;
    }
}
