pipeline {
    agent { label 'tp32-win' }
    tools { maven 'maven' }
    triggers { githubPush() }
    options { disableConcurrentBuilds(); skipDefaultCheckout(); timeout(time: 45, unit: 'MINUTES') }
    stages {
        stage('Cloner le dépôt') {
            steps {
                git branch: 'main', url: 'https://github.com/AminecheK11/TP32-Pipeline-CICD-Microservices-Jenkins-SonarQube-DockerCompose-ngrok.git'
            }
        }
        stage('Build and SonarQube Analysis') {
            parallel {
                stage('Car Service') {
                    stages {
                        stage('Build Car') { steps { dir('car') { compileService() } } }
                        stage('Analyse Car') { steps { dir('car') { analyseService('SonarQube-Car','car') } } }
                    }
                }
                stage('Client Service') {
                    stages {
                        stage('Build Client') { steps { dir('client') { compileService() } } }
                        stage('Analyse Client') { steps { dir('client') { analyseService('SonarQube-Client','client') } } }
                    }
                }
                stage('Gateway Service') { steps { dir('gateway') { compileService() } } }
                stage('Eureka Server') { steps { dir('server_eureka') { compileService() } } }
            }
        }
        stage('Docker Compose') {
            steps {
                dir('deploy') {
                    script {
                        def docsOnly = env.GIT_PREVIOUS_SUCCESSFUL_COMMIT &&
                            bat(returnStatus: true, script: 'git diff --quiet %GIT_PREVIOUS_SUCCESSFUL_COMMIT% HEAD -- ../car ../client ../gateway ../server_eureka .') == 0
                        bat(docsOnly ? 'docker compose up -d --build --no-recreate' : 'docker compose up -d --build')
                    }
                    bat 'docker compose ps'
                }
            }
        }
        stage('Verification HTTP') {
            steps { powershell '. ./ci/check.ps1' }
        }
    }
}
def compileService() {
    bat 'mvn -B -ntp clean install -Dproject.build.outputTimestamp=2026-01-01T00:00:00Z'
    junit 'target/surefire-reports/*.xml'
}
def analyseService(String server, String key) {
    withSonarQubeEnv(server) {
        bat """@echo off
set "SONAR_TOKEN=%SONAR_AUTH_TOKEN%"
mvn -B -ntp org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar -Dsonar.projectKey=${key} -Dsonar.projectName=${key} -Dsonar.scanner.skipJreProvisioning=true -Dsonar.qualitygate.wait=true -Dsonar.qualitygate.timeout=300"""
    }
}

