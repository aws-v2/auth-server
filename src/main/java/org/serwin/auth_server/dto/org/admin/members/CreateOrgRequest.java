package org.serwin.auth_server.dto.org.admin.members;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.serwin.auth_server.enums.CompanySize;

import java.util.Locale;

public record CreateOrgRequest(

        @NotBlank
        @Size(min = 2, max = 60)
        String name,

        @NotBlank
        @Size(min = 3, max = 40)
        @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$",
                 message = "Slug may contain lowercase letters, numbers and single hyphens")
        String slug,

        @Size(max = 253)
        @Pattern(regexp = "^([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,}$",
                 message = "Enter a valid domain, e.g. nextgengames.com")
        String domain,

        @Size(max = 200)
        String description,

        @NotNull
        CompanySize size
) {
    public CreateOrgRequest {
        name = clean(name);
        slug = slug == null ? null : slug.trim().toLowerCase(Locale.ROOT);
        description = clean(description);
        String d = clean(domain);
        domain = d == null ? null : d.toLowerCase(Locale.ROOT);
    }

    private static String clean(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}