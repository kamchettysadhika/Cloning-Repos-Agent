package com.github.automation;

import java.util.ArrayList;
import java.util.List;

/**
 * Data class containing information about a project's structure and configuration
 */
public class ProjectInfo {
    private ProjectType projectType = ProjectType.UNKNOWN;
    private String buildFile;
    private boolean hasDocker = false;
    private boolean hasEnvExample = false;
    private boolean hasGithubActions = false;
    private String readmeFile;
    private List<String> dependencies = new ArrayList<>();
    private List<String> scripts = new ArrayList<>();
    
    // Constructors
    public ProjectInfo() {}
    
    public ProjectInfo(ProjectType projectType, String buildFile) {
        this.projectType = projectType;
        this.buildFile = buildFile;
    }
    
    // Getters and Setters
    public ProjectType getProjectType() {
        return projectType;
    }
    
    public void setProjectType(ProjectType projectType) {
        this.projectType = projectType;
    }
    
    public String getBuildFile() {
        return buildFile;
    }
    
    public void setBuildFile(String buildFile) {
        this.buildFile = buildFile;
    }
    
    public boolean isHasDocker() {
        return hasDocker;
    }
    
    public void setHasDocker(boolean hasDocker) {
        this.hasDocker = hasDocker;
    }
    
    public boolean isHasEnvExample() {
        return hasEnvExample;
    }
    
    public void setHasEnvExample(boolean hasEnvExample) {
        this.hasEnvExample = hasEnvExample;
    }
    
    public boolean isHasGithubActions() {
        return hasGithubActions;
    }
    
    public void setHasGithubActions(boolean hasGithubActions) {
        this.hasGithubActions = hasGithubActions;
    }
    
    public String getReadmeFile() {
        return readmeFile;
    }
    
    public void setReadmeFile(String readmeFile) {
        this.readmeFile = readmeFile;
    }
    
    public List<String> getDependencies() {
        return dependencies;
    }
    
    public void setDependencies(List<String> dependencies) {
        this.dependencies = dependencies;
    }
    
    public void addDependency(String dependency) {
        this.dependencies.add(dependency);
    }
    
    public List<String> getScripts() {
        return scripts;
    }
    
    public void setScripts(List<String> scripts) {
        this.scripts = scripts;
    }
    
    public void addScript(String script) {
        this.scripts.add(script);
    }
    
    @Override
    public String toString() {
        return "ProjectInfo{" +
                "projectType=" + projectType +
                ", buildFile='" + buildFile + '\'' +
                ", hasDocker=" + hasDocker +
                ", hasEnvExample=" + hasEnvExample +
                ", hasGithubActions=" + hasGithubActions +
                ", readmeFile='" + readmeFile + '\'' +
                ", dependencies=" + dependencies.size() + " items" +
                ", scripts=" + scripts.size() + " items" +
                '}';
    }
}