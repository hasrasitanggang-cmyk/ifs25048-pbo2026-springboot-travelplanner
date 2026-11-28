Green Explorer - Tahap 14E

2 source files (minimal refactor) and 3 new test classes (6 tests).
Original sources taken from Green_Explorer_JaCoCo_Final.zip.
No changes to pom.xml, schema.sql, .env, or coverage exclusions.
Run: .\mvnw.cmd clean test "-Dtest=OpenAiTimeoutCoverageTest,JdbcSaveResourceCoverageTest,SchemaResourceCoverageTest"
Then: .\mvnw.cmd clean test jacoco:report
Expected total: 134 tests, if all previous 128 remain.
Actual 100% coverage must be verified from new report.
