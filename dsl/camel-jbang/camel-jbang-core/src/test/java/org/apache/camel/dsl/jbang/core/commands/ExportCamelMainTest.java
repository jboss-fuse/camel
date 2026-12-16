/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.camel.dsl.jbang.core.commands;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.apache.maven.model.Dependency;
import org.apache.maven.model.Model;
import org.apache.maven.model.Plugin;
import org.apache.maven.model.io.xpp3.MavenXpp3Reader;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import picocli.CommandLine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class ExportCamelMainTest {

    @TempDir
    Path workingDir;

    @ParameterizedTest
    @CsvSource({
            "main-pom,4.22.1.redhat-00014,4.22.1",
            "main-kubernetes-pom,4.18.4.redhat-00007,4.18.4",
            "main-pom,4.22.1.rhbac-redhat-00014,4.22.1",
            "main-pom,4.22.1-SNAPSHOT,4.22.1-SNAPSHOT",
            "main-kubernetes-pom,4.22.1,4.22.1"
    })
    void shouldExportCamelBomAndMavenPluginVersions(String template, String camelVersion, String pluginVersion)
            throws Exception {
        ExportCamelMain command = new ExportCamelMain(new CamelJBangMain());
        CommandLine.populateCommand(command, "--gav=com.example:hello:1.0", "--camel-version=" + camelVersion,
                "--skip-plugins");
        command.pomTemplateName = template + ".tmpl";

        Path settings = Files.createFile(workingDir.resolve("run.properties"));
        Path profile = workingDir.resolve("application.properties");
        Path pom = workingDir.resolve("pom.xml");
        command.createMavenPom(settings, profile, pom, Set.of(), null);

        Model model;
        try (Reader reader = Files.newBufferedReader(pom)) {
            model = new MavenXpp3Reader().read(reader);
        }
        assertThat(model.getDependencyManagement().getDependencies())
                .extracting(Dependency::getGroupId, Dependency::getArtifactId, Dependency::getVersion)
                .contains(tuple("org.apache.camel", "camel-bom", camelVersion));
        assertThat(model.getBuild().getPlugins())
                .filteredOn(plugin -> "org.apache.camel".equals(plugin.getGroupId()))
                .extracting(Plugin::getArtifactId, Plugin::getVersion)
                .containsExactlyInAnyOrder(
                        tuple("camel-maven-plugin", pluginVersion),
                        tuple("camel-repackager-maven-plugin", pluginVersion));
    }
}
