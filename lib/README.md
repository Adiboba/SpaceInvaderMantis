# JUnit 5 dependency

The test runner uses the official JUnit Platform Console Standalone 1.10.2
JAR, which includes the JUnit Jupiter API and engine. The expected location is:

`lib/junit-platform-console-standalone-1.10.2.jar`

Run `scripts/ensure-junit.sh` or `scripts/test.sh` to download the official JAR
when it is missing. The JAR is not ignored by Git; add the resulting binary to
the repository when preparing the JUnit migration PR.
