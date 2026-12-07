# Phase 06 engineering runbook

All commands run from the repository root using the checked-in Gradle Wrapper and a Java 21 JDK.

## Windows (PowerShell)

If system `JAVA_HOME` points to a non-21 JDK, set `JAVA_HOME` to a Java 21 JDK first:

```powershell
$env:JAVA_HOME = '<path-to-jdk-21>'
.\gradlew.bat --console=plain --no-build-cache clean check
.\gradlew.bat build :desktop:installDist
```

Run the installed launcher smoke test from an isolated working directory:

```powershell
.\desktop\build\install\bullbear\bin\bullbear.bat --help
.\desktop\build\install\bullbear\bin\bullbear.bat --smoke-test
```

Run the headless balance and deterministic replay experiment (`30,000` runs):

```powershell
.\gradlew.bat :application:testClasses
$cp = 'application/build/classes/java/test;application/build/classes/java/main;domain/build/classes/java/main'
& "$env:JAVA_HOME\bin\java.exe" -Xmx512m -cp $cp game.bullbear.application.game.EconomyExperiment --benchmark
```

## POSIX (Linux / macOS)

```sh
./gradlew --console=plain --no-build-cache clean check
./gradlew build :desktop:installDist
./desktop/build/install/bullbear/bin/bullbear --smoke-test
./gradlew :application:testClasses
java -Xmx512m -cp application/build/classes/java/test:application/build/classes/java/main:domain/build/classes/java/main \
  game.bullbear.application.game.EconomyExperiment --benchmark
```

## Report locations

- JUnit XML results: `<module>/build/test-results/test/TEST-*.xml`
- JaCoCo coverage reports: `<module>/build/reports/jacoco/test/html/index.html` and `jacocoTestReport.xml`
- SpotBugs reports: `<module>/build/reports/spotbugs/`
- Installed distribution: `desktop/build/install/bullbear/`
- Distribution archives: `desktop/build/distributions/`