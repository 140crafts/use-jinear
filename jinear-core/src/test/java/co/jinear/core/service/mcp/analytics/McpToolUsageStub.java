package co.jinear.core.service.mcp.analytics;

import co.jinear.core.repository.mcp.McpToolCallLogRepository;

record McpToolUsageStub(String toolName, Long callCount, Long errorCount, Long totalDurationMs)
        implements McpToolCallLogRepository.McpToolUsageProjection {

    @Override
    public String getToolName() {
        return toolName;
    }

    @Override
    public Long getCallCount() {
        return callCount;
    }

    @Override
    public Long getErrorCount() {
        return errorCount;
    }

    @Override
    public Long getTotalDurationMs() {
        return totalDurationMs;
    }
}
