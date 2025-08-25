package com.github.automation;

/**
 * Enumeration of supported project types for automation
 */
public enum ProjectType {
    MAVEN("Maven", "Java project with Maven build system"),
    GRADLE("Gradle", "Java project with Gradle build system"),
    NODE("Node.js", "JavaScript/TypeScript project with npm/yarn"),
    PYTHON("Python", "Python project with pip/conda"),
    RUST("Rust", "Rust project with Cargo"),
    GO("Go", "Go project with go modules"),
    JAVA("Java", "Generic Java project"),
    DOTNET("DotNet", ".NET project with dotnet CLI"),
    PHP("PHP", "PHP project with Composer"),
    RUBY("Ruby", "Ruby project with Bundler"),
    UNKNOWN("Unknown", "Unknown or unsupported project type");
    
    private final String displayName;
    private final String description;
    
    ProjectType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
    
    @Override
    public String toString() {
        return displayName;
    }
}