package com.github.automation;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Configuration class for the GitHub automation agent
 */
public class AutomationConfiguration {
    private Path workspaceRoot;
    private int maxRetryAttempts = 3;
    private int commandTimeoutMinutes = 10;
    private int threadPoolSize = 4;
    private boolean enableLogging = true;
    private boolean shallowClone = true;
    private boolean skipTests = true;
    private Map<String, String> environmentVariables = new HashMap<>();
    private Map<String, String> customCommands = new HashMap<>();
    
    // Default constructor
    public AutomationConfiguration() {
        this.workspaceRoot = Paths.get(System.getProperty("user.home"), "github-automation-workspace");
        this.environmentVariables.putAll(System.getenv());
        initializeDefaultCommands();
    }
    
    // Constructor with workspace path
    public AutomationConfiguration(String workspacePath) {
        this.workspaceRoot = Paths.get(workspacePath);
        this.environmentVariables.putAll(System.getenv());
        initializeDefaultCommands();
    }
    
    // Constructor from properties
    public AutomationConfiguration(Properties properties) {
        this();
        loadFromProperties(properties);
    }
    
    private void initializeDefaultCommands() {
        // Maven commands
        customCommands.put("maven.clean", "mvn clean compile -DskipTests");
        customCommands.put("maven.test", "mvn test");
        customCommands.put("maven.package", "mvn package -DskipTests");
        
        // Gradle commands
        customCommands.put("gradle.build", "gradle build -x test");
        customCommands.put("gradle.test", "gradle test");
        customCommands.put("gradle.wrapper.build", "./gradlew build -x test");
        
        // Node.js commands
        customCommands.put("npm.install", "npm install");
        customCommands.put("npm.ci", "npm ci");
        customCommands.put("yarn.install", "yarn install");
        customCommands.put("node.test", "npm test");
        
        // Python commands
        customCommands.put("python.venv", "python -m venv venv");
        customCommands.put("python3.venv", "python3 -m venv venv");
        customCommands.put("pip.install", "pip install -r requirements.txt");
        customCommands.put("pip.install.editable", "pip install -e .");
        
        // Other commands
        customCommands.put("git.clone.shallow", "git clone --depth 1");
        customCommands.put("rust.build", "cargo build");
        customCommands.put("go.download", "go mod download");
    }
    
    private void loadFromProperties(Properties properties) {
        if (properties.containsKey("workspace.root")) {
            this.workspaceRoot = Paths.get(properties.getProperty("workspace.root"));
        }
        
        if (properties.containsKey("retry.max.attempts")) {
            this.maxRetryAttempts = Integer.parseInt(properties.getProperty("retry.max.attempts"));
        }
        
        if (properties.containsKey("command.timeout.minutes")) {
            this.commandTimeoutMinutes = Integer.parseInt(properties.getProperty("command.timeout.minutes"));
        }
        
        if (properties.containsKey("thread.pool.size")) {
            this.threadPoolSize = Integer.parseInt(properties.getProperty("thread.pool.size"));
        }
        
        if (properties.containsKey("logging.enabled")) {
            this.enableLogging = Boolean.parseBoolean(properties.getProperty("logging.enabled"));
        }
        
        if (properties.containsKey("git.shallow.clone")) {
            this.shallowClone = Boolean.parseBoolean(properties.getProperty("git.shallow.clone"));
        }
        
        if (properties.containsKey("build.skip.tests")) {
            this.skipTests = Boolean.parseBoolean(properties.getProperty("build.skip.tests"));
        }
        
        // Load custom environment variables
        properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith("env."))
                .forEach(key -> {
                    String envVar = key.substring(4); // Remove "env." prefix
                    String value = properties.getProperty(key);
                    environmentVariables.put(envVar, value);
                });
        
        // Load custom commands
        properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith("command."))
                .forEach(key -> {
                    String commandKey = key.substring(8); // Remove "command." prefix
                    String value = properties.getProperty(key);
                    customCommands.put(commandKey, value);
                });
    }
    
    // Getters and Setters
    public Path getWorkspaceRoot() {
        return workspaceRoot;
    }
    
    public void setWorkspaceRoot(Path workspaceRoot) {
        this.workspaceRoot = workspaceRoot;
    }
    
    public void setWorkspaceRoot(String workspacePath) {
        this.workspaceRoot = Paths.get(workspacePath);
    }
    
    public int getMaxRetryAttempts() {
        return maxRetryAttempts;
    }
    
    public void setMaxRetryAttempts(int maxRetryAttempts) {
        this.maxRetryAttempts = maxRetryAttempts;
    }
    
    public int getCommandTimeoutMinutes() {
        return commandTimeoutMinutes;
    }
    
    public void setCommandTimeoutMinutes(int commandTimeoutMinutes) {
        this.commandTimeoutMinutes = commandTimeoutMinutes;
    }
    
    public int getThreadPoolSize() {
        return threadPoolSize;
    }
    
    public void setThreadPoolSize(int threadPoolSize) {
        this.threadPoolSize = threadPoolSize;
    }
    
    public boolean isEnableLogging() {
        return enableLogging;
    }
    
    public void setEnableLogging(boolean enableLogging) {
        this.enableLogging = enableLogging;
    }
    
    public boolean isShallowClone() {
        return shallowClone;
    }
    
    public void setShallowClone(boolean shallowClone) {
        this.shallowClone = shallowClone;
    }
    
    public boolean isSkipTests() {
        return skipTests;
    }
    
    public void setSkipTests(boolean skipTests) {
        this.skipTests = skipTests;
    }
    
    public Map<String, String> getEnvironmentVariables() {
        return environmentVariables;
    }
    
    public void setEnvironmentVariables(Map<String, String> environmentVariables) {
        this.environmentVariables = environmentVariables;
    }
    
    public void addEnvironmentVariable(String key, String value) {
        this.environmentVariables.put(key, value);
    }
    
    public Map<String, String> getCustomCommands() {
        return customCommands;
    }
    
    public void setCustomCommands(Map<String, String> customCommands) {
        this.customCommands = customCommands;
    }
    
    public void addCustomCommand(String key, String command) {
        this.customCommands.put(key, command);
    }
    
    public String getCustomCommand(String key) {
        return customCommands.get(key);
    }
    
    /**
     * Create a properties object from this configuration
     */
    public Properties toProperties() {
        Properties props = new Properties();
        
        props.setProperty("workspace.root", workspaceRoot.toString());
        props.setProperty("retry.max.attempts", String.valueOf(maxRetryAttempts));
        props.setProperty("command.timeout.minutes", String.valueOf(commandTimeoutMinutes));
        props.setProperty("thread.pool.size", String.valueOf(threadPoolSize));
        props.setProperty("logging.enabled", String.valueOf(enableLogging));
        props.setProperty("git.shallow.clone", String.valueOf(shallowClone));
        props.setProperty("build.skip.tests", String.valueOf(skipTests));
        
        // Add environment variables
        environmentVariables.forEach((key, value) -> props.setProperty("env." + key, value));
        
        // Add custom commands
        customCommands.forEach((key, value) -> props.setProperty("command." + key, value));
        
        return props;
    }
    
    /**
     * Create a default configuration for development
     */
    public static AutomationConfiguration createDevelopmentConfig() {
        AutomationConfiguration config = new AutomationConfiguration();
        config.setSkipTests(true);
        config.setShallowClone(true);
        config.setMaxRetryAttempts(2);
        config.setCommandTimeoutMinutes(5);
        return config;
    }
    
    /**
     * Create a default configuration for production
     */
    public static AutomationConfiguration createProductionConfig() {
        AutomationConfiguration config = new AutomationConfiguration();
        config.setSkipTests(false);
        config.setShallowClone(false);
        config.setMaxRetryAttempts(3);
        config.setCommandTimeoutMinutes(15);
        return config;
    }
    
    @Override
    public String toString() {
        return "AutomationConfiguration{" +
                "workspaceRoot=" + workspaceRoot +
                ", maxRetryAttempts=" + maxRetryAttempts +
                ", commandTimeoutMinutes=" + commandTimeoutMinutes +
                ", threadPoolSize=" + threadPoolSize +
                ", enableLogging=" + enableLogging +
                ", shallowClone=" + shallowClone +
                ", skipTests=" + skipTests +
                ", environmentVariables=" + environmentVariables.size() + " vars" +
                ", customCommands=" + customCommands.size() + " commands" +
                '}';
    }
}