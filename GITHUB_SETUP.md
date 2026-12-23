# GitHub Repository Setup

Suggested repository: `SecureNetworkSDK`

Suggested owner based on the existing project workspace: `abdulbilalkhan`.

## Before first push

1. Create an empty repository at `https://github.com/abdulbilalkhan/SecureNetworkSDK` (or choose another owner/name).
2. Confirm the Maven group ID and artifact coordinates. The project defaults to `io.github.abdulbilalkhan`; change it if you prefer another namespace.
3. Replace `YOUR_ORG` / sample repository URLs in publication metadata.
4. Keep actual UAT/Production secrets, private keys, passwords and access tokens out of Git.
5. Review the README, integration guide, security notes and license choice. Add a license only if you have selected the terms under which you want others to use the code.
6. Generate and commit the Gradle Wrapper with a Gradle version compatible with Android Gradle Plugin 8.9.1, then update CI to use `./gradlew`.

## Initial Git commands

Run these commands from the extracted `SecureNetworkSDK` directory after creating the empty GitHub repository:

```bash
git init
git add .
git commit -m "Initial SecureNetworkSDK release candidate"
git branch -M main
git remote add origin https://github.com/abdulbilalkhan/SecureNetworkSDK.git
git push -u origin main
```

If the repository already exists locally, do not run `git init` again. Check `git status` and `git remote -v` first. Never force-push over existing work without reviewing the remote history.

## CI

The workflow under `.github/workflows/android-ci.yml` runs unit tests and assembles the release AAR. Confirm it passes on the GitHub Actions page before tagging a release. A green build is necessary but does not replace device integration or security testing.

## Releases

Use semantic versioning. For example, tag `v1.0.0` only after the library compiles, unit tests pass, integration samples work, and security review is complete. Publish a changelog describing API changes and migration notes.
