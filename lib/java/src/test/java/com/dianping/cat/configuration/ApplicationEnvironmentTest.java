package com.dianping.cat.configuration;

import com.sun.nio.file.ExtendedOpenOption;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermissions;

import static org.junit.Assert.*;

public class ApplicationEnvironmentTest {
    private static final String LOCAL = "<config><servers><server ip='127.0.0.1'/></servers></config>";

    @Rule
    public final TemporaryFolder home = new TemporaryFolder();

    @Test
    public void cacheTakesPriorityExceptInDevelopment() throws Exception {
        write("client.xml", LOCAL);
        write("client_cache.xml", LOCAL.replace("127.0.0.1", "127.0.0.2"));
        assertEquals("127.0.0.2", serverIp(true));
        assertEquals("127.0.0.1", serverIp(false));
    }

    @Test(timeout = 5000)
    public void corruptCacheFallsBackEvenWhenDeletionIsDenied() throws Exception {
        write("client.xml", LOCAL);
        Path cache = write("client_cache.xml", "<config");
        if (File.separatorChar == '\\') {
            try (var lock = FileChannel.open(cache, StandardOpenOption.READ, ExtendedOpenOption.NOSHARE_DELETE)) {
                assertEquals("127.0.0.1", serverIp(true));
                assertTrue(Files.exists(cache));
            }
        } else {
            Path dir = cache.getParent();
            var original = Files.getPosixFilePermissions(dir);
            try {
                Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("r-x------"));
                assertEquals("127.0.0.1", serverIp(true));
            } finally {
                Files.setPosixFilePermissions(dir, original);
            }
        }
    }

    @Test
    public void unreadableConfigurationIsSkipped() throws Exception {
        Path file = write("client.xml", LOCAL);
        if (File.separatorChar == '\\') {
            try (var lock = FileChannel.open(file, StandardOpenOption.READ, ExtendedOpenOption.NOSHARE_READ)) {
                assertThrows(IOException.class, () -> Files.readString(file));
                assertNull(ApplicationEnvironment.loadLocalConfig(home.getRoot(), true));
            }
        } else {
            var original = Files.getPosixFilePermissions(file);
            try {
                Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("---------"));
                // A privileged process can still read a mode-000 file.
                if (Files.isReadable(file)) {
                    Files.delete(file);
                    Files.createDirectory(file);
                }
                assertThrows(IOException.class, () -> Files.readString(file));
                assertNull(ApplicationEnvironment.loadLocalConfig(home.getRoot(), true));
            } finally {
                Files.setPosixFilePermissions(file, original);
            }
        }
    }

    @Test
    public void missingMalformedAndEmptyConfigurationsHaveNoLocalRoutes() throws Exception {
        assertNull(ApplicationEnvironment.loadLocalConfig(home.getRoot(), true));
        Path file = write("client.xml", "<config");
        assertNull(ApplicationEnvironment.loadLocalConfig(home.getRoot(), true));
        assertTrue(Files.exists(file));
        write("client.xml", "<config><servers/></config>");
        assertNull(ApplicationEnvironment.loadLocalConfig(home.getRoot(), true));
    }

    @Test
    public void ignoresInvalidEndpointsAndKeepsUsableOnes() throws Exception {
        write("client.xml", """
                <config><servers>
                    <server/>
                    <server ip="127.0.0.2" port="99999"/>
                    <server ip="127.0.0.1"/>
                </servers></config>""");
        assertEquals("127.0.0.1", serverIp(true));
    }

    private String serverIp(boolean useCache) {
        var servers = ApplicationEnvironment.loadLocalConfig(home.getRoot(), useCache).getServers();
        assertEquals(1, servers.size());
        return servers.getFirst().getIp();
    }

    private Path write(String file, String xml) throws IOException {
        return Files.writeString(home.getRoot().toPath().resolve(file), xml);
    }
}
