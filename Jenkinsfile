pipeline {
    agent any
    options {
        timestamps()
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
        skipStagesAfterUnstable()
    }
    environment {
        JAVA_TOOL_OPTIONS = '-Dfile.encoding=UTF-8'
        MAVEN_OPTS = '-Xmx2g'
        MAVEN_LOCAL_REPO = '/var/jenkins_home/.m2/repository'
    }
    stages {
        stage('Checkout') {
            steps {
                deleteDir()
                checkout scm
                sh '''
                    set -eu
                    # Do not publish private files in the tracked source archive.
                    if git ls-files | grep -E '(^|/)([.]env($|[.])|uploads/|target/|[.]idea/|node_modules/)' | grep -vE '(^|/)[.]env[.]example$'; then
                        echo 'Private or generated files are tracked. Remove them before building.'
                        exit 1
                    fi
                '''
            }
        }
        stage('Build & Test') {
            agent {
                docker {
                    image 'eclipse-temurin:25-jdk'
                    reuseNode true
                    args '-u root -v /var/jenkins_home/.m2:/var/jenkins_home/.m2'
                }
            }
            steps {
                sh '''
                    set -eu
                    java -version
                    chmod +x mvnw
                    mkdir -p "$MAVEN_LOCAL_REPO"
                    ./mvnw -B clean verify -Pproduction -Dmaven.repo.local="$MAVEN_LOCAL_REPO"
                    test -s target/site/jacoco/jacoco.xml
                '''
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml', allowEmptyResults: true
                    archiveArtifacts artifacts: 'target/site/jacoco/**', allowEmptyArchive: true
                }
            }
        }
        stage('Trivy Security Scan') {
            agent {
                docker {
                    image 'aquasec/trivy:0.76.1'
                    reuseNode true
                    args '--entrypoint="" -u root -e HOME=/tmp -e XDG_CACHE_HOME=/tmp/.cache -v /var/jenkins_home/.m2:/var/jenkins_home/.m2'
                }
            }
            steps {
                sh '''
                    set -eu
                    mkdir -p /tmp/.m2
                    ln -sfn "$MAVEN_LOCAL_REPO" /tmp/.m2/repository
                    trivy fs --cache-dir .trivy-cache --scanners vuln,secret --severity HIGH,CRITICAL --offline-scan --skip-dirs target --skip-dirs node_modules --skip-dirs .git --skip-dirs .trivy-cache --format sarif --output trivy-results.sarif --exit-code 1 .
                '''
            }
            post {
                always {
                    recordIssues enabledForFailure: true, failOnError: false, tools: [sarif(id: 'trivy', name: 'Trivy Security', pattern: 'trivy-results.sarif')]
                    archiveArtifacts artifacts: 'trivy-results.sarif', allowEmptyArchive: true
                }
            }
        }
        stage('SonarQube Analysis') {
            agent {
                docker {
                    image 'sonarsource/sonar-scanner-cli:latest'
                    reuseNode true
                    args '--network cicd-network'
                }
            }
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh 'sonar-scanner'
                }
            }
        }
        stage('Quality Gate') {
            steps {
                timeout(time: 30, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }
        stage('Package Application') {
            agent {
                docker {
                    image 'eclipse-temurin:25-jdk'
                    reuseNode true
                    args '-u root'
                }
            }
            steps {
                sh '''
                    set -eu
                    apt-get update -qq
                    apt-get install -y -qq zip unzip git >/dev/null
                    set -- target/*-SNAPSHOT.jar
                    test "$#" -eq 1 && test -f "$1"
                    JAR="$1"
                    jar tf "$JAR" | grep -q '^BOOT-INF/'
                    cp "$JAR" app.jar
                    git -c safe.directory="$PWD" archive --format=zip --output=latest-app.zip HEAD
                    zip -q latest-app.zip "$JAR"
                    unzip -tq latest-app.zip
                    ls -lh latest-app.zip app.jar
                '''
            }
        }
        stage('Publish Application') {
            steps {
                archiveArtifacts artifacts: 'latest-app.zip,app.jar', fingerprint: true
                script {
                    def appName = env.JOB_NAME.replaceAll('[^a-zA-Z0-9._-]', '-').replaceAll('-+', '-')
                    def publishPath = "/var/jenkins_home/userContent/applications/${appName}/${env.BUILD_NUMBER}"
                    withEnv(["PUBLISH_PATH=${publishPath}"]) {
                        sh '''
                            set -eu
                            docker exec cicd-jenkins mkdir -p "$PUBLISH_PATH"
                            docker cp latest-app.zip "cicd-jenkins:$PUBLISH_PATH/latest-app.zip"
                            docker exec cicd-jenkins ls -lh "$PUBLISH_PATH/latest-app.zip"
                        '''
                    }
                    env.ARTIFACT_URL = "https://jenkins.delcom.org/userContent/applications/${appName}/${env.BUILD_NUMBER}/latest-app.zip"
                    echo "Published artifact: ${env.ARTIFACT_URL}"
                }
            }
        }
        stage('Deploy Application') {
            agent {
                docker {
                    image 'curlimages/curl:8.15.0'
                    reuseNode true
                    args '--network cicd-network'
                }
            }
            steps {
                timeout(time: 20, unit: 'MINUTES') {
                    withCredentials([string(credentialsId: 'green-explorer-deploy-token', variable: 'DEPLOY_TOKEN')]) {
                        script {
                            sh '''
                                set +x
                                set -eu
                                : "${URL_REDEPLOY:?Missing URL_REDEPLOY}"
                                : "${URL_PROGRESS:?Missing URL_PROGRESS}"
                                : "${WEBSITE_ID:?Missing WEBSITE_ID}"
                                : "${DEPLOY_TOKEN:?Missing deployment token}"
                                # Token and IDs supplied by Delcom use plain alphanumeric/hex values.
                                printf '{"token_access":"%s","website_id":"%s","source_url":"%s","source_type":"jenkins"}' "$DEPLOY_TOKEN" "$WEBSITE_ID" "$ARTIFACT_URL" | curl -fsS --connect-timeout 15 --max-time 60 -H 'Content-Type: application/json' --data-binary @- "$URL_REDEPLOY" >/dev/null
                            '''
                            for (int attempt = 1; attempt <= 120; attempt++) {
                                sleep time: 5, unit: 'SECONDS'
                                def response = sh(returnStdout: true, script: '''
                                    set +x
                                    set -eu
                                    printf '{"token_access":"%s","website_id":"%s"}' "$DEPLOY_TOKEN" "$WEBSITE_ID" | curl -fsS --connect-timeout 15 --max-time 60 -H 'Content-Type: application/json' --data-binary @- "$URL_PROGRESS"
                                ''').trim()
                                def status = readJSON(text: response, returnPojo: true)?.data?.status?.toString()?.toUpperCase()
                                echo "Deployment status (${attempt}/120): ${status}"
                                if (status == 'SUCCESS') {
                                    echo 'Delcom reports successful deployment.'
                                    return
                                }
                                if (status != 'IN_PROGRESS') {
                                    error('Deployment failed or returned an unexpected status. Check the Delcom Logs tab.')
                                }
                            }
                            error('Deployment did not complete within 120 checks.')
                        }
                    }
                }
            }
        }
    }
    post {
        success { echo 'All pipeline stages completed successfully. Verify the live website separately.' }
        failure { echo 'Pipeline failed. Inspect the failed stage and Delcom Logs; do not bypass quality gates.' }
    }
}
