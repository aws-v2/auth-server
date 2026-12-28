package org.serwin.auth_server.dto.org.staff.databases;


public record DatabaseMetrics(double cpuPercent, double memoryPercent, int connections, int maxConnections) {}

