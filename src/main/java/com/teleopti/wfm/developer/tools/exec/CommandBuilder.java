package com.teleopti.wfm.developer.tools.exec;

import com.teleopti.wfm.developer.tools.config.ActionDef;
import com.teleopti.wfm.developer.tools.config.ConfigLocator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Turns an action into the command line that runs it. No IDE dependencies, so it can be unit tested. */
public final class CommandBuilder {

    private CommandBuilder() {
    }

    /**
     * @param root      the repo root
     * @param scriptDir where script files are written
     * @param cmdExe    path to cmd.exe
     */
    public static LaunchPlan build(ActionDef action, Path root, Path scriptDir, String cmdExe) {
        Path workDir = workDir(action, root);
        Map<String, String> env = Map.of("REPO_ROOT", root.toString());

        // "start" opens a new console window. Its first quoted argument is the window title.
        List<String> command = new ArrayList<>(List.of(cmdExe, "/c", "start", quoteTitle(action.text())));

        if (action.script() != null) {
            Path scriptFile = scriptDir.resolve(fileName(action.id()) + ".bat");
            String content = action.script()
                    .replace("%Repo%", root.toString())
                    .replace("%PluginTemp%", ConfigLocator.LEGACY_NAME)
                    // cmd misreads labels/GOTO in files without CRLF line endings
                    .replace("\r\n", "\n").replace("\n", "\r\n");
            // "start x.bat" runs the script with "cmd /k": the window stays open unless the script ends with EXIT.
            command.add(scriptFile.toString());
            return new LaunchPlan(command, workDir, env, scriptFile, content);
        }

        // An empty run list just opens a console in the working directory.
        List<String> run = action.run() == null ? List.of() : action.run();
        if (!run.isEmpty()) {
            command.add(resolveExecutable(run.get(0), root));
            command.addAll(run.subList(1, run.size()));
        }
        return new LaunchPlan(command, workDir, env, null, null);
    }

    static Path workDir(ActionDef action, Path root) {
        String dir = action.directory();
        return dir == null || dir.isBlank() ? root : root.resolve(dir).normalize();
    }

    /** A relative path that exists in the repo is made absolute; anything else (like "yarn") is left for PATH lookup. */
    static String resolveExecutable(String executable, Path root) {
        try {
            Path path = Path.of(executable);
            if (!path.isAbsolute() && Files.exists(root.resolve(path))) {
                return root.resolve(path).toString();
            }
        } catch (RuntimeException ignored) {
            // not a valid path, e.g. contains characters like '<'
        }
        return executable;
    }

    /** "start" treats its first argument as the title only if it is quoted, so always quote it. */
    static String quoteTitle(String title) {
        return "\"" + (title == null ? "" : title.replace("\"", "")) + "\"";
    }

    static String fileName(String id) {
        String name = id.replaceAll("[^A-Za-z0-9._-]", "_");
        return name.isEmpty() ? "action" : name;
    }
}
