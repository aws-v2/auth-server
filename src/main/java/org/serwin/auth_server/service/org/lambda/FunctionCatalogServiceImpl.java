package org.serwin.auth_server.service.org.lambda;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.serwin.auth_server.entities.org.lambda.FunctionRecord;

public class FunctionCatalogServiceImpl  {


       public  List<FunctionRecord> findOrganizationFunctions(
            UUID organizationId,
            UUID userId
    ){
        List<FunctionRecord> funcs = new ArrayList<>();
        funcs.add(new FunctionRecord());
        return  funcs;
    }

    //    @Override
    //    public long countInvocationsSince(UUID organizationId, Instant since) {
    //     // TODO Auto-generated method stub
    //     // throw new UnsupportedOperationException("Unimplemented method 'countInvocationsSince'");
    //     return  1L;

    //    }

    //    @Override
    //    public long countFunctionInvocationsSince(UUID functionId, Instant since) {
    //     // TODO Auto-generated method stub
    //     throw new UnsupportedOperationException("Unimplemented method 'countFunctionInvocationsSince'");
    //    }

    //    @Override
    //    public Instant findLastInvocation(UUID functionId) {
    //     // TODO Auto-generated method stub
    //     throw new UnsupportedOperationException("Unimplemented method 'findLastInvocation'");
       
    // }
    
}
