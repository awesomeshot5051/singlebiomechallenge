package com.awesomeshot5051.singlebiome.Utilities.preset;

import com.awesomeshot5051.singlebiome.Main.*;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;

/**
 * Opens the operating system's own "open file" window. Minecraft 26.4 ships no file dialog library, so this asks the
 * desktop: Explorer's dialog on Windows, the Finder dialog on macOS, and zenity or kdialog on Linux.
 * Everything runs on a background thread; the result is handed back through the callback (null if cancelled or unavailable).
 */
public final class FileChooser {

    private FileChooser() {
    }

    /** Opens the dialog in {@code startFolder}, for .json files; {@code onResult} runs on the calling thread's executor. */
    public static void pickJson(Path startFolder, Executor executor, Consumer<Path> onResult, Consumer<String> onProblem) {
        Thread thread = new Thread(() -> {
            try {
                Path picked = pick(startFolder);
                executor.execute(() -> onResult.accept(picked));
            } catch (Exception e) {
                SingleBiomeChallenge.LOGGER.warn("Could not open a file dialog", e);
                executor.execute(() -> onProblem.accept(e.getMessage() == null ? "no file dialog available" : e.getMessage()));
            }
        }, "SingleBiomeChallenge-file-dialog");
        thread.setDaemon(true);
        thread.start();
    }

    /** Opens the folder dialog in {@code startFolder}; same threading as {@link #pickJson}. */
    public static void pickFolder(Path startFolder, Executor executor, Consumer<Path> onResult, Consumer<String> onProblem) {
        Thread thread = new Thread(() -> {
            try {
                Path picked = pickDirectory(startFolder);
                executor.execute(() -> onResult.accept(picked));
            } catch (Exception e) {
                SingleBiomeChallenge.LOGGER.warn("Could not open a folder dialog", e);
                executor.execute(() -> onProblem.accept(e.getMessage() == null ? "no folder dialog available" : e.getMessage()));
            }
        }, "SingleBiomeChallenge-folder-dialog");
        thread.setDaemon(true);
        thread.start();
    }

    private static Path pickDirectory(Path startFolder) throws IOException, InterruptedException {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        Files.createDirectories(startFolder);
        String folder = startFolder.toAbsolutePath().toString();
        if (os.contains("win")) {
            String script = "Add-Type -AssemblyName System.Windows.Forms; "
                    + "$f = New-Object System.Windows.Forms.FolderBrowserDialog; "
                    + "$f.SelectedPath = '" + folder.replace("'", "''") + "'; "
                    + "if ($f.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK) { [Console]::Out.Write($f.SelectedPath) }";
            return run(List.of("powershell", "-NoProfile", "-STA", "-Command", script));
        }
        if (os.contains("mac")) {
            return run(List.of("osascript", "-e", "POSIX path of (choose folder with prompt \"Choose where to save the preset\" default location POSIX file \""
                    + folder.replace("\"", "") + "\")"));
        }
        List<List<String>> candidates = List.of(
                List.of("zenity", "--file-selection", "--directory", "--title=Choose where to save the preset", "--filename=" + folder + "/"),
                List.of("kdialog", "--getexistingdirectory", folder));
        IOException last = null;
        for (List<String> command : candidates) {
            try {
                return run(command);
            } catch (IOException e) {
                last = e;
            }
        }
        throw new IOException("no folder dialog found (install zenity or kdialog), type the path instead", last);
    }

    /** Simple executor type so this class does not depend on Minecraft's. */
    public interface Executor {
        void execute(Runnable runnable);
    }

    private static Path pick(Path startFolder) throws IOException, InterruptedException {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String folder = startFolder.toAbsolutePath().toString();
        Files.createDirectories(startFolder);

        if (os.contains("win")) {
            String script = "Add-Type -AssemblyName System.Windows.Forms; "
                    + "$f = New-Object System.Windows.Forms.OpenFileDialog; "
                    + "$f.Filter = 'Single Biome Challenge presets (*.json)|*.json|All files (*.*)|*.*'; "
                    + "$f.InitialDirectory = '" + folder.replace("'", "''") + "'; "
                    + "if ($f.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK) { [Console]::Out.Write($f.FileName) }";
            return run(List.of("powershell", "-NoProfile", "-STA", "-Command", script));
        }
        if (os.contains("mac")) {
            String script = "POSIX path of (choose file with prompt \"Choose a Single Biome Challenge preset\" default location POSIX file \""
                    + folder.replace("\"", "") + "\")";
            return run(List.of("osascript", "-e", script));
        }
        // Linux and others: try the common desktop dialogs in turn.
        List<List<String>> candidates = List.of(
                List.of("zenity", "--file-selection", "--title=Choose a Single Biome Challenge preset", "--filename=" + folder + "/", "--file-filter=Presets | *.json"),
                List.of("kdialog", "--getopenfilename", folder, "*.json|Single Biome Challenge presets"));
        IOException last = null;
        for (List<String> command : candidates) {
            try {
                return run(command);
            } catch (IOException e) {
                last = e; // that program is not installed; try the next
            }
        }
        throw new IOException("no file dialog found (install zenity or kdialog), type the path instead", last);
    }

    /** Runs the dialog program; returns the chosen file or null when the dialog was cancelled. */
    private static Path run(List<String> command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command).redirectErrorStream(false).start();
        String output;
        try (var in = process.getInputStream()) {
            output = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
        }
        process.waitFor();
        if (output.isEmpty()) return null;
        String line = output.lines().findFirst().orElse("").trim();
        return line.isEmpty() ? null : Path.of(line);
    }
}
