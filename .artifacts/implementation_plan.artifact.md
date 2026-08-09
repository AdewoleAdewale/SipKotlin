# Fix Build Error: :app:signReleaseBundle

The error `:app:signReleaseBundle` typically occurs when an Android App Bundle is being built for release, but the project is missing the necessary signing configuration. Additionally, project logs indicate recent Out of Memory (OOM) crashes in the JVM during compilation, which can also lead to task failures.

## User Review Required

> [!IMPORTANT]
> To fix the signing error, you will need a keystore file (`.jks` or `.keystore`). If you don't have one, I can provide instructions on how to generate it. If you already have one, you will need to provide the file path and credentials.

## Proposed Changes

### Build Configuration

#### [MODIFY] [app/build.gradle.kts](file:///C:/Users/amoso/AndroidStudioProjects/SIPCore/app/build.gradle.kts)
- Add a `signingConfigs` block to define release signing credentials.
- Link the `release` build type to the new `signingConfig`.

#### [MODIFY] [gradle.properties](file:///C:/Users/amoso/AndroidStudioProjects/SIPCore/gradle.properties)
- Increase Gradle heap size to address the Out of Memory (OOM) crashes observed in the logs (`hs_err_pid*.log`).
- Set `org.gradle.jvmargs` to `-Xmx4096m` (from `2048m`) to accommodate the memory-intensive R8 and SDK 36 compilation.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:bundleRelease` to verify that the signing task completes successfully.
- Run `./gradlew :app:assembleRelease` to verify APK generation.

### Manual Verification
- Verify that `app/build/outputs/bundle/release/app-release.aab` is generated and signed.
