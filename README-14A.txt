Tahap 14A: 9 tests tambahan, tanpa perubahan source production/pom.xml.
Run: .\mvnw.cmd clean test "-Dtest=AppStartupTest,DotEnvCoverageTest,DomainEntityCoverageTest,DomainExceptionCoverageTest"
Then: .\mvnw.cmd clean test jacoco:report
Expected total: 88 tests if baseline remains 79.
