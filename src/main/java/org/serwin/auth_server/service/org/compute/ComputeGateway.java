package org.serwin.auth_server.service.org.compute;

import org.serwin.auth_server.enums.org.staff.ResourceStatus;

public interface ComputeGateway {
    /** Returns the VM's resulting status */
    ResourceStatus start(String externalId);
    ResourceStatus stop(String externalId);
}