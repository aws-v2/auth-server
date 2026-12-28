package org.serwin.auth_server.controller.org;

import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.serwin.auth_server.dto.org.staff.compute.ComputeInstanceDto;
import org.serwin.auth_server.dto.org.staff.compute.MyComputeResponse;
import org.serwin.auth_server.service.org.compute.MyComputeService;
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
@RequestMapping("/api/v1/org/{organizationId}/me/compute")
@RequiredArgsConstructor
@Slf4j

public class MyComputeController {

    private final MyComputeService service;
        private final CurrentUserResolver currentUser;

    @GetMapping
    public ResponseEntity<MyComputeResponse> list(@PathVariable UUID organizationId, Authentication authentication) {
log.info("auth: name={} principalClass={} principal={} authorities={} details={}",
        authentication.getName(),
        authentication.getPrincipal().getClass().getName(),
        authentication.getPrincipal(),
        authentication.getAuthorities(),
        authentication.getDetails());
      
        // UUID userId = SecurityUtils.currentUserId(authentication);

// before: UUID userId = SecurityUtils.currentUserId(authentication);
UUID userId = currentUser.id(authentication);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(service.getMyCompute(userId, organizationId));
    }

    @PostMapping("/{resourceId}/start")
    public ResponseEntity<ComputeInstanceDto> start(@PathVariable UUID organizationId,
                                                    @PathVariable UUID resourceId,
                                                    Authentication authentication) {
        UUID userId = SecurityUtils.currentUserId(authentication);
        return ResponseEntity.ok(service.start(userId, organizationId, resourceId));
    }

    @PostMapping("/{resourceId}/stop")
    public ResponseEntity<ComputeInstanceDto> stop(@PathVariable UUID organizationId,
                                                   @PathVariable UUID resourceId,
                                                   Authentication authentication) {
        UUID userId = SecurityUtils.currentUserId(authentication);
        return ResponseEntity.ok(service.stop(userId, organizationId, resourceId));
    }
}