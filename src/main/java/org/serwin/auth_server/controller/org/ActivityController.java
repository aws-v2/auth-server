package org.serwin.auth_server.controller.org;
import java.security.Principal;
import java.util.List;

import org.serwin.auth_server.dto.org.staff.my_activity.ActivityDto;
import org.serwin.auth_server.service.org.my_activity.ActivityService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orgs/{orgId}/activity")
public class ActivityController {
    private final ActivityService service;

    public ActivityController(ActivityService service) {
        this.service = service;
    }

    // TODO: reject users who are not members of orgId
    @GetMapping
    public List<ActivityDto> list(@PathVariable("orgId") String orgId, Principal user) {
        return service.list(orgId, user.getName());
    }
}
