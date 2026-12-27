package io.github.inpercima.craftcontrol;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class ScriptRunner {
    private final Path config;
    private final AtomicBoolean running = new AtomicBoolean();

    public ScriptRunner(Path config) {
        this.config = config;
    }

    public boolean isRunning() {
        return running.get();
    }

    public void run(String name, Consumer<String> completed) throws IOException {
        if (!name.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid script name.");
        }
        Properties scripts = new Properties();
        try (Reader reader = Files.newBufferedReader(config)) {
            scripts.load(reader);
        }
        String configured = scripts.getProperty(name);
        if (configured == null || configured.isBlank()) {
            throw new IllegalArgumentException("Unknown script: " + name);
        }
        Path script = Path.of(configured);
        if (!script.isAbsolute() || !Files.isRegularFile(script) || !Files.isExecutable(script)) {
            throw new IllegalArgumentException("Script must be an absolute path to an executable file.");
        }
        if (!running.compareAndSet(false, true)) {
            throw new IllegalStateException("A script is already running.");
        }
        Thread worker = new Thread(() -> {
            String result;
            try {
                Process process = new ProcessBuilder(script.toString())
                        .redirectOutput(ProcessBuilder.Redirect.INHERIT)
                        .redirectError(ProcessBuilder.Redirect.INHERIT)
                        .start();
                process.getOutputStream().close();
                int exitCode = process.waitFor();
                result = "Script " + name + " exited with code " + exitCode + ".";
            } catch (IOException e) {
                result = "Could not start script " + name + ": " + e.getMessage();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                result = "Script " + name + " was interrupted.";
            } finally {
                running.set(false);
            }
            completed.accept(result);
        }, "craft-control-script");
        worker.setDaemon(true);
        try {
            worker.start();
        } catch (RuntimeException | Error e) {
            running.set(false);
            throw e;
        }
    }
}
