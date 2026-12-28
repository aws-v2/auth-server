package org.serwin.auth_server.controller.org;
import java.util.UUID;
import org.springframework.security.core.Authentication;
// import org.serwin.auth_server.dto.org.databases.DatabaseDetailsDto;
// import org.serwin.auth_server.dto.org.databases.MyDatabasesResponse;
import org.serwin.auth_server.dto.org.staff.compute.ComputeInstanceDto;
import org.serwin.auth_server.dto.org.staff.compute.MyComputeResponse;
import org.serwin.auth_server.dto.org.staff.databases.DatabaseDetailsDto;
import org.serwin.auth_server.dto.org.staff.databases.MyDatabasesResponse;
import org.serwin.auth_server.service.org.compute.MyComputeService;
import org.serwin.auth_server.service.org.database.MyDatabasesService;
import org.serwin.auth_server.util.org.CurrentUserResolver;
import org.serwin.auth_server.util.org.SecurityUtils;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/org/{organizationId}/me/databases")
@RequiredArgsConstructor
public class MyDatabasesController {

    private final MyDatabasesService service;
    private final CurrentUserResolver currentUser;

    @GetMapping
    public ResponseEntity<MyDatabasesResponse> list(@PathVariable UUID organizationId,
                                                    Authentication authentication) {
        UUID userId = currentUser.id(authentication);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())          // personal data, never cache
                .body(service.getMyDatabases(userId, organizationId));
    }

    @GetMapping("/{databaseId}")
    public ResponseEntity<DatabaseDetailsDto> details(@PathVariable UUID organizationId,
                                                      @PathVariable UUID databaseId,
                                                      Authentication authentication) {
        UUID userId = currentUser.id(authentication);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.getMyDatabase(userId, organizationId, databaseId));
    }
}