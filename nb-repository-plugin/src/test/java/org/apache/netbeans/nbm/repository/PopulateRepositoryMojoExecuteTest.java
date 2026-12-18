/*
 * Copyright 2026 The Apache Software Foundation.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.netbeans.nbm.repository;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import javax.inject.Inject;
import org.apache.maven.api.plugin.testing.InjectMojo;
import org.apache.maven.api.plugin.testing.MojoExtension;
import org.apache.maven.api.plugin.testing.MojoParameter;
import org.apache.maven.api.plugin.testing.MojoTest;
import org.apache.maven.execution.MavenSession;
import org.apache.maven.plugin.MojoExecutionException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@MojoTest(realRepositorySession = true)
class PopulateRepositoryMojoExecuteTest {

    @TempDir
    private File tempDir;

    @Inject
    private MavenSession session;

    @BeforeEach
    void beforeEach() {
        session.getRequest().setLocalRepositoryPath(tempDir);
    }

    @Test
    @InjectMojo(goal = "populate")
    @MojoParameter(name = "netbeansInstallDirectory", value = "${project.basedir}/target/testsfolder/netbeansinstallemptydirs/")
    void testInstall(PopulateRepositoryMojo mojo) throws Exception {
        fakeNetbeansEmptyFolder();
        mojo.execute();
    }

    @Test
    @InjectMojo(goal = "populate")
    @MojoParameter(name = "netbeansInstallDirectory", value = "${project.basedir}/target/testsfolder/netbeansinstallemptydirs/")
    @MojoParameter(name = "parentGAV", value = "my:parent:version")
    void testInstallParent(PopulateRepositoryMojo mojo) throws Exception {
        fakeNetbeansEmptyFolder();
        mojo.execute();
    }

    @Test
    @InjectMojo(goal = "populate")
    @MojoParameter(name = "netbeansInstallDirectory", value = "${project.basedir}/target/testsfolder/netbeansinstallemptydirs/")
    @MojoParameter(name = "parentGAV", value = "my:parent:version:error")
    void testInstallWrongParent(PopulateRepositoryMojo mojo) throws Exception {
        fakeNetbeansEmptyFolder();
        MojoExecutionException assertThrows = assertThrows(MojoExecutionException.class, () -> mojo.execute());
        assertEquals("parentGAV should respect the following format groupId:artefactId:version", assertThrows.getMessage());
    }

    @Test
    @InjectMojo(goal = "populate")
    @MojoParameter(name = "netbeansInstallDirectory", value = "${project.basedir}/target/testsfolder/netbeansinstalldirs/")
    @MojoParameter(name = "parentGAV", value = "my:parent:version")
    @MojoParameter(name = "forcedVersion", value = "VERSION1")
    void testInstallParentForcedVersion(PopulateRepositoryMojo mojo) throws Exception {
        createNetBeansFolder();
        mojo.execute();
        // assert cluster ok
        assertFile("cluster a populated", clusterFiles(tempDir, "a", "VERSION1", "a-VERSION1.pom"));
        assertFile("cluster b populated", clusterFiles(tempDir, "b", "VERSION1", "b-VERSION1.pom"));
        assertFile("cluster platform populated", clusterFiles(tempDir, "platform", "VERSION1", "platform-VERSION1.pom"));
    }

    @Test
    @InjectMojo(goal = "populate")
    @MojoParameter(name = "netbeansInstallDirectory", value = "${project.basedir}/target/testsfolder/netbeansinstalldirs/")
    @MojoParameter(name = "parentGAV", value = "my:parent:version")
    void testInstallNoForcedVersion(PopulateRepositoryMojo mojo) throws Exception {
        createNetBeansFolder();
        mojo.execute();
        // No version
        assertFile("easyModule populated", moduleFiles(tempDir, "easy", "0.33", "easy-0.33.pom"));
    }

    @Test
    @InjectMojo(goal = "populate")
    @MojoParameter(name = "netbeansInstallDirectory", value = "${project.basedir}/target/testsfolder/netbeansinstalldirs/")
    @MojoParameter(name = "parentGAV", value = "my:parent:version")
    @MojoParameter(name = "skipLocalInstall", value = "true")
    @MojoParameter(name = "forcedVersion", value = "VERSION2")
    void testInstallParentWithDeploy(PopulateRepositoryMojo mojo) throws Exception {
        createNetBeansFolder();
        MojoExtension.setVariableValueToObject(mojo, "deployUrl", "file://" + tempDir.getAbsolutePath());
        mojo.execute();
        // assert cluster ok
        assertFile("cluster a populated", clusterFiles(tempDir, "a", "VERSION2", "a-VERSION2.pom"));
        assertFile("cluster b populated", clusterFiles(tempDir, "b", "VERSION2", "b-VERSION2.pom"));
        assertFile("cluster platform populated", clusterFiles(tempDir, "platform", "VERSION2", "platform-VERSION2.pom"));

    }

    @Test
    @InjectMojo(goal = "populate")
    @MojoParameter(name = "netbeansInstallDirectory", value = "${project.basedir}/target/testsfolder/netbeansinstalldirs/")
    @MojoParameter(name = "netbeansJavadocDirectory", value = "${project.basedir}/target/testsfolder/netbeansjavadocs/")
    @MojoParameter(name = "netbeansSourcesDirectory", value = "${project.basedir}/target/testsfolder/netbeanssources/")
    @MojoParameter(name = "netbeansNbmDirectory", value = "${project.basedir}/target/testsfolder/netbeansnbms/")
    @MojoParameter(name = "parentGAV", value = "my:parent:version")
    @MojoParameter(name = "forcedVersion", value = "VERSION3")
    void testInstallNoDeploySubArtefacts(PopulateRepositoryMojo mojo) throws Exception {
        createSubArtifactsItem();
        createNetBeansFolder();
        mojo.execute();

        // assert cluster ok
        assertFile("cluster a populated", clusterFiles(tempDir, "a", "VERSION3", "a-VERSION3.pom"));
        assertFile("cluster b populated", clusterFiles(tempDir, "b", "VERSION3", "b-VERSION3.pom"));
        assertFile("cluster platform populated", clusterFiles(tempDir, "platform", "VERSION3", "platform-VERSION3.pom"));

        // easymodule has javadoc,sources,nbm
        assertFile("easymodule pom", moduleFiles(tempDir, "easy", "VERSION3", "easy-VERSION3.pom"));
        assertFile("easymodule jar", moduleFiles(tempDir, "easy", "VERSION3", "easy-VERSION3.jar"));
        assertFile("easymodule nbm", moduleFiles(tempDir, "easy", "VERSION3", "easy-VERSION3.nbm"));
        assertFile("easymodule javadoc", moduleFiles(tempDir, "easy", "VERSION3", "easy-VERSION3-javadoc.jar"));
        assertFile("easymodule sources", moduleFiles(tempDir, "easy", "VERSION3", "easy-VERSION3-sources.jar"));

        // test module 2 is only pom and jar
        assertFile("testmodule2 pom", moduleFiles(tempDir, "testmodule2", "VERSION3", "testmodule2-VERSION3.pom"));
        assertFile("testmodule2 jar", moduleFiles(tempDir, "testmodule2", "VERSION3", "testmodule2-VERSION3.jar"));

        // test module b is only pom and jar
        assertFile("testmoduleb pom", moduleFiles(tempDir, "testmoduleb", "VERSION3", "testmoduleb-VERSION3.pom"));
        assertFile("testmoduleb jar", moduleFiles(tempDir, "testmoduleb", "VERSION3", "testmoduleb-VERSION3.jar"));

        // test module clustera is only pom and jar
        assertFile("testmoduleclustera pom", moduleFiles(tempDir, "testmoduleclustera", "VERSION3", "testmoduleclustera-VERSION3.pom"));
        assertFile("testmoduleclustera jar", moduleFiles(tempDir, "testmoduleclustera", "VERSION3", "testmoduleclustera-VERSION3.jar"));

        //
        // org-netbeans-bootstrap is only pom and jar
        assertFile("org-netbeans-bootstrap pom", moduleFiles(tempDir, "org-netbeans-bootstrap", "VERSION3", "org-netbeans-bootstrap-VERSION3.pom"));
        assertFile("org-netbeans-bootstrap jar", moduleFiles(tempDir, "org-netbeans-bootstrap", "VERSION3", "org-netbeans-bootstrap-VERSION3.jar"));
        // org-netbeans-core-startup is only pom and jar
        assertFile("org-netbeans-core-startup pom", moduleFiles(tempDir, "org-netbeans-core-startup", "VERSION3", "org-netbeans-core-startup-VERSION3.pom"));
        assertFile("org-netbeans-core-startup jar", moduleFiles(tempDir, "org-netbeans-core-startup", "VERSION3", "org-netbeans-core-startup-VERSION3.jar"));
        // org-netbeans-core-startup-base is only pom and jar
        assertFile("org-netbeans-core-startup-base pom", moduleFiles(tempDir, "org-netbeans-core-startup-base", "VERSION3", "org-netbeans-core-startup-base-VERSION3.pom"));
        assertFile("org-netbeans-core-startup-base jar", moduleFiles(tempDir, "org-netbeans-core-startup-base", "VERSION3", "org-netbeans-core-startup-base-VERSION3.jar"));

    }

    private void fakeNetbeansEmptyFolder() throws Exception {
        File file = new File(MojoExtension.getBasedir(), "target/testsfolder/netbeansinstallemptydirs");
        file.mkdirs();
    }

    // javadocs, nbms, and sources placehoder
    // only easy module is populated
    private void createSubArtifactsItem() throws Exception {

        File javadoc = new File(MojoExtension.getBasedir(), "target/testsfolder/netbeansjavadocs");
        javadoc.mkdirs();
        Path javadocdir = javadoc.toPath();
        cleanupFolder(javadocdir);

        File source = new File(MojoExtension.getBasedir(), "target/testsfolder/netbeanssources");
        source.mkdirs();
        Path sourcedir = source.toPath();
        cleanupFolder(sourcedir);

        File nbm = new File(MojoExtension.getBasedir(), "target/testsfolder/netbeansnbms");
        nbm.mkdirs();
        Path nbmdir = nbm.toPath();
        cleanupFolder(nbmdir);
        Path clustera = Files.createDirectory(nbmdir.resolve("a"));

        File easyjarjavadoc = Files.createFile(javadocdir.resolve("easy.zip")).toFile();
        File easyjarsource = Files.createFile(sourcedir.resolve("easy.zip")).toFile();
        File easynbm = Files.createFile(clustera.resolve("easy.nbm")).toFile();

    }

// netbeans install folder
    private void createNetBeansFolder() throws Exception {

        File file = new File(MojoExtension.getBasedir(), "target/testsfolder/netbeansinstalldirs");

        file.mkdirs();
        Path installdir = file.toPath();
        cleanupFolder(installdir);

        // create clusters
        Path clustera = Files.createDirectory(installdir.resolve("a"));
        Path clusterb = Files.createDirectory(installdir.resolve("b"));
        Path platform = Files.createDirectory(installdir.resolve("platform"));

        // cluster a with core and modules
        Path clusteracore = Files.createDirectory(clustera.resolve("core"));
        Path clusteramodules = Files.createDirectory(clustera.resolve("modules"));

        File clusteracoremodule = Files.createFile(clusteracore.resolve("easy.jar")).toFile();
        populateManifest(clusteracoremodule, "easy", null);

        File moduleaJar = Files.createFile(clusteramodules.resolve("testmoduleclustera.jar")).toFile();
        populateManifest(moduleaJar, "testmoduleclustera", "easy");

        // cluster b with modules
        Path moduleb = Files.createDirectory(clusterb.resolve("modules"));
        File modulebJar = Files.createFile(moduleb.resolve("testmoduleb.jar")).toFile();

        // platform with to be renamed jar
        populateManifest(modulebJar, "testmoduleb", null);
        Path modulep = Files.createDirectory(platform.resolve("modules"));
        File moduleJar2 = Files.createFile(modulep.resolve("testmodule2.jar")).toFile();
        populateManifest(moduleJar2, "testmodule2", null);
        File corejar = Files.createFile(modulep.resolve("core.jar")).toFile();
        populateManifest(corejar, "core", null);
        File corebasejar = Files.createFile(modulep.resolve("core-base.jar")).toFile();
        populateManifest(corebasejar, "core-base", null);
        File bootjar = Files.createFile(modulep.resolve("boot.jar")).toFile();
        populateManifest(bootjar, "boot", null);
    }

    private void cleanupFolder(Path installdir) throws IOException {
        // cleanup
        Files.walkFileTree(installdir, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (installdir != dir) {
                    Files.delete(dir);

                }
                return FileVisitResult.CONTINUE;

            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void populateManifest(File jarFile, String moduleName, String dependencies) throws Exception {
        Manifest moduleMan = new Manifest();
        moduleMan.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        moduleMan.getMainAttributes().putValue("OpenIDE-Module", moduleName);
        moduleMan.getMainAttributes().putValue("OpenIDE-Module-Specification-Version", "0.33");
        if (dependencies != null) {
            moduleMan.getMainAttributes().putValue("OpenIDE-Module-Module-Dependencies", dependencies);
        }
        try (var os = new JarOutputStream(new FileOutputStream(jarFile), moduleMan)) {
            os.putNextEntry(new JarEntry("empty.txt"));
            os.closeEntry();
        }
    }

    private static File files(File root, String... segments) {
        File file = root;
        for (var s : segments) {
            file = new File(file, s);
        }
        return file;
    }

    private static File clusterFiles(File root, String... segments) {
        File file = root;
        String[] clusters = new String[]{"org", "netbeans", "cluster"};
        for (var s : clusters) {
            file = new File(file, s);
        }
        for (var s : segments) {
            file = new File(file, s);
        }
        return file;
    }

    private static File moduleFiles(File root, String... segments) {
        File file = root;
        String[] clusters = new String[]{"org", "netbeans", "modules"};
        for (var s : clusters) {
            file = new File(file, s);
        }
        for (var s : segments) {
            file = new File(file, s);
        }
        return file;
    }

    private static void assertFile(String msg, File file, String... expectedLines) throws IOException {
        if (file.isFile()) {
            if (expectedLines.length > 0) {
                Set<String> notYetFound = new TreeSet<>();
                for (var l : expectedLines) {
                    notYetFound.add(l.trim());
                }
                for (var l : Files.readAllLines(file.toPath())) {
                    notYetFound.remove(l.trim());
                }
                if (!notYetFound.isEmpty()) {
                    fail("Expecting " + notYetFound + " lines in " + file);
                }
            }
            return;
        }
        var sb = new StringBuilder();
        sb.append(msg);
        for (;;) {
            File parentDir = file.getParentFile();
            if (parentDir == null) {
                break;
            }
            if (parentDir.isDirectory()) {
                sb.append("\nContent of ").append(parentDir.getPath());
                for (var ch : parentDir.listFiles()) {
                    sb.append("\n  ").append(ch.getName());
                }
                break;
            }
            sb.append("\nNot found ").append(parentDir);
            file = parentDir;
        }
        fail(sb.toString());
    }

}
