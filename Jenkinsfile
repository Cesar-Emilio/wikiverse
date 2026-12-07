// Despliegue de Wikiverse en la EC2. Dos jobs de Jenkins usan este mismo archivo:
//   wikiverse-test -> rama test        wikiverse-prod -> rama prod
// El webhook de GitHub avisa a ambos y cada uno solo construye cuando cambió su rama.
// Las variables de cada ambiente vienen de una credencial "Secret file": wikiverse-env-<rama>.
pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 30, unit: 'MINUTES')
    }

    stages {
        stage('Preparar') {
            steps {
                script {
                    def branch = (env.BRANCH_NAME ?: env.GIT_BRANCH ?: '').replaceFirst(/^origin\//, '')
                    if (!(branch in ['test', 'prod'])) {
                        error "La rama '${branch}' no se despliega: solo test y prod"
                    }
                    env.APP_ENV = branch
                    env.COMPOSE_PROJECT_NAME = "wikiverse-${branch}"
                    env.ENV_CREDENTIAL = "wikiverse-env-${branch}"
                }
                echo "Desplegando ${env.APP_ENV} desde ${env.GIT_COMMIT ?: 'el último commit'}"
            }
        }

        stage('Construir imágenes') {
            steps {
                compose('build --pull')
            }
        }

        stage('Levantar servicios') {
            steps {
                // Solo se recrean los contenedores cuya imagen o configuración cambió
                compose('up -d --remove-orphans')
            }
        }

        stage('Verificar') {
            steps {
                echo 'Esperando a que la API responda...'
                sh '''
                    docker run --rm --network proxy-net curlimages/curl:latest \
                        -fsS --retry 60 --retry-delay 3 --retry-all-errors --retry-max-time 240 \
                        "http://wikiverse-api-${APP_ENV}:8080/actuator/health"
                '''
            }
        }

        stage('Limpiar') {
            steps {
                echo 'Borrando imágenes que quedaron sin usar...'
                sh 'docker image prune -f'
            }
        }
    }

    post {
        success {
            echo "Wikiverse ${env.APP_ENV} quedó desplegado"
        }
        failure {
            echo 'Falló el despliegue. Registros de la API:'
            sh 'docker logs --tail 80 "wikiverse-api-${APP_ENV}" || true'
        }
    }
}

/** docker compose con las variables del ambiente; Jenkins borra la copia del archivo al terminar. */
def compose(String args) {
    withCredentials([file(credentialsId: env.ENV_CREDENTIAL, variable: 'ENV_FILE')]) {
        sh "docker compose --env-file \"\$ENV_FILE\" ${args}"
    }
}
