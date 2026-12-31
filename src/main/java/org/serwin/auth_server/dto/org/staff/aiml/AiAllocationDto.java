package org.serwin.auth_server.dto.org.staff.aiml;


import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AiAllocationDto(String id, String label, int used, int limit, String unit) {}