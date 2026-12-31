package org.serwin.auth_server.enums.org.staff;

/** Same keys, labels and units as the admin's Manage allocation page. Declaration order is display order. */
public enum AllocationKey {
    CPU_HOURS("cpu_hours", "CPU hours", "h"),
    GPU_HOURS("gpu_hours", "GPU hours", "h"),
    ACTIVE_VMS("active_vms", "Active VMs", "VMs"),
    DATABASES("databases", "Databases", ""),
    STORAGE_GB("storage_gb", "Storage", "GB"),
    SAGEMAKER_PROJECTS("sagemaker_projects", "AI & ML projects", "");

    private final String key, label, unit;
    AllocationKey(String key, String label, String unit) { this.key = key; this.label = label; this.unit = unit; }
    public String getKey() { return key; }
    public String getLabel() { return label; }
    public String getUnit() { return unit; }
}