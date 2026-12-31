pipeline {
    // Aucun agent global : l'attente d'approbation ne doit pas immobiliser d'exécuteur.
    agent none

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        timestamps()
    }

    environment {
        JAR = 'target/code212-projets-1.0.0.jar'
        REGISTRE = 'ghcr.io/ayoubtrd/code212-projets'
    }

    stages {
        stage('Construction') {
            agent { label 'linux' }

            stages {
                stage('Checkout') {
                    steps {
                        checkout scm
                        script {
                            env.COMMIT_CONSTRUIT = sh(script: 'git rev-parse HEAD', returnStdout: true).trim()
                        }
                    }
                }

                stage('Vérification Maven') {
                    steps {
                        sh 'mvn -B clean verify'
                    }
                    post {
                        always {
                            junit 'target/surefire-reports/TEST-*.xml'
                        }
                        success {
                            recordCoverage(
                                tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                                qualityGates: [
                                    [metric: 'LINE', baseline: 'PROJECT', threshold: 60.0, criticality: 'FAILURE'],
                                    [metric: 'BRANCH', baseline: 'PROJECT', threshold: 60.0, criticality: 'FAILURE']
                                ]
                            )
                        }
                    }
                }

                // Avec Docker sans root, Jenkins ne fixe pas l'utilisateur : Git refuserait alors le workspace.
                stage('Compatibilité JDK') {
                    parallel {
                        stage('JDK 17') {
                            agent { docker { image 'maven:3.9.16-eclipse-temurin-17'; label 'docker'; args '-u 1000:1000' } }
                            steps { verifierAvecJdk('17') }
                            post { always { junit 'target/surefire-reports/TEST-*.xml' } }
                        }

                        stage('JDK 21') {
                            agent { docker { image 'maven:3.9.16-eclipse-temurin-21'; label 'docker'; args '-u 1000:1000' } }
                            steps { verifierAvecJdk('21') }
                            post { always { junit 'target/surefire-reports/TEST-*.xml' } }
                        }
                    }
                }

                stage('Analyse SonarQube') {
                    when { expression { analyseSonarAutorisee() } }
                    steps {
                        // Même workspace que Maven : target/classes et jacoco.xml sont déjà présents.
                        withSonarQubeEnv('SonarQube') {
                            sh '''
                                test -d target/classes && test -f target/site/jacoco/jacoco.xml
                                mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar \
                                    -Dsonar.projectKey=code212-projets \
                                    -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml
                            '''
                        }
                    }
                }

                stage('Quality Gate') {
                    when { expression { analyseSonarAutorisee() } }
                    steps {
                        timeout(time: 5, unit: 'MINUTES') {
                            waitForQualityGate abortPipeline: true
                        }
                    }
                }

                stage('Archivage du JAR') {
                    steps {
                        sh 'sha256sum "$JAR" | tee code212-projets.sha256'
                        archiveArtifacts artifacts: "${JAR},code212-projets.sha256", fingerprint: true
                    }
                }

                stage('Image et provenance') {
                    when { branch 'main' }
                    steps {
                        sh 'mvn -B org.cyclonedx:cyclonedx-maven-plugin:2.9.1:makeBom'
                        withDockerRegistry(url: 'https://ghcr.io', credentialsId: 'ghcr-code212') {
                            sh 'bash livraison/publier.sh && bash livraison/tester.sh'
                        }
                        script { env.IMAGE_VALIDEE = readFile('target/image.txt').trim() }
                        stash name: 'image-validee', includes: 'livraison/verifier.sh,target/image.txt'
                    }
                    post {
                        always {
                            archiveArtifacts artifacts: 'target/bom.json,target/provenance.json,target/image.txt,target/*.log', allowEmptyArchive: true, fingerprint: true
                        }
                    }
                }
            }
        }

        stage('Approbation') {
            when {
                beforeInput true
                branch 'main'
            }
            options { timeout(time: 5, unit: 'MINUTES') }
            input {
                message 'Promouvoir cette image vérifiée ?'
                ok 'Promouvoir'
                submitterParameter 'APPROBATEUR'
            }
            steps {
                echo "Promotion du commit ${env.COMMIT_CONSTRUIT} approuvée par ${APPROBATEUR}"
            }
        }

        stage('Promotion par digest') {
            when {
                beforeAgent true
                branch 'main'
            }
            agent { label 'linux' }
            steps {
                deleteDir()
                unstash 'image-validee'
                withDockerRegistry(url: 'https://ghcr.io', credentialsId: 'ghcr-code212') {
                    sh 'bash livraison/verifier.sh "$(cat target/image.txt)" "$IMAGE_VALIDEE" "$COMMIT_CONSTRUIT"'
                }
                writeFile file: 'promotion.txt', text: env.IMAGE_VALIDEE + '\n'
                archiveArtifacts artifacts: 'promotion.txt', fingerprint: true
            }
        }
    }
}

// SonarQube Community n'analyse qu'une branche : une PR écraserait les résultats de main.
boolean analyseSonarAutorisee() {
    return env.BRANCH_NAME == 'main'
}

// Chaque JDK a son workspace (alloué par Jenkins) et son dépôt Maven, pour ne rien partager en parallèle.
void verifierAvecJdk(String jdk) {
    checkout scm
    sh label: "Versions JDK ${jdk}", script: '''
        test "$(git rev-parse HEAD)" = "$COMMIT_CONSTRUIT"
        echo "Commit $COMMIT_CONSTRUIT dans $WORKSPACE"
        java -version
        mvn -version
    '''
    sh label: "Tests JDK ${jdk}", script: "mvn -B -Dmaven.repo.local=/var/jenkins_home/.m2-jdk${jdk} clean verify"
}
