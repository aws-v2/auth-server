package org.serwin.auth_server.enums.org.staff;

/** Labels are what the UI shows in its type chips */
public enum ResourceType {
    COMPUTE("Compute"), DATABASE("Databases"), STORAGE("Storage"), FUNCTION("Functions"), AI_ML("AI & ML");

    private final String label;
    ResourceType(String label) { this.label = label; }
    public String getLabel() { return label; }
}