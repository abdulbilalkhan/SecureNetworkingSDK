# Maven Publishing

The Android library uses Gradle Maven Publish. The sample publication coordinates are placeholders and must be updated before publishing.

## Configure coordinates

Set these values in a developer's `~/.gradle/gradle.properties` or CI secrets/environment:

```properties
GROUP=io.github.abdulbilalkhan
VERSION_NAME=1.0.0
MAVEN_URL=https://maven.pkg.github.com/OWNER/REPOSITORY
MAVEN_USERNAME=YOUR_GITHUB_USERNAME
MAVEN_PASSWORD=YOUR_GITHUB_TOKEN
```

Never commit this file or token. For GitHub Actions, use repository secrets and map them into Gradle properties/environment at workflow runtime.

## Publish to GitHub Packages

1. Create the GitHub repository and enable package publishing for the repository.
2. Use a token with the minimum required package write permission. Follow GitHub's current token and package visibility requirements.
3. Set the Maven URL to `https://maven.pkg.github.com/OWNER/REPOSITORY`.
4. Set `GROUP` to the namespace you control and keep it stable across releases.
5. Set `VERSION_NAME` to a new version for each publication. Do not overwrite a released version.
6. Run unit tests and assemble the release before publishing.

```bash
gradle :secure-network-sdk:testReleaseUnitTest
gradle :secure-network-sdk:assembleRelease
gradle :secure-network-sdk:publishReleasePublicationToInternalRepository
```

The repository is currently named `internal` in the Gradle publishing configuration; the task name follows that repository name. If you rename the repository block, the task name changes accordingly.

## Consumer configuration

Consumers add the GitHub Packages repository to dependency resolution and authenticate using a token with package read access as required by package visibility. Do not put credentials in a committed `settings.gradle` file. Prefer local Gradle properties and CI secrets.

## Local Maven repository

For local publication testing, omit `MAVEN_URL`. The default destination is `build/repo` at the project root. Add that directory as a Maven repository in a temporary sample application to verify the generated POM and AAR.
