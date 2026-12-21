package org.pacos.plugin.skeleton.config.openApi;

import java.nio.file.Path;
import java.nio.file.Files;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pacos.testsupport.api.SwaggerContract;

class SwaggerContractIT {
    @TempDir
    Path workingDirectory;

    @Test
    void whenCallDocumentationFromPluginWithoutSpecificationThenRejectArtifact() throws Exception {
        Path source = Path.of(System.getProperty("pacos.swagger.artifact"));
        Path broken = workingDirectory.resolve("broken.jar");
        try (var jar = new JarFile(source.toFile()); var out = new JarOutputStream(Files.newOutputStream(broken))) {
            for (var entry : jar.stream().toList()) {
                if (entry.getName().equals("v3/api-docs.json")) continue;
                out.putNextEntry(new java.util.jar.JarEntry(entry.getName()));
                try (var input = jar.getInputStream(entry)) { input.transferTo(out); }
                out.closeEntry();
            }
        }
        var failure = assertThrows(AssertionError.class, () -> SwaggerContract.verify(broken, workingDirectory.resolve("runtime")));
        assertEquals("Swagger HTTP 404", failure.getMessage());
    }

    @Test
    void whenCallDocumentationFromPackagedPluginThenReturnOpenApiSpecification() throws Exception {
        SwaggerContract.verify(Path.of(System.getProperty("pacos.swagger.artifact")), workingDirectory);
    }
}
