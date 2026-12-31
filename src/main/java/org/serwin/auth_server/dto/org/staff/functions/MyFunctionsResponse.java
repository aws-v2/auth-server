package org.serwin.auth_server.dto.org.staff.functions;

import java.util.List;


public record MyFunctionsResponse(
        List<FunctionDto> functions,
        FunctionSummaryDto summary,
        FunctionCapabilitiesDto capabilities
) {
    public MyFunctionsResponse {
        functions = functions == null ? List.of() : List.copyOf(functions);
    }
}