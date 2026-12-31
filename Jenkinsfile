pipeline {
    // Aucun agent global : l'attente d'approbation ne doit pas immobiliser d'exécuteur.
    agent none

    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        timestamps()
    }

    parameters {
        booleanParam(
            name: 'PACT_DEMO_OMIT_COMMIT',
            defaultValue: false,
            description: 'Demo only: omit commit from the test provider so Pact must block promotion.'
        )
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

                stage('Tests unitaires et contrat consommateur') {
                    steps {
                        sh 'mvn -B clean test'
                    }
                    post {
                        always {
                            junit 'target/surefire-reports/TEST-*.xml'
                        }
                    }
                }

                stage('Tests d\'intégration : Pact et PostgreSQL') {
                    steps {
                        sh "mvn -B -Dpact.test.omitCommit=${params.PACT_DEMO_OMIT_COMMIT} jacoco:prepare-agent failsafe:integration-test failsafe:verify"
                    }
                    post {
                        always {
                            junit 'target/failsafe-reports/TEST-*.xml'
                        }
                    }
                }

                stage('Packaging et couverture') {
                    steps {
                        sh 'mvn -B -DskipTests -DskipITs verify'
                    }
                    post {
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

                stage('Compatibilité JDK') {
                    parallel {
                        stage('JDK 17') { steps { verifierAvecJdk('17') } }
                        stage('JDK 21') { steps { verifierAvecJdk('21') } }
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

        stage('Notification') {
            when { branch 'main' }
            steps {
                // Un e-mail non envoyé ne doit pas empêcher la livraison.
                catchError(buildResult: 'SUCCESS', stageResult: 'UNSTABLE') {
                    withCredentials([string(credentialsId: 'notify-emails', variable: 'DESTINATAIRES')]) {
                        mail to: env.DESTINATAIRES,
                            subject: "Approbation attendue : main #${env.BUILD_NUMBER}",
                            body: """Le build main #${env.BUILD_NUMBER} a passé tous les contrôles. Il attend une approbation pendant 30 minutes.

Approuver ou refuser : ${env.BUILD_URL}input/

Commit : ${env.COMMIT_CONSTRUIT}
Image : ${env.IMAGE_VALIDEE}
"""
                    }
                }
            }
        }

        stage('Approbation') {
            when {
                beforeInput true
                branch 'main'
            }
            options { timeout(time: 30, unit: 'MINUTES') }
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

// Les étapes JDK n'exécutent que les tests unitaires : les tests d'intégration ont besoin de Docker.
// Chaque JDK a son workspace et son dépôt Maven, pour ne rien partager en parallèle.
// Le conteneur tourne sur l'exécuteur du build : en demander un second bloquerait tout quand plusieurs builds arrivent ensemble.
// Avec Docker sans root, Jenkins ne fixe pas l'utilisateur : sans -u, Git refuserait le workspace.
void verifierAvecJdk(String jdk) {
    ws("${env.WORKSPACE}-jdk${jdk}") {
        docker.image("maven:3.9.16-eclipse-temurin-${jdk}").inside('-u 1000:1000') {
            checkout scm
            sh label: "Versions JDK ${jdk}", script: '''
                test "$(git rev-parse HEAD)" = "$COMMIT_CONSTRUIT"
                echo "Commit $COMMIT_CONSTRUIT dans $WORKSPACE"
                java -version
                mvn -version
            '''
            try {
                sh label: "Tests JDK ${jdk}", script: "mvn -B -Dmaven.repo.local=/var/jenkins_home/.m2-jdk${jdk} clean test"
            } finally {
                junit 'target/surefire-reports/TEST-*.xml'
            }
        }
    }
}
