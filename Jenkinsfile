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
        PORT_DEMO = '8212'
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

                stage('Vérification Pact fournisseur') {
                    steps {
                        sh "mvn -B -Dpact.test.omitCommit=${params.PACT_DEMO_OMIT_COMMIT} failsafe:integration-test failsafe:verify"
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
                        stash name: 'jar-valide', includes: "${JAR},code212-projets.sha256"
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
                message 'Promouvoir le JAR validé par ce build ?'
                ok 'Promouvoir'
                submitterParameter 'APPROBATEUR'
            }
            steps {
                echo "Promotion du commit ${env.COMMIT_CONSTRUIT} approuvée par ${APPROBATEUR}"
            }
        }

        stage('Promotion du JAR') {
            when {
                beforeAgent true
                branch 'main'
            }
            agent { label 'linux' }
            steps {
                deleteDir()
                unstash 'jar-valide'
                sh label: 'Vérifier puis lancer le JAR', script: '''#!/bin/bash
                    set -euo pipefail
                    sha256sum -c code212-projets.sha256

                    java -jar "$JAR" "$PORT_DEMO" > serveur.log 2>&1 &
                    pid=$!
                    trap 'kill "$pid" 2>/dev/null || true; wait "$pid" 2>/dev/null || true; echo "Serveur $pid arrêté"' EXIT

                    for essai in {1..20}; do
                        sleep 1
                        # Si le port est déjà pris, notre processus s'arrête : ne pas tester le serveur d'un autre.
                        kill -0 "$pid" 2>/dev/null || { echo "Le serveur s'est arrêté"; cat serveur.log; exit 1; }
                        statut=$(curl -s --max-time 2 -o health.txt -w '%{http_code}' "http://127.0.0.1:$PORT_DEMO/health" || true)
                        echo "Essai $essai : HTTP $statut"
                        if [ "$statut" = 200 ] && [ "$(cat health.txt)" = ok ]; then
                            echo "GET /health : HTTP 200, contenu ok"
                            exit 0
                        fi
                    done
                    echo "Aucune réponse valide après 20 essais"; cat serveur.log; exit 1
                '''
            }
        }
    }
}

// SonarQube Community n'analyse qu'une branche : une PR écraserait les résultats de main.
boolean analyseSonarAutorisee() {
    return env.BRANCH_NAME == 'main'
}

// Les branches JDK n'exécutent que Surefire : Failsafe (dont Pact provider et Testcontainers) reste sur l'agent Linux.
// Chaque JDK a son workspace (alloué par Jenkins) et son dépôt Maven, pour ne rien partager en parallèle.
void verifierAvecJdk(String jdk) {
    checkout scm
    sh label: "Versions JDK ${jdk}", script: '''
        test "$(git rev-parse HEAD)" = "$COMMIT_CONSTRUIT"
        echo "Commit $COMMIT_CONSTRUIT dans $WORKSPACE"
        java -version
        mvn -version
    '''
    sh label: "Tests JDK ${jdk}", script: "mvn -B -Dmaven.repo.local=/var/jenkins_home/.m2-jdk${jdk} clean test"
}
