pipeline {
    agent any
    options {
        timestamps()
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        skipStagesAfterUnstable()
    }
    parameters {
        booleanParam(name: 'RUN_SONAR', defaultValue: false, description: 'Enable after SonarQube and webhook are configured')
        booleanParam(name: 'RUN_TRIVY', defaultValue: false, description: 'Enable when Trivy is installed on the agent')
    }
    environment {
        SONAR_KEY = 'ifs25048-pbo2026-springboot-travelplanner'
    }
    stages {
        stage('Checkout') {
            steps { checkout scm }
        }
        stage('Environment') {
            steps {
                sh '''
                    set -eu
                    java -version
                    javac -version 2>&1 | grep -E '^javac 25([.]|$)' >/dev/null || { echo "JDK 25 is required"; exit 1; }
                    chmod +x mvnw
                    ./mvnw -B -v
                '''
            }
        }
        stage('Test and JaCoCo gate') {
            steps {
                sh './mvnw -B clean verify'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/TEST-*.xml'
                    archiveArtifacts allowEmptyArchive: true, artifacts: 'target/site/jacoco/**'
                }
            }
        }
        stage('SonarQube Analysis') {
            when { expression { params.RUN_SONAR } }
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        ./mvnw -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \\
                          -Dsonar.projectKey="$SONAR_KEY" \\
                          -Dsonar.projectName="Green Explorer - AI Travel Studio" \\
                          -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml \\
                          -Dsonar.coverage.exclusions='**/framework/view/**,**/framework/auth/**'
                    '''
                }
            }
        }
        stage('Quality Gate') {
            when { expression { params.RUN_SONAR } }
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }
        stage('Trivy Security Scan') {
            when { expression { params.RUN_TRIVY } }
            steps {
                sh 'trivy fs --scanners vuln,secret --severity HIGH,CRITICAL --exit-code 1 --skip-dirs target --skip-dirs node_modules .'
            }
        }
        stage('Production Package') {
            steps {
                sh './mvnw -B -Pproduction -DskipTests package'
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }
    }
    post {
        success {
            echo 'CI build succeeded. No deployment was performed by this pipeline.'
        }
    }
}
