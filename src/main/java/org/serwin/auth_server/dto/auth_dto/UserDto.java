package org.serwin.auth_server.dto.auth_dto;

import java.time.LocalDateTime;
import java.util.UUID;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import  java.util.List;

@Data
@NoArgsConstructor
public class UserDto {
    private UUID id;
    private String email;
    private boolean mfaEnabled;
    private boolean emailVerified;
    private LocalDateTime createdAt;

 
    private String verificationToken;
    private String role;
    private boolean billingEnabled;
    private String billingCycle;
    


 
    public UserDto(UUID id, String email, boolean mfaEnabled, boolean emailVerified, LocalDateTime createdAt, String role) {
        this.id = id;
        this.email = email;
        this.mfaEnabled = mfaEnabled;
        this.emailVerified = emailVerified;
        this.createdAt = createdAt;
        this.role=role;
    }


    

 

}