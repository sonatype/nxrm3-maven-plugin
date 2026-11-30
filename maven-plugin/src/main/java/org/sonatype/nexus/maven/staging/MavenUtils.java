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

import org.apache.maven.execution.MavenSession;
import org.apache.maven.model.Build;
import org.apache.maven.model.Plugin;
import org.apache.maven.project.MavenProject;
import org.apache.maven.settings.Server;
import org.apache.maven.settings.Settings;

/**
 * Maven session and settings helpers used by the staging MOJOs.
 *
 * Internalized from {@code org.sonatype.nexus.maven:nexus-common} (archived {@code sonatype/nexus-maven-plugins}
 * project), keeping only the behaviour this plugin relies on.
 *
 * @since 1.0.14
 */
final class MavenUtils
{
  private MavenUtils() {
  }

  /**
   * Returns a copy of the {@code <server>} entry with the given id from the Maven settings, or {@code null} if there
   * is no such entry (or {@code serverId} is {@code null}). A copy is returned so callers cannot modify the session
   * settings.
   */
  static Server selectServer(final Settings settings, final String serverId) {
    final Server server = settings.getServer(serverId);
    return server != null ? server.clone() : null;
  }

  /**
   * Returns the first project, in reactor build order, that declares the given plugin in its {@code <build><plugins>}
   * section (plugin management is not considered), or {@code null} if none does.
   */
  static MavenProject getFirstProjectWithPlugin(
      final MavenSession mavenSession,
      final String pluginGroupId,
      final String pluginArtifactId)
  {
    for (MavenProject project : mavenSession.getSortedProjects()) {
      if (declaresPlugin(project.getBuild(), pluginGroupId, pluginArtifactId)) {
        return project;
      }
    }
    return null;
  }

  private static boolean declaresPlugin(final Build build, final String pluginGroupId, final String pluginArtifactId) {
    if (build != null) {
      for (Plugin plugin : build.getPlugins()) {
        if (pluginGroupId.equals(plugin.getGroupId()) && pluginArtifactId.equals(plugin.getArtifactId())) {
          return true;
        }
      }
    }
    return false;
  }
}
