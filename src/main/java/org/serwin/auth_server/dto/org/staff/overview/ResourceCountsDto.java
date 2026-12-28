package org.serwin.auth_server.dto.org.staff.overview;

public record ResourceCountsDto(long compute, long databases, long storageBuckets, long functions, long aiWorkloads) {}