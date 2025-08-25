package com.github.automation;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.logging.Logger;

/**
 * Command Line Interface for the GitHub Automation Agent
 * Provides a user-friendly CLI with various options and commands
 */
public class GitHubAutomationCLI {
    private static final Logger LOGGER = Logger.getLogger(GitHubAutomationCLI.class.getName());
    private static final String VERSION = "1.0.0";
    private static final String APP_NAME = "GitHub Automation Agent";
    
    private AutomationConfiguration config;
    private GitHubAutomationAgent agent;
    
    public static void main(String[] args) {
        GitHubAutomationCLI cli = new GitHubAutomationCLI();
        cli.run(args);
    }
    
    public void run(String[] args) {
        try {
            if (args.length == 0) {
                printHelp();
                return;
            }
            
            CommandLineArgs parsedArgs = parseArguments(args);
            
            if (parsedArgs.isHelp()) {
                printHelp();
                return;
            }
            
            if (parsedArgs.isVersion()) {
                printVersion();
                return;
            }
            
            if (parsedArgs.getRepoUrl() == null || parsedArgs.getRepoUrl().isEmpty()) {
                System.err.println("Error: Repository URL is required");
                printUsage();
                System.exit(1);
            }
            
            // Initialize configuration
            initializeConfiguration(parsedArgs);
            
            // Create and run agent
            agent = new GitHubAutomationAgent(config.getWorkspaceRoot().toString());
            
            System.out.println("Starting " + APP_NAME + " v" + VERSION);
            System.out.println("Repository: " + parsedArgs.getRepoUrl());
            System.out.println("Workspace: " + config.getWorkspaceRoot());
            System.out.println();
            
            AutomationResult result = agent.automateSetup(parsedArgs.getRepoUrl(), parsedArgs.getBranch());
            
            // Print results
            printResults(result, parsedArgs.isVerbose());
            
            // Exit with appropriate code
            System.exit(result.isSuccess() ? 0 : 1);
            
        } catch (Exception e) {
            System.err.println("Fatal error: " + e.getMessage());
            if (LOGGER.isLoggable(java.util.logging.Level.FINE)) {
                e.printStackTrace();
            }
            System.exit(1);
        } finally {
            if (agent != null) {
                agent.shutdown();
            }
        }
    }
    
    private CommandLineArgs parseArguments(String[] args) {
        CommandLineArgs parsedArgs = new CommandLineArgs();
        
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            
            switch (arg) {
                case "-h":
                case "--help":
                    parsedArgs.setHelp(true);
                    break;
                    
                case "-v":
                case "--version":
                    parsedArgs.setVersion(true);
                    break;
                    
                case "--verbose":
                    parsedArgs.setVerbose(true);
                    break;
                    
                case "-b":
                case "--branch":
                    if (i + 1 < args.length) {
                        parsedArgs.setBranch(args[++i]);
                    } else {
                        throw new IllegalArgumentException("Branch name required after " + arg);
                    }
                    break;
                    
                case "-w":
                case "--workspace":
                    if (i + 1 < args.length) {
                        parsedArgs.setWorkspace(args[++i]);
                    } else {
                        throw new IllegalArgumentException("Workspace path required after " + arg);
                    }
                    break;
                    
                case "-c":
                case "--config":
                    if (i + 1 < args.length) {
                        parsedArgs.setConfigFile(args[++i]);
                    } else {
                        throw new IllegalArgumentException("Config file path required after " + arg);
                    }
                    break;
                    
                case "--skip-tests":
                    parsedArgs.setSkipTests(true);
                    break;
                    
                case "--shallow":
                    parsedArgs.setShallowClone(true);
                    break;
                    
                case "--retry":
                    if (i + 1 < args.length) {
                        try {
                            parsedArgs.setMaxRetries(Integer.parseInt(args[++i]));
                        } catch (NumberFormatException e) {
                            throw new IllegalArgumentException("Invalid retry count: " + args[i]);
                        }
                    } else {
                        throw new IllegalArgumentException("Retry count required after " + arg);
                    }
                    break;
                    
                case "--timeout":
                    if (i + 1 < args.length) {
                        try {
                            parsedArgs.setTimeoutMinutes(Integer.parseInt(args[++i]));
                        } catch (NumberFormatException e) {
                            throw new IllegalArgumentException("Invalid timeout: " + args[i]);
                        }
                    } else {
                        throw new IllegalArgumentException("Timeout value required after " + arg);
                    }
                    break;
                    
                default:
                    if (arg.startsWith("-")) {
                        throw new IllegalArgumentException("Unknown option: " + arg);
                    } else if (parsedArgs.getRepoUrl() == null) {
                        parsedArgs.setRepoUrl(arg);
                    } else {
                        throw new IllegalArgumentException("Multiple repository URLs not supported: " + arg);
                    }
                    break;
            }
        }
        
        return parsedArgs;
    }
    
    private void initializeConfiguration(CommandLineArgs args) throws IOException {
        // Start with default configuration
        config = new AutomationConfiguration();
        
        // Load from config file if specified
        if (args.getConfigFile() != null) {
            loadConfigFromFile(args.getConfigFile());
        }
        
        // Override with command line arguments
        if (args.getWorkspace() != null) {
            config.setWorkspaceRoot(args.getWorkspace());
        }
        
        if (args.getMaxRetries() != null) {
            config.setMaxRetryAttempts(args.getMaxRetries());
        }
        
        if (args.getTimeoutMinutes() != null) {
            config.setCommandTimeoutMinutes(args.getTimeoutMinutes());
        }
        
        if (args.isSkipTests() != null) {
            config.setSkipTests(args.isSkipTests());
        }
        
        if (args.isShallowClone() != null) {
            config.setShallowClone(args.isShallowClone());
        }
    }
    
    private void loadConfigFromFile(String configFilePath) throws IOException {
        Path configPath = Paths.get(configFilePath);
        
        if (!Files.exists(configPath)) {
            throw new FileNotFoundException("Config file not found: " + configFilePath);
        }
        
        Properties props = new Properties();
        try (InputStream input = Files.newInputStream(configPath)) {
            props.load(input);
        }
        
        config = new AutomationConfiguration(props);
        System.out.println("Loaded configuration from: " + configFilePath);
    }
    
    private void printResults(AutomationResult result, boolean verbose) {
        System.out.println("=".repeat(60));
        System.out.println("AUTOMATION RESULTS");
        System.out.println("=".repeat(60));
        
        System.out.printf("Repository: %s%n", result.getRepoUrl());
        System.out.printf("Status: %s%n", result.isSuccess() ? "✓ SUCCESS" : "✗ FAILED");
        System.out.printf("Execution Time: %.2f seconds%n", result.getExecutionTimeInSeconds());
        
        if (result.getRepoPath() != null) {
            System.out.printf("Project Path: %s%n", result.getRepoPath());
        }
        
        if (result.getProjectInfo() != null) {
            ProjectInfo info = result.getProjectInfo();
            System.out.printf("Project Type: %s%n", info.getProjectType());
            
            if (info.getBuildFile() != null) {
                System.out.printf("Build File: %s%n", info.getBuildFile());
            }
            
            if (verbose) {
                System.out.printf("Has Docker: %s%n", info.isHasDocker() ? "Yes" : "No");
                System.out.printf("Has Environment Example: %s%n", info.isHasEnvExample() ? "Yes" : "No");
                System.out.printf("Has GitHub Actions: %s%n", info.isHasGithubActions() ? "Yes" : "No");
                
                if (info.getReadmeFile() != null) {
                    System.out.printf("README File: %s%n", info.getReadmeFile());
                }
            }
        }
        
        if (result.hasWarnings()) {
            System.out.println("\nWarnings:");
            result.getWarnings().forEach(warning -> System.out.println("  ⚠ " + warning));
        }
        
        if (!result.isSuccess() && result.getError() != null) {
            System.out.println("\nError Details:");
            System.out.println("  " + result.getError());
        }
        
        if (verbose && !result.getLogs().isEmpty()) {
            System.out.println("\nDetailed Logs:");
            result.getLogs().forEach(log -> System.out.println("  " + log));
        }
        
        System.out.println("=".repeat(60));
        
        if (result.isSuccess()) {
            System.out.println("🎉 Repository setup completed successfully!");
            if (result.getRepoPath() != null) {
                System.out.println("You can now work with the project at: " + result.getRepoPath());
            }
        } else {
            System.out.println("❌ Repository setup failed. Please check the error details above.");
        }
    }
    
    private void printVersion() {
        System.out.println(APP_NAME + " version " + VERSION);
        System.out.println("Java Runtime: " + System.getProperty("java.version"));
        System.out.println("Operating System: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
    }
    
    private void printHelp() {
        printVersion();
        System.out.println();
        printUsage();
        System.out.println();
        System.out.println("DESCRIPTION:");
        System.out.println("  Automates GitHub repository cloning, dependency installation, and environment setup");
        System.out.println("  with robust error handling