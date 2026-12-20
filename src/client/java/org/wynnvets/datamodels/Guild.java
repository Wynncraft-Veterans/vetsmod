package org.wynnvets.datamodels;

/** The part of a Wynncraft API guild object vetsmod reads. GSON fills the fields by name. */
public class Guild {
    private String uuid;
    private String name;
    private String prefix;
    private String rank;

    @Override
    public String toString() {
        return "GUILD INFO:\n" + uuid + "\n" + name + "\n" + prefix + "\n" + rank;
    }

    public String getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public String getPrefix() {
        return prefix;
    }

    public String getRank() {
        return rank;
    }
}
