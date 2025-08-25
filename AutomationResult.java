package com.github.automation;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Result object containing the outcome of an automation process
 */
public class AutomationResult {
    private final String repoUrl;
    private final LocalDateTime startTime;
    
    private boolean success = false;
    private String error;
    private Path repoPath;
    private ProjectInfo projectInfo;
    private long executionTime;
    private List<String> warnings = new ArrayList<>();
    private List<String> logs = new ArrayList<>();
    
    public AutomationResult(String repoUrl) {
        this.repoUrl = repoUrl;
        this.startTime = LocalDateTime.now();
    }
    
    // Getters and Setters
    public String getRepoUrl() {
        return repoUrl;
    }
    
    public LocalDateTime getStartTime() {
        return startTime;
    }
    
    public boolean isSuccess() {
        return success;
    }
    
    public void setSuccess(boolean success) {
        this.success = success;
    }
    
    public String getError() {
        return error;
    }
    
    public void setError(String error) {
        this.error = error;
        this.success = false; // Automatically set success to false when error is set
    }
    
    public Path getRepoPath() {
        return repoPath;
    }
    
    public void setRepoPath(Path repoPath) {
        this.repoPath = repoPath;
    }
    
    public ProjectInfo getProjectInfo() {
        return projectInfo;
    }
    
    public void setProjectInfo(ProjectInfo projectInfo) {
        this.projectInfo = projectInfo;
    }
    
    public long getExecutionTime() {
        return executionTime;
    }
    
    public void setExecutionTime(long executionTime) {
        this.executionTime = executionTime;
    }
    
    public List<String> getWarnings() {
        return warnings;
    }
    
    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }
    
    public void addWarning(String warning) {
        this.warnings.add(warning);
    }
    
    public List<String> getLogs() {
        return logs;
    }
    
    public void setLogs(List<String> logs) {
        this.logs = logs;
    }
    
    public void addLog(String log) {
        this.logs.add(log);
    }
    
    /**
     * Get execution time in seconds
     */
    public double getExecutionTimeInSeconds() {
        return executionTime / 1000.0;
    }
    
    /**
     * Check if the automation had warnings
     */
    public boolean hasWarnings() {
        return !warnings.isEmpty();
    }
    
    /**
     * Get a summary of the automation result
     */
    public String getSummary() {
        StringBuilder summary = new StringBuilder();
        summary.append("Automation Result for: ").append(repoUrl).append("\n");
        summary.append("Status: ").append(success ? "SUCCESS" : "FAILED").append("\n");
        summary.append("Execution Time: ").append(getExecutionTimeInSeconds()).append(" seconds\n");
        
        if (repoPath != null) {
            summary.append("Project Path: ").append(repoPath).append("\n");
        }
        
        if (projectInfo != null) {
            summary.append("Project Type: ").append(projectInfo.getProjectType()).append("\n");
            summary.append("Build File: ").append(projectInfo.getBuildFile()).append("\n");
        }
        
        if (hasWarnings()) {
            summary.append("Warnings: ").append(warnings.size()).append("\n");
        }
        
        if (!success && error != null) {
            summary.append("Error: ").append(error).append("\n");
        }
        
        return summary.toString();
    }
    
    @Override
    public String toString() {
        return "AutomationResult{" +
                "repoUrl='" + repoUrl + '\'' +
                ", success=" + success +
                ", executionTime=" + executionTime + "ms" +
                ", projectType=" + (projectInfo != null ? projectInfo.getProjectType() : "N/A") +
                ", warnings=" + warnings.size() +
                ", error='" + error + '\'' +
                '}';
    }
}