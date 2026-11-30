/*
 * Sonatype Nexus (TM) Open Source Version
 * Copyright (c) 2019-present Sonatype, Inc.
 * All rights reserved. Includes the third-party code listed at http://links.sonatype.com/products/nexus/oss/attributions.
 *
 * This program and the accompanying materials are made available under the terms of the Eclipse Public License Version 1.0,
 * which accompanies this distribution and is available at http://www.eclipse.org/legal/epl-v10.html.
 *
 * Sonatype Nexus (TM) Professional Version is available from Sonatype, Inc. "Sonatype" and "Sonatype Nexus" are trademarks
 * of Sonatype, Inc. Apache Maven is a trademark of the Apache Software Foundation. M2eclipse is a trademark of the
 * Eclipse Foundation. All other trademarks are the property of their respective owners.
 */
package org.sonatype.nexus.maven.staging;

import java.util.Arrays;
import java.util.Collections;

import org.apache.maven.execution.MavenSession;
import org.apache.maven.model.Build;
import org.apache.maven.model.Plugin;
import org.apache.maven.model.PluginManagement;
import org.apache.maven.project.MavenProject;
import org.apache.maven.settings.Server;
import org.apache.maven.settings.Settings;
import org.junit.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.core.Is.is;
import static org.hamcrest.core.IsEqual.equalTo;
import static org.hamcrest.core.IsNot.not;
import static org.hamcrest.core.IsNull.notNullValue;
import static org.hamcrest.core.IsNull.nullValue;
import static org.hamcrest.core.IsSame.sameInstance;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class MavenUtilsTest
{
  private static final String GROUP_ID = "org.sonatype.plugins";

  private static final String ARTIFACT_ID = "nxrm3-maven-plugin";

  // selectServer

  @Test
  public void selectServerReturnsCopyOfMatchingServer() {
    Server server = server("nexus", "admin", "secret");
    Settings settings = settings(server("other", "x", "y"), server);

    Server selected = MavenUtils.selectServer(settings, "nexus");

    assertThat(selected, is(notNullValue()));
    assertThat(selected, is(not(sameInstance(server))));
    assertThat(selected.getId(), is(equalTo("nexus")));
    assertThat(selected.getUsername(), is(equalTo("admin")));
    assertThat(selected.getPassword(), is(equalTo("secret")));
  }

  @Test
  public void selectServerCopyDoesNotModifySettings() {
    Server server = server("nexus", "admin", "secret");
    Settings settings = settings(server);

    MavenUtils.selectServer(settings, "nexus").setPassword("changed");

    assertThat(settings.getServer("nexus").getPassword(), is(equalTo("secret")));
  }

  @Test
  public void selectServerReturnsFirstMatchWhenIdIsDuplicated() {
    Settings settings = settings(server("nexus", "first", "p1"), server("nexus", "second", "p2"));

    assertThat(MavenUtils.selectServer(settings, "nexus").getUsername(), is(equalTo("first")));
  }

  @Test
  public void selectServerReturnsNullWhenServerIdNotFound() {
    Settings settings = settings(server("nexus", "admin", "secret"));

    assertThat(MavenUtils.selectServer(settings, "missing"), is(nullValue()));
  }

  @Test
  public void selectServerReturnsNullWhenServerIdIsNull() {
    Settings settings = settings(server("nexus", "admin", "secret"));

    assertThat(MavenUtils.selectServer(settings, null), is(nullValue()));
  }

  @Test
  public void selectServerReturnsNullWhenNoServersConfigured() {
    assertThat(MavenUtils.selectServer(new Settings(), "nexus"), is(nullValue()));
  }

  // getFirstProjectWithPlugin

  @Test
  public void firstProjectWithPluginReturnsFirstMatchingProjectInReactorOrder() {
    MavenProject parent = project("parent");
    MavenProject moduleA = project("module-a", plugin(GROUP_ID, ARTIFACT_ID));
    MavenProject moduleB = project("module-b", plugin(GROUP_ID, ARTIFACT_ID));
    MavenSession session = session(parent, moduleA, moduleB);

    assertThat(MavenUtils.getFirstProjectWithPlugin(session, GROUP_ID, ARTIFACT_ID), is(sameInstance(moduleA)));
  }

  @Test
  public void firstProjectWithPluginMatchesPluginWithoutExecutions() {
    MavenProject project = project("module", plugin(GROUP_ID, ARTIFACT_ID));

    assertThat(MavenUtils.getFirstProjectWithPlugin(session(project), GROUP_ID, ARTIFACT_ID),
        is(sameInstance(project)));
  }

  @Test
  public void firstProjectWithPluginRequiresBothGroupIdAndArtifactIdToMatch() {
    MavenProject otherGroup = project("other-group", plugin("org.example", ARTIFACT_ID));
    MavenProject otherArtifact = project("other-artifact", plugin(GROUP_ID, "another-plugin"));
    MavenProject match = project("match", plugin(GROUP_ID, ARTIFACT_ID));

    assertThat(MavenUtils.getFirstProjectWithPlugin(session(otherGroup, otherArtifact, match), GROUP_ID, ARTIFACT_ID),
        is(sameInstance(match)));
  }

  @Test
  public void firstProjectWithPluginIgnoresPluginManagement() {
    MavenProject project = project("module");
    PluginManagement pluginManagement = new PluginManagement();
    pluginManagement.addPlugin(plugin(GROUP_ID, ARTIFACT_ID));
    project.getBuild().setPluginManagement(pluginManagement);

    assertThat(MavenUtils.getFirstProjectWithPlugin(session(project), GROUP_ID, ARTIFACT_ID), is(nullValue()));
  }

  @Test
  public void firstProjectWithPluginSkipsProjectsWithoutBuild() {
    MavenProject noBuild = mock(MavenProject.class);
    when(noBuild.getBuild()).thenReturn(null);
    MavenProject match = project("match", plugin(GROUP_ID, ARTIFACT_ID));

    assertThat(MavenUtils.getFirstProjectWithPlugin(session(noBuild, match), GROUP_ID, ARTIFACT_ID),
        is(sameInstance(match)));
  }

  @Test
  public void firstProjectWithPluginReturnsNullWhenNoProjectDeclaresPlugin() {
    MavenSession session = session(project("a"), project("b", plugin("org.example", "foo")));

    assertThat(MavenUtils.getFirstProjectWithPlugin(session, GROUP_ID, ARTIFACT_ID), is(nullValue()));
  }

  @Test
  public void firstProjectWithPluginReturnsNullForEmptyReactor() {
    MavenSession session = mock(MavenSession.class);
    when(session.getSortedProjects()).thenReturn(Collections.emptyList());

    assertThat(MavenUtils.getFirstProjectWithPlugin(session, GROUP_ID, ARTIFACT_ID), is(nullValue()));
  }

  private static Server server(final String id, final String username, final String password) {
    Server server = new Server();
    server.setId(id);
    server.setUsername(username);
    server.setPassword(password);
    return server;
  }

  private static Settings settings(final Server... servers) {
    Settings settings = new Settings();
    for (Server server : servers) {
      settings.addServer(server);
    }
    return settings;
  }

  private static Plugin plugin(final String groupId, final String artifactId) {
    Plugin plugin = new Plugin();
    plugin.setGroupId(groupId);
    plugin.setArtifactId(artifactId);
    return plugin;
  }

  private static MavenProject project(final String artifactId, final Plugin... plugins) {
    MavenProject project = new MavenProject();
    project.setArtifactId(artifactId);
    Build build = new Build();
    for (Plugin plugin : plugins) {
      build.addPlugin(plugin);
    }
    project.setBuild(build);
    return project;
  }

  private static MavenSession session(final MavenProject... projects) {
    MavenSession session = mock(MavenSession.class);
    when(session.getSortedProjects()).thenReturn(Arrays.asList(projects));
    return session;
  }
}
