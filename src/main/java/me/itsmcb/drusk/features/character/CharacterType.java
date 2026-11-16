package me.itsmcb.drusk.features.character;

public enum CharacterType {

    PRIVATE("Private"),
    COMMUNITY("Community"),
    MOJANG("Mojang"),
    UNKNOWN("Unknown");

    private final String type;

    CharacterType(String type) {
        this.type = type;
    }

    @Override
    public String toString() {
        return type;
    }

}