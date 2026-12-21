#!/bin/bash

# Deploy to Maven Central via the Central Publisher Portal.
# See https://central.sonatype.org/publish/publish-portal-maven/
#
# 1. Register at https://central.sonatype.com/ and verify the namespace
#    net.colesico.framework (it can be verified through the GitHub repository).
#
# 2. Generate a User Token at https://central.sonatype.com/account and add it
#    to ~/.m2/settings.xml:
#
# <settings>
#   <servers>
#     <server>
#       <id>central</id>
#       <username>token-username</username>
#       <password>token-password</password>
#     </server>
#   </servers>
#
#   <profiles>
#      <profile>
#        <id>gpg-conf</id>
#        <activation><activeByDefault>true</activeByDefault></activation>
#        <properties>
#          <gpg.executable>gpg</gpg.executable>
#          <gpg.passphrase>private-key-passphrase</gpg.passphrase>
#        </properties>
#      </profile>
#   </profiles>
# </settings>
#
# 3. Publish a release (sources, javadoc and PGP signatures are attached by the
#    release profile; the central-publishing-maven-plugin uploads the bundle and
#    waits until it is published):
#
# ./mvn-deploy.sh
#
# Snapshots are deployed to the Central Portal snapshot repository with:
# mvn -e clean deploy -P modules,!examples
#
# The examples profile is disabled on purpose: examples use the
# net.colesico.framework.example groupId which is not published.

mvn -e clean deploy -P modules,release,!examples "$@"
