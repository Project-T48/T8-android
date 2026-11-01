package com.project_t48.t8.res;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The application no longer knows the external resource server (its upload script and its two static
 * hosts) that HiF's own resource server replaced: files are uploaded to, and read from, the HiF base the user
 * picked in the settings, and nothing else.
 *
 * <p>The test reads the sources and resources as files and looks for the names that served to reach the
 * old server: the string resources that held its address and its script, the script itself, and its
 * host names. A new reference to any of them fails here, whatever the file type (code, resources,
 * manifest, shrinker rules).
 */
public class NoLegacyResourceServerTest {

    /**
     * The names written in pieces, so that this file does not carry the very names it forbids elsewhere.
     */
    private static final String[] LEGACY = {
            "url_first" + "_contact", "entrySql" + "uploadFileUser", "Upload" + "FileUser",
            "ressource" + "-user", "ressource" + "-default", "ressource" + "-common"};

    /**
     * File types that can carry an address: code, resources, manifest, rules.
     */
    private static final String[] EXTENSIONS = {".java", ".xml", ".pro", ".gradle", ".properties"};

    private static boolean scanned(Path file) {
        final String name = file.toString();
        for (String extension : EXTENSIONS) {
            if (name.endsWith(extension)) return true;
        }
        return false;
    }

    @Test
    public void noSourceOrResourceNamesTheOldServer() throws IOException {
        final Path main = StringResourcesTest.module().toAbsolutePath();
        final List<String> found = new ArrayList<>();
        // src/main, and the module's build and shrinker files next to it
        final Path module = main.getParent().getParent();
        final List<Path> roots = new ArrayList<>();
        roots.add(main);
        for (String extra : new String[]{"build.gradle", "proguard-rules.pro"}) {
            roots.add(module.resolve(extra));
        }

        for (Path root : roots) {
            final List<Path> files = Files.isDirectory(root)
                    ? StringResourcesTest.files(root, "")
                    : Files.isRegularFile(root) ? List.of(root) : List.of();
            for (Path file : files) {
                if (!scanned(file)) continue;
                final String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                for (String name : LEGACY) {
                    if (content.contains(name)) found.add(module.relativize(file) + " -> " + name);
                }
            }
        }
        assertTrue("references to the old resource server in: " + found, found.isEmpty());
    }

    @Test
    public void theDeletedAddressFileIsNotBack() {
        final Path url = StringResourcesTest.module().resolve("res/values/url.xml");
        assertTrue("res/values/url.xml held only the old server's address and script", !Files.exists(url));
    }
}
