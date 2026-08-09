# Implementation Plan - Fix `Connection refused` (Kotlin Daemon Crash)

The error `java.net.ConnectException: Connection refused: connect` during the build process, specifically at the `kaptGenerateStubs` task, is caused by the **Kotlin Daemon crashing due to Out of Memory (OOM)**. When the daemon process terminates unexpectedly, the Gradle client loses its connection and reports a connection refusal when trying to reconnect or finalize the task.

Evidence from JVM crash logs (`hs_err_pid*.log`) confirms that native memory allocation failed (`malloc` failed), indicating the build process is exhausting available memory.

## User Review Required

> [!IMPORTANT]
> The project is using experimental/preview versions of Gradle (9.6.1) and Kotlin (2.2.10). These versions have significantly higher memory footprints and may be less stable than current production releases.

> [!TIP]
> Increasing the heap size is the immediate fix. However, if the project grows further, migrating from `kapt` to `KSP` (Kotlin Symbol Processing) is strongly recommended for better performance and lower memory usage.

## Proposed Changes

### Build Configuration

#### [MODIFY] [gradle.properties](file:///C:/Users/amoso/AndroidStudioProjects/SIPCore/gradle.properties)
- Increase `org.gradle.jvmargs` from `2048m` to `4096m`.
- Add `-XX:MaxMetaspaceSize=1024m` to prevent metaspace-related crashes common in large projects with many annotation processors.
- Enable Kotlin daemon fallback mode to allow the build to continue (albeit slower) if the daemon fails.

## Verification Plan

### Automated Tests
- Run `./gradlew :app:kaptGenerateStubsReleaseKotlin` to verify the task completes successfully.
- Run `./gradlew assembleRelease` to ensure the entire build pipeline is stable.

### Manual Verification
- Verify that the `hs_err_pid*.log` files are no longer generated after successful builds.
