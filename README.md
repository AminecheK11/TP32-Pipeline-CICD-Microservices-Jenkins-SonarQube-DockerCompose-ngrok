# TP 32 : Mise en place d’un pipeline CI/CD microservices avec Jenkins, GitHub, SonarQube, Docker Compose et Ngrok

**Réalisé par : Chekkouri Amine**  
**Établissement : EMSI Marrakech**  
**Filière : 5IIR — Informatique et Réseaux**  
**Année universitaire : 2026–2027**

## Objectifs pédagogiques

À partir du [laboratoire 292 de MLIAEdu](https://mliaedu.toubkalit.com/student/courses/7/labs/292), ce projet suit une modification depuis GitHub jusqu’à sa mise en service. Le cas testé est la consultation d’une voiture avec les informations de son propriétaire. Le résultat dépend du registre Eureka, de la passerelle et des deux services métier.

## Prérequis et environnement

| Composant | Mise en œuvre |
|---|---|
| Poste | Windows 11, PowerShell, Git et Docker Desktop |
| Intégration | Jenkins 2.580.3, agent Windows dédié, JDK 21, Maven 3.10.0 |
| Microservices | Java 17, Spring Boot 3.2.0, Spring Cloud 2023.0.0 |
| Qualité | SonarQube Community 26.8, PostgreSQL 16 et SonarScanner for Maven |
| Livraison | Docker Compose, ngrok 3.39.17, relais HTTP Node.js |

## Contexte et architecture

```mermaid
flowchart LR
    GH[GitHub] -->|push signé| N[ngrok]
    N --> R[Relais local]
    R --> J[Jenkins]
    J --> W[Agent tp32-win]
    W -->|analyse car et client| S[SonarQube]
    S --> DB[(PostgreSQL)]
    W -->|Docker Compose| G[Gateway]
    G --> C[Car]
    C -->|requête propriétaire| G
    G --> L[Client]
    G -. découverte .-> E[Eureka]
    C -. inscription .-> E
    L -. inscription .-> E
```

## Scénario pédagogique

Jenkins extrait la branche `main`, puis répartit la compilation et les tests sur quatre branches parallèles. Les analyses de Car et Client attendent la décision du Quality Gate. Après le déploiement, [le contrôle HTTP](ci/check.ps1) vérifie les inscriptions dans Eureka et compare les réponses des services avec celle de la passerelle.

## Étape 1 — Récupération du projet GitHub

```powershell
git clone https://github.com/lachgar/jenkins2.git
Set-Location jenkins2
Get-ChildItem
```

Le point de départ est la [révision a26275d du dépôt pédagogique](https://github.com/lachgar/jenkins2/tree/a26275d4dc771a5225408bcd6cc1fad0edbaaaa6). Les services métier utilisent chacun une base H2 en mémoire pour reproduire le scénario sans identifiants MySQL. Le jeu de démonstration est réinitialisé au démarrage. PostgreSQL conserve les résultats de SonarQube dans un volume distinct.

**Capture 1 — Structure du dépôt du cours**

![Structure du dépôt du cours](captures/source.png)

La liste extraite avec `git ls-tree` montre les quatre fichiers Maven et les Dockerfiles du dépôt initial. Le dossier `deploy` contient le fichier Compose qui orchestre les services.


## Étape 2 — Configuration de Jenkins

Le contrôleur existant reste sur `127.0.0.1:8080`. Un agent WebSocket distinct exécute les commandes Windows avec un espace de travail réservé au TP 32.

**Capture 2 — Tableau de bord Jenkins**

![Tableau de bord Jenkins](captures/jenkins.png)

Le tableau de bord réunit les jobs TP30 et TP32. Les deux lignes permettent de distinguer les historiques et les dernières exécutions réussies.

**Capture 3 — Connexion de l’agent tp32-win**

![Connexion de l’agent tp32-win](captures/agent.png)

L’état de l’agent indique que la connexion au contrôleur est établie. Le pipeline cible ce nœud pour utiliser le JDK, Maven et Docker Desktop du poste.

**Capture 4 — Outils Maven et SonarScanner**

![Outils Maven et SonarScanner](captures/tools.png)

La page Tools regroupe les installations Maven et SonarQube Scanner. Le pipeline sélectionne l’outil `maven` et lance les analyses Java avec le plugin Maven de SonarSource.


## Étape 3 — SonarQube et PostgreSQL

Le fichier [sonarqube-compose.yml](sonarqube-compose.yml) utilise les images déjà disponibles. Définir `TP32_DB_PASSWORD` dans l’environnement local ou dans un fichier `.env` exclu de Git avant le premier démarrage.

```powershell
docker compose -f sonarqube-compose.yml up -d
docker compose -f sonarqube-compose.yml ps
Invoke-RestMethod http://localhost:9999/api/system/status
```

**Capture 5 — État de la plateforme qualité**

![État de la plateforme qualité](captures/quality.png)

La sortie de Compose indique que PostgreSQL a passé son contrôle de santé. SonarQube expose son port interne 9000 sur le port local 9999, tandis que PostgreSQL reste sur le réseau interne.

**Capture 6 — Correspondance des outils et des projets**

![Correspondance des outils et des projets](captures/servers.png)

Cette sortie de Jenkins recense les installations et les deux connexions SonarQube. Chaque connexion référence son propre identifiant de credential, sans afficher la valeur du jeton. Les noms sont repris dans `withSonarQubeEnv`.


## Étape 4 — Ngrok et webhook GitHub

Le tunnel aboutit au [relais local](ci/github-webhook.cjs) sur le port 18086. Il transmet les événements du TP 30 à son relais d’origine sur 18085 et vérifie la signature SHA-256 des messages du TP 32 avant de joindre `/github-webhook/` sur Jenkins. L’administration de Jenkins reste locale.

Pour relancer cette configuration, fournir au processus Node.js la variable `TP32_HOOK` correspondant au secret du webhook et conserver le relais TP30 actif. Exécuter `node ci/github-webhook.cjs` puis, dans un second terminal authentifié, `ngrok http 127.0.0.1:18086`. Vérifier l’URL publique avant tout nouveau test après un redémarrage.

**Capture 7 — Tunnel HTTPS en ligne**

![Tunnel HTTPS en ligne](captures/ngrok.png)

La page Status de ngrok montre le tunnel actif et son adresse de destination locale. Le port 18086 reçoit les notifications des dépôts et laisse les interfaces d’administration hors du tunnel.

**Capture 8 — Paramètres du webhook du dépôt**

![Paramètres du webhook du dépôt](captures/webhook.png)

Les paramètres retournés par GitHub indiquent un webhook actif pour les push et un contenu JSON. L’adresse HTTPS se termine par le chemin attendu par le plugin GitHub de Jenkins.


## Étape 5 — Création du job Pipeline

**Capture 9 — Projet GitHub et déclencheur Jenkins**

![Projet GitHub et déclencheur Jenkins](captures/config.png)

Le job TP32 est associé à ce dépôt GitHub. L’option GitHub hook trigger for GITScm polling demande à Jenkins de rechercher une nouvelle révision à réception de l’événement.


## Étape 6 — Script du pipeline

Le [Jenkinsfile](Jenkinsfile) est enregistré dans le job en mode **Pipeline script**. Il faut synchroniser le script du job après une modification du fichier et vérifier la présence du déclencheur.

| Étape | Commande ou contrôle |
|---|---|
| Cloner le dépôt | Extraction de `main` et identification du commit |
| Build and SonarQube Analysis | `mvn -B -ntp clean install` dans chaque module, publication des rapports Surefire |
| Analyse Car et Client | `sonar:sonar` avec les clés `car` et `client` et `sonar.qualitygate.wait=true` |
| Docker Compose | `docker compose up -d --build` dans `deploy`, avec `--no-recreate` si les sources et le déploiement sont inchangés |
| Vérification HTTP | Inscriptions Eureka, client nº 1, voiture nº 1 et réponse agrégée via Gateway |

**Capture 10 — Branches parallèles dans Stage View**

![Branches parallèles dans Stage View](captures/job.png)

La vue du premier build montre les résultats de chaque branche et leur durée. Le déploiement commence après la fin des compilations et des deux analyses.


## Étape 7 — Exécution et vérifications

### 7.1 Lancement manuel

**Capture 11 — Premier build manuel**

![Premier build manuel](captures/manual.png)

Le premier lancement du job est attribué à l’utilisateur Jenkins. La page détaille la révision Git extraite et confirme le succès du scénario initial.


### 7.2 Compilation et tests

**Capture 12 — Rapport JUnit des quatre modules**

![Rapport JUnit des quatre modules](captures/tests.png)

Les rapports Surefire réunissent quatre tests de chargement des contextes Spring et un test de création de client. Ce dernier soumet un identifiant imposé et vérifie dans H2 que l’insertion utilise un identifiant généré. Les cinq tests passent.


### 7.3 Tableaux de bord SonarQube

**Capture 13 — Vue des deux projets analysés**

![Vue des deux projets analysés](captures/projects.png)

La liste des projets permet de vérifier que Car et Client disposent chacun de leur analyse. Les deux indicateurs verts correspondent aux décisions du Quality Gate.

**Capture 14 — Analyse du service Car**

![Analyse du service Car](captures/car.png)

Le tableau de bord de Car distingue les problèmes de sécurité, de fiabilité et de maintenabilité. Le Quality Gate est validé, même si des améliorations de maintenabilité restent possibles.

**Capture 15 — Analyse du service Client après correction**

![Analyse du service Client après correction](captures/client.png)

L’analyse initiale signalait la règle Java S4684 sur le corps de la requête POST. Le contrôleur reçoit désormais un objet de transfert limité au nom et à l’âge. La nouvelle analyse ne signale plus de vulnérabilité.


| Projet | Bugs | Vulnérabilités | Code smells | Quality Gate |
|---|---:|---:|---:|---|
| Car | 0 | 0 | 4 | OK |
| Client | 0 | 0 | 2 | OK |

Les tests JUnit et la couverture SonarQube sont deux mesures distinctes. Aucun rapport de couverture JaCoCo n’est importé dans cette configuration. La valeur de couverture affichée ne mesure donc pas les instructions effectivement exécutées par les cinq tests.

### 7.4 Images, orchestration et accès aux microservices

Le premier déploiement `tp32-app` a été conservé. La version corrigée utilise le projet Compose `tp32-v2`, son propre réseau et d’autres ports hôtes. Les ports internes restent inchangés.

| Service | Premier déploiement | Version corrigée | Port interne |
|---|---:|---:|---:|
| Eureka | 8761 | 18761 | 8761 |
| Gateway | 8888 | 18888 | 8888 |
| Client | 8081 | 18081 | 8081 |
| Car | 8082 | 18082 | 8082 |

```powershell
docker compose -f deploy/docker-compose.yml images
docker compose -f deploy/docker-compose.yml ps
Invoke-RestMethod http://127.0.0.1:18888/SERVICE-CAR/api/car/1
./ci/check.ps1
```

**Capture 16 — Images construites par Compose**

![Images construites par Compose](captures/images.png)

La sortie de `docker compose images` associe chaque conteneur à son image et à son identifiant. Les Dockerfiles embarquent les JAR compilés dans une image Eclipse Temurin 21 avec un utilisateur non privilégié.

**Capture 17 — Conteneurs de la version corrigée**

![Conteneurs de la version corrigée](captures/compose.png)

La commande `docker compose ps` affiche quatre services démarrés et les correspondances de ports. Les publications sur 127.0.0.1 réservent l’accès direct au poste local.

**Capture 18 — Registre des services**

![Registre des services](captures/eureka.png)

Eureka présente Gateway, Service-Car et Service-Client dans sa liste d’instances. Les contrôles HTTP suivants vérifient également que le routage atteint les applications enregistrées.

**Capture 19 — Lecture des clients**

![Lecture des clients](captures/clients.png)

La requête GET sur `/api/client` renvoie le jeu de démonstration initialisé au démarrage. L’identifiant 1 sert de référence à la voiture enregistrée dans le service Car.

**Capture 20 — Association voiture et propriétaire**

![Association voiture et propriétaire](captures/cars.png)

La réponse de Car contient une Renault Clio et le client associé. Pour enrichir la réponse, le service interroge Client via le nom réseau de la passerelle.

**Capture 21 — Réponse agrégée via Gateway**

![Réponse agrégée via Gateway](captures/gateway.png)

La requête sur `/SERVICE-CAR/api/car/1` passe par Gateway avant d’atteindre Car. La présence du modèle Clio et du client nº 1 confirme le fonctionnement du parcours complet.


### 7.5 Déclenchement automatique

**Capture 22 — Livraison du push par GitHub**

![Livraison du push par GitHub](captures/delivery.png)

La réponse de l’API GitHub des livraisons indique un événement push traité avec HTTP 200. Le GUID permet de retrouver la même requête dans le journal du relais.

**Capture 23 — Origine du build automatique**

![Origine du build automatique](captures/auto.png)

La page du build nº 3 attribue le lancement au push GitHub d’AminecheK11. Jenkins a extrait la révision [fb83258](https://github.com/AminecheK11/TP32-Pipeline-CICD-Microservices-Jenkins-SonarQube-DockerCompose-ngrok/commit/fb8325894cc1706000a02636d0ecc57ae2cff755), qui contient le test d’intégration corrigé.

**Capture 24 — Historique des exécutions**

![Historique des exécutions](captures/stages.png)

La vue par étapes conserve l’échec du deuxième build et la réussite du troisième. Le test corrigé passe avant l’analyse de Client et les contrôles HTTP valident le déploiement.


## Dépannage et difficultés rencontrées

- **Maven** a refusé la déclaration en double de DevTools dans Client. Les dépendances de développement inutiles ont été retirées.
- **Découverte réseau** — dans un conteneur, `localhost` désigne le conteneur lui-même. Car utilise `gateway:8888` et les clients Eureka rejoignent `eureka-server:8761`.
- **Webhook** — deux tunnels partageaient la même adresse et une livraison a reçu HTTP 403. Un seul point d’entrée distribue désormais les événements selon le dépôt. Après la mise à jour du job, il a aussi fallu rétablir le déclencheur GitHub.
- **Build nº 2** — le test MVC isolé ne chargeait pas le dépôt requis par l’initialisation H2. Le test transactionnel utilise désormais le contexte Spring complet.

## Conclusion

Le push de correction a permis de vérifier toute la chaîne, de la réception du webhook à la lecture de la voiture via la passerelle. Un code HTTP 200 côté GitHub atteste la livraison. La réussite du build, les deux décisions SonarQube et la réponse agrégée apportent les contrôles complémentaires nécessaires pour valider le déploiement.
