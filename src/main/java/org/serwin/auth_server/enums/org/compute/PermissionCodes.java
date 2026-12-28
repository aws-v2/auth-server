package org.serwin.auth_server.enums.org.compute;

public final class PermissionCodes {
    public static final String VM_PROVISION = "ec2.vm.provision";
    public static final String VM_GPU_PROVISION = "ec2.vm.gpu.provision";
    public static final String VM_START = "ec2.vm.start";
    public static final String VM_STOP = "ec2.vm.stop";

public static final String DB_PROVISION = "rds.database.provision";
public static final String DB_CONNECT = "rds.database.connect";
public static final String DB_ADMIN = "rds.database.admin";
public static final String DB_CREDENTIALS = "rds.database.credentials.manage";
    private PermissionCodes() {}
}
