package org.wynnvets.datamodels;

/** The part of a Wynncraft API guild object vetsmod reads. GSON fills the fields by name. */
public class Guild {
    private String uuid;
    private String name;
    private String prefix;

    public String getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public String getPrefix() {
        return prefix;
    }
}
