package org.wynnvets.retro;

/**
 * What {@link WynntilsConfigOverrides} needs of Wynntils and of its own stored snapshot, so that
 * what happens to a setting can run without either. {@link LiveWynntilsSettings} is the one
 * production form. A value is the text {@code /wynntils config set} takes.
 */
interface WynntilsSettings {

    /** Whether Wynntils has loaded its features, and with them its settings file. */
    boolean loaded();

    /**
     * Finds a setting.
     *
     * @param feature the feature's short name
     * @param config the setting's field name
     * @return the setting; {@code null} (logged) when this Wynntils does not have it
     */
    Setting find(String feature, String config);

    /** Saves Wynntils' settings file. A failure is logged. */
    void save();

    /** The stored snapshot's text; {@code null} or empty for none. */
    String snapshot();

    /** Stores the snapshot. */
    void writeSnapshot(String text);

    /** One of Wynntils' settings. */
    interface Setting {

        /** Whether Wynntils can read {@code value} for this setting. */
        boolean reads(String value);

        /** Whether this setting's value now equals what {@code value} reads as. */
        boolean holds(String value);

        /**
         * This setting's value, as text; {@link #holds} says whether it reads back as the same
         * value.
         */
        String valueText();

        /** Whether the player has set this themselves, so Wynntils keeps it in its file. */
        boolean userEdited();

        /** Sets this setting to a value {@link #reads} accepts. */
        void set(String value);

        /** Resets this setting to Wynntils' default, leaving it out of Wynntils' file. */
        void reset();
    }
}
