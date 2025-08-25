package com.github.automation;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.*;
import java.util.regex.Pattern;

/**
 * AI Agent for automating GitHub repository cloning, dependency installation,
 * and environment setup with robust error handling.
 */
public class GitHubAutomationAgent {
    private static final Logger LOGGER = Logger.getLogger(GitHubAutomationAgent.class.getName());
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final int COMMAND_TIMEOUT_MINUTES = 10;
    
    private final Path workspaceRoot;
    private final ExecutorService executor;
    private final Map<String, String> environmentVariables;
    
    public GitHubAutomationAgent(String workspaceRoot) {
        this.workspaceRoot = Paths.get(workspaceRoot).toAbsolutePath();
        this.executor = Executors.newFixedThreadPool(4);
        this.environmentVariables = new HashMap<>(System.getenv());
        
        setupLogging();
        initializeWorkspace();
    }
    
    private void setupLogging() {
        Logger rootLogger = Logger.getLogger("");
        Handler consoleHandler = new ConsoleHandler();
        consoleHandler.setFormatter(new SimpleFormatter() {
            @Override
            public String format(LogRecord record) {
                return String.format("[%1$tF %1$tT] [%2$s] %3$s %n",
                    new Date(record.getMillis()),
                    record.getLevel(),
                    record.getMessage());
            }
        });
        rootLogger.addHandler(consoleHandler);
        rootLogger.setLevel(Level.INFO);
    }
    
    private void initializeWorkspace() {
        try {
            Files.createDirectories(workspaceRoot);
            LOGGER.info("Initialized workspace at: " + workspaceRoot);
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize workspace", e);
        }
    }
    
    /**
     * Main automation method that handles the complete setup process
     */
    public AutomationResult automateSetup(String repoUrl, String branch) {
        long startTime = System.currentTimeMillis();
        AutomationResult result = new AutomationResult(repoUrl);
        
        try {
            LOGGER.info("Starting automation for repository: " + repoUrl);
            
            // Step 1: Clone repository
            Path repoPath = cloneRepository(repoUrl, branch);
            result.setRepoPath(repoPath);
            
            // Step 2: Detect project type and dependencies
            ProjectInfo projectInfo = analyzeProject(repoPath);
            result.setProjectInfo(projectInfo);
            
            // Step 3: Setup environment
            setupEnvironment(repoPath, projectInfo);
            
            // Step 4: Install dependencies
            installDependencies(repoPath, projectInfo);
            
            // Step 5: Validate setup
            validateSetup(repoPath, projectInfo);
            
            result.setSuccess(true);
            result.setExecutionTime(System.currentTimeMillis() - startTime);
            
            LOGGER.info("Automation completed successfully in " + 
                       (result.getExecutionTime() / 1000.0) + " seconds");
            
        } catch (Exception e) {
            result.setSuccess(false);
            result.setError(e.getMessage());
            result.setExecutionTime(System.currentTimeMillis() - startTime);
            LOGGER.severe("Automation failed: " + e.getMessage());
        }
        
        return result;
    }
    
    private Path cloneRepository(String repoUrl, String branch) throws IOException, InterruptedException {
        String repoName = extractRepoName(repoUrl);
        Path targetPath = workspaceRoot.resolve(repoName);
        
        // Remove existing directory if it exists
        if (Files.exists(targetPath)) {
            LOGGER.info("Removing existing directory: " + targetPath);
            deleteDirectory(targetPath);
        }
        
        List<String> command = new ArrayList<>();
        command.add("git");
        command.add("clone");
        
        if (branch != null && !branch.isEmpty()) {
            command.add("--branch");
            command.add(branch);
        }
        
        command.add("--depth");
        command.add("1"); // Shallow clone for faster cloning
        command.add(repoUrl);
        command.add(targetPath.toString());
        
        LOGGER.info("Cloning repository: " + String.join(" ", command));
        
        CommandResult result = executeCommandWithRetry(command, workspaceRoot);
        if (!result.isSuccess()) {
            throw new IOException("Failed to clone repository: " + result.getError());
        }
        
        LOGGER.info("Successfully cloned repository to: " + targetPath);
        return targetPath;
    }
    
    private String extractRepoName(String repoUrl) {
        // Extract repository name from URL
        String[] parts = repoUrl.split("/");
        String repoName = parts[parts.length - 1];
        if (repoName.endsWith(".git")) {
            repoName = repoName.substring(0, repoName.length() - 4);
        }
        return repoName;
    }
    
    private ProjectInfo analyzeProject(Path repoPath) throws IOException {
        ProjectInfo info = new ProjectInfo();
        
        LOGGER.info("Analyzing project structure at: " + repoPath);
        
        // Check for various project types
        if (Files.exists(repoPath.resolve("pom.xml"))) {
            info.setProjectType(ProjectType.MAVEN);
            info.setBuildFile("pom.xml");
        } else if (Files.exists(repoPath.resolve("build.gradle")) || 
                   Files.exists(repoPath.resolve("build.gradle.kts"))) {
            info.setProjectType(ProjectType.GRADLE);
            info.setBuildFile(Files.exists(repoPath.resolve("build.gradle")) ? 
                             "build.gradle" : "build.gradle.kts");
        } else if (Files.exists(repoPath.resolve("package.json"))) {
            info.setProjectType(ProjectType.NODE);
            info.setBuildFile("package.json");
        } else if (Files.exists(repoPath.resolve("requirements.txt")) || 
                   Files.exists(repoPath.resolve("setup.py")) ||
                   Files.exists(repoPath.resolve("pyproject.toml"))) {
            info.setProjectType(ProjectType.PYTHON);
            if (Files.exists(repoPath.resolve("requirements.txt"))) {
                info.setBuildFile("requirements.txt");
            } else if (Files.exists(repoPath.resolve("pyproject.toml"))) {
                info.setBuildFile("pyproject.toml");
            } else {
                info.setBuildFile("setup.py");
            }
        } else if (Files.exists(repoPath.resolve("Cargo.toml"))) {
            info.setProjectType(ProjectType.RUST);
            info.setBuildFile("Cargo.toml");
        } else if (Files.exists(repoPath.resolve("go.mod"))) {
            info.setProjectType(ProjectType.GO);
            info.setBuildFile("go.mod");
        } else {
            info.setProjectType(ProjectType.UNKNOWN);
            LOGGER.warning("Unknown project type, will attempt generic setup");
        }
        
        // Detect additional configurations
        detectAdditionalConfigs(repoPath, info);
        
        LOGGER.info("Detected project type: " + info.getProjectType());
        return info;
    }
    
    private void detectAdditionalConfigs(Path repoPath, ProjectInfo info) throws IOException {
        // Check for Docker
        if (Files.exists(repoPath.resolve("Dockerfile")) || 
            Files.exists(repoPath.resolve("docker-compose.yml"))) {
            info.setHasDocker(true);
        }
        
        // Check for environment files
        if (Files.exists(repoPath.resolve(".env.example"))) {
            info.setHasEnvExample(true);
        }
        
        // Check for CI/CD configurations
        if (Files.exists(repoPath.resolve(".github"))) {
            info.setHasGithubActions(true);
        }
        
        // Check for README with setup instructions
        List<String> readmeFiles = Arrays.asList("README.md", "README.rst", "README.txt");
        for (String readme : readmeFiles) {
            if (Files.exists(repoPath.resolve(readme))) {
                info.setReadmeFile(readme);
                break;
            }
        }
    }
    
    private void setupEnvironment(Path repoPath, ProjectInfo projectInfo) throws IOException, InterruptedException {
        LOGGER.info("Setting up environment for project type: " + projectInfo.getProjectType());
        
        // Copy environment file if example exists
        if (projectInfo.isHasEnvExample()) {
            Path envExample = repoPath.resolve(".env.example");
            Path envFile = repoPath.resolve(".env");
            
            if (!Files.exists(envFile)) {
                Files.copy(envExample, envFile);
                LOGGER.info("Created .env file from .env.example");
            }
        }
        
        // Project-specific environment setup
        switch (projectInfo.getProjectType()) {
            case NODE:
                setupNodeEnvironment(repoPath);
                break;
            case PYTHON:
                setupPythonEnvironment(repoPath);
                break;
            case JAVA:
            case MAVEN:
            case GRADLE:
                setupJavaEnvironment(repoPath);
                break;
            default:
                LOGGER.info("No specific environment setup required for: " + projectInfo.getProjectType());
        }
    }
    
    private void setupNodeEnvironment(Path repoPath) throws IOException, InterruptedException {
        // Check Node.js version requirements
        if (Files.exists(repoPath.resolve(".nvmrc"))) {
            LOGGER.info("Found .nvmrc file, checking Node.js version");
            // Could implement nvm use logic here
        }
        
        // Ensure npm/yarn is available
        CommandResult npmCheck = executeCommand(Arrays.asList("npm", "--version"), repoPath);
        if (!npmCheck.isSuccess()) {
            throw new IOException("npm is not installed or not available in PATH");
        }
        
        LOGGER.info("Node.js environment ready");
    }
    
    private void setupPythonEnvironment(Path repoPath) throws IOException, InterruptedException {
        // Create virtual environment
        Path venvPath = repoPath.resolve("venv");
        
        if (!Files.exists(venvPath)) {
            LOGGER.info("Creating Python virtual environment");
            
            List<String> createVenvCommand = Arrays.asList("python", "-m", "venv", "venv");
            CommandResult result = executeCommandWithRetry(createVenvCommand, repoPath);
            
            if (!result.isSuccess()) {
                // Try with python3
                createVenvCommand = Arrays.asList("python3", "-m", "venv", "venv");
                result = executeCommandWithRetry(createVenvCommand, repoPath);
                
                if (!result.isSuccess()) {
                    throw new IOException("Failed to create Python virtual environment: " + result.getError());
                }
            }
            
            LOGGER.info("Python virtual environment created successfully");
        }
    }
    
    private void setupJavaEnvironment(Path repoPath) throws IOException, InterruptedException {
        // Check Java version
        CommandResult javaCheck = executeCommand(Arrays.asList("java", "-version"), repoPath);
        if (!javaCheck.isSuccess()) {
            throw new IOException("Java is not installed or not available in PATH");
        }
        
        LOGGER.info("Java environment ready");
    }
    
    private void installDependencies(Path repoPath, ProjectInfo projectInfo) throws IOException, InterruptedException {
        LOGGER.info("Installing dependencies for project type: " + projectInfo.getProjectType());
        
        switch (projectInfo.getProjectType()) {
            case MAVEN:
                installMavenDependencies(repoPath);
                break;
            case GRADLE:
                installGradleDependencies(repoPath);
                break;
            case NODE:
                installNodeDependencies(repoPath);
                break;
            case PYTHON:
                installPythonDependencies(repoPath, projectInfo);
                break;
            case RUST:
                installRustDependencies(repoPath);
                break;
            case GO:
                installGoDependencies(repoPath);
                break;
            default:
                LOGGER.info("No dependency installation required for: " + projectInfo.getProjectType());
        }
    }
    
    private void installMavenDependencies(Path repoPath) throws IOException, InterruptedException {
        LOGGER.info("Installing Maven dependencies");
        
        List<String> command = Arrays.asList("mvn", "clean", "compile", "-DskipTests");
        CommandResult result = executeCommandWithRetry(command, repoPath);
        
        if (!result.isSuccess()) {
            throw new IOException("Failed to install Maven dependencies: " + result.getError());
        }
        
        LOGGER.info("Maven dependencies installed successfully");
    }
    
    private void installGradleDependencies(Path repoPath) throws IOException, InterruptedException {
        LOGGER.info("Installing Gradle dependencies");
        
        // Use gradle wrapper if available, otherwise use system gradle
        String gradleCommand = Files.exists(repoPath.resolve("gradlew")) ? "./gradlew" : "gradle";
        
        List<String> command = Arrays.asList(gradleCommand, "build", "-x", "test");
        CommandResult result = executeCommandWithRetry(command, repoPath);
        
        if (!result.isSuccess()) {
            throw new IOException("Failed to install Gradle dependencies: " + result.getError());
        }
        
        LOGGER.info("Gradle dependencies installed successfully");
    }
    
    private void installNodeDependencies(Path repoPath) throws IOException, InterruptedException {
        LOGGER.info("Installing Node.js dependencies");
        
        // Use yarn if yarn.lock exists, otherwise use npm
        String packageManager = Files.exists(repoPath.resolve("yarn.lock")) ? "yarn" : "npm";
        String installCommand = packageManager.equals("yarn") ? "install" : "install";
        
        List<String> command = Arrays.asList(packageManager, installCommand);
        CommandResult result = executeCommandWithRetry(command, repoPath);
        
        if (!result.isSuccess()) {
            throw new IOException("Failed to install Node.js dependencies: " + result.getError());
        }
        
        LOGGER.info("Node.js dependencies installed successfully");
    }
    
    private void installPythonDependencies(Path repoPath, ProjectInfo projectInfo) throws IOException, InterruptedException {
        LOGGER.info("Installing Python dependencies");
        
        // Activate virtual environment and install dependencies
        String pythonExecutable = getPythonExecutable(repoPath);
        String pipExecutable = getPipExecutable(repoPath);
        
        if ("requirements.txt".equals(projectInfo.getBuildFile())) {
            List<String> command = Arrays.asList(pipExecutable, "install", "-r", "requirements.txt");
            CommandResult result = executeCommandWithRetry(command, repoPath);
            
            if (!result.isSuccess()) {
                throw new IOException("Failed to install Python dependencies: " + result.getError());
            }
        } else if ("setup.py".equals(projectInfo.getBuildFile())) {
            List<String> command = Arrays.asList(pipExecutable, "install", "-e", ".");
            CommandResult result = executeCommandWithRetry(command, repoPath);
            
            if (!result.isSuccess()) {
                throw new IOException("Failed to install Python dependencies: " + result.getError());
            }
        }
        
        LOGGER.info("Python dependencies installed successfully");
    }
    
    private void installRustDependencies(Path repoPath) throws IOException, InterruptedException {
        LOGGER.info("Installing Rust dependencies");
        
        List<String> command = Arrays.asList("cargo", "build");
        CommandResult result = executeCommandWithRetry(command, repoPath);
        
        if (!result.isSuccess()) {
            throw new IOException("Failed to install Rust dependencies: " + result.getError());
        }
        
        LOGGER.info("Rust dependencies installed successfully");
    }
    
    private void installGoDependencies(Path repoPath) throws IOException, InterruptedException {
        LOGGER.info("Installing Go dependencies");
        
        List<String> command = Arrays.asList("go", "mod", "download");
        CommandResult result = executeCommandWithRetry(command, repoPath);
        
        if (!result.isSuccess()) {
            throw new IOException("Failed to install Go dependencies: " + result.getError());
        }
        
        LOGGER.info("Go dependencies installed successfully");
    }
    
    private void validateSetup(Path repoPath, ProjectInfo projectInfo) throws IOException, InterruptedException {
        LOGGER.info("Validating project setup");
        
        switch (projectInfo.getProjectType()) {
            case MAVEN:
                validateMavenSetup(repoPath);
                break;
            case GRADLE:
                validateGradleSetup(repoPath);
                break;
            case NODE:
                validateNodeSetup(repoPath);
                break;
            case PYTHON:
                validatePythonSetup(repoPath);
                break;
            default:
                LOGGER.info("No specific validation required for: " + projectInfo.getProjectType());
        }
        
        LOGGER.info("Project setup validation completed successfully");
    }
    
    private void validateMavenSetup(Path repoPath) throws IOException, InterruptedException {
        List<String> command = Arrays.asList("mvn", "compile", "-q");
        CommandResult result = executeCommand(command, repoPath);
        
        if (!result.isSuccess()) {
            throw new IOException("Maven setup validation failed: " + result.getError());
        }
    }
    
    private void validateGradleSetup(Path repoPath) throws IOException, InterruptedException {
        String gradleCommand = Files.exists(repoPath.resolve("gradlew")) ? "./gradlew" : "gradle";
        List<String> command = Arrays.asList(gradleCommand, "compileJava", "-q");
        CommandResult result = executeCommand(command, repoPath);
        
        if (!result.isSuccess()) {
            throw new IOException("Gradle setup validation failed: " + result.getError());
        }
    }
    
    private void validateNodeSetup(Path repoPath) throws IOException, InterruptedException {
        // Check if node_modules exists and has content
        Path nodeModules = repoPath.resolve("node_modules");
        if (!Files.exists(nodeModules) || !Files.list(nodeModules).findAny().isPresent()) {
            throw new IOException("Node.js setup validation failed: node_modules not found or empty");
        }
    }
    
    private void validatePythonSetup(Path repoPath) throws IOException, InterruptedException {
        String pythonExecutable = getPythonExecutable(repoPath);
        List<String> command = Arrays.asList(pythonExecutable, "-c", "import sys; print('Python setup OK')");
        CommandResult result = executeCommand(command, repoPath);
        
        if (!result.isSuccess()) {
            throw new IOException("Python setup validation failed: " + result.getError());
        }
    }
    
    private CommandResult executeCommandWithRetry(List<String> command, Path workingDir) 
            throws IOException, InterruptedException {
        CommandResult result = null;
        
        for (int attempt = 1; attempt <= MAX_RETRY_ATTEMPTS; attempt++) {
            result = executeCommand(command, workingDir);
            
            if (result.isSuccess()) {
                return result;
            }
            
            if (attempt < MAX_RETRY_ATTEMPTS) {
                LOGGER.warning("Command failed (attempt " + attempt + "/" + MAX_RETRY_ATTEMPTS + 
                              "): " + String.join(" ", command) + ". Retrying...");
                Thread.sleep(2000 * attempt); // Exponential backoff
            }
        }
        
        return result;
    }
    
    private CommandResult executeCommand(List<String> command, Path workingDir) 
            throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(workingDir.toFile());
        pb.environment().putAll(environmentVariables);
        
        StringBuilder output = new StringBuilder();
        StringBuilder error = new StringBuilder();
        
        Process process = pb.start();
        
        // Handle process output and error streams
        CompletableFuture<Void> outputFuture = CompletableFuture.runAsync(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    LOGGER.fine("OUTPUT: " + line);
                }
            } catch (IOException e) {
                LOGGER.warning("Error reading process output: " + e.getMessage());
            }
        }, executor);
        
        CompletableFuture<Void> errorFuture = CompletableFuture.runAsync(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    error.append(line).append("\n");
                    LOGGER.fine("ERROR: " + line);
                }
            } catch (IOException e) {
                LOGGER.warning("Error reading process error stream: " + e.getMessage());
            }
        }, executor);
        
        boolean finished = process.waitFor(COMMAND_TIMEOUT_MINUTES, TimeUnit.MINUTES);
        
        if (!finished) {
            process.destroyForcibly();
            return new CommandResult(false, "", "Command timed out after " + COMMAND_TIMEOUT_MINUTES + " minutes");
        }
        
        // Wait for output streams to be fully read
        try {
            CompletableFuture.allOf(outputFuture, errorFuture).get(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            LOGGER.warning("Timeout waiting for command output: " + e.getMessage());
        }
        
        int exitCode = process.exitValue();
        boolean success = exitCode == 0;
        
        return new CommandResult(success, output.toString(), error.toString());
    }
    
    private String getPythonExecutable(Path repoPath) {
        Path venvPath = repoPath.resolve("venv");
        if (Files.exists(venvPath)) {
            // Check for Windows or Unix-like systems
            Path windowsPython = venvPath.resolve("Scripts").resolve("python.exe");
            Path unixPython = venvPath.resolve("bin").resolve("python");
            
            if (Files.exists(windowsPython)) {
                return windowsPython.toString();
            } else if (Files.exists(unixPython)) {
                return unixPython.toString();
            }
        }
        
        return "python"; // Fall back to system python
    }
    
    private String getPipExecutable(Path repoPath) {
        Path venvPath = repoPath.resolve("venv");
        if (Files.exists(venvPath)) {
            // Check for Windows or Unix-like systems
            Path windowsPip = venvPath.resolve("Scripts").resolve("pip.exe");
            Path unixPip = venvPath.resolve("bin").resolve("pip");
            
            if (Files.exists(windowsPip)) {
                return windowsPip.toString();
            } else if (Files.exists(unixPip)) {
                return unixPip.toString();
            }
        }
        
        return "pip"; // Fall back to system pip
    }
    
    private void deleteDirectory(Path directory) throws IOException {
        if (Files.exists(directory)) {
            Files.walk(directory)
                .sorted((a, b) -> b.compareTo(a)) // Delete files before directories
                .forEach(path -> {
                    try {
                        Files.delete(path);
                    } catch (IOException e) {
                        LOGGER.warning("Failed to delete: " + path + " - " + e.getMessage());
                    }
                });
        }
    }
    
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    
    // Main method for testing
    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java GitHubAutomationAgent <repository_url> [branch]");
            System.exit(1);
        }
        
        String repoUrl = args[0];
        String branch = args.length > 1 ? args[1] : null;
        String workspace = System.getProperty("user.home") + "/github-automation-workspace";
        
        GitHubAutomationAgent agent = new GitHubAutomationAgent(workspace);
        
        try {
            AutomationResult result = agent.automateSetup(repoUrl, branch);
            
            System.out.println("\n=== Automation Result ===");
            System.out.println("Repository: " + result.getRepoUrl());
            System.out.println("Success: " + result.isSuccess());
            System.out.println("Execution Time: " + (result.getExecutionTime() / 1000.0) + " seconds");
            
            if (result.getRepoPath() != null) {
                System.out.println("Project Path: " + result.getRepoPath());
            }
            
            if (result.getProjectInfo() != null) {
                System.out.println("Project Type: " + result.getProjectInfo().getProjectType());
                System.out.println("Build File: " + result.getProjectInfo().getBuildFile());
            }
            
            if (!result.isSuccess() && result.getError() != null) {
                System.err.println("Error: " + result.getError());
            }
            
        } finally {
            agent.shutdown();
        }
    }
}