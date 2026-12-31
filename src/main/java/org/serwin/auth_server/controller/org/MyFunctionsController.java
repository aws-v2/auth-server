package org.serwin.auth_server.controller.org;


import java.util.UUID;

import org.serwin.auth_server.dto.org.staff.functions.MyFunctionsResponse;
import org.serwin.auth_server.service.org.lambda.MyFunctionsService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/org/{organizationId}/me")
@RequiredArgsConstructor
public class MyFunctionsController {

    private final MyFunctionsService myFunctionsService;

    @GetMapping("/functions")
    public ResponseEntity<MyFunctionsResponse> getMyFunctions(
            @PathVariable UUID organizationId,
            Authentication authentication) {

        UUID userId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(myFunctionsService.getMyFunctions(userId, organizationId));
    }
}