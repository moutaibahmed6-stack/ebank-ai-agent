# Projet EBank AI Assistant – Micro-services, Spring AI et MCP

**Réalisé par Ahmed MOUTAIB**  
Projet pédagogique – décembre 2026.

Ce projet met en place un assistant bancaire connecté à des micro-services Java. Il permet de consulter des clients, des comptes et leurs soldes au moyen d'une API REST, de Telegram ou de Discord. Toutes les données bancaires utilisées sont fictives.

L'intelligence artificielle est exécutée localement avec **Ollama (qwen3:1.7b)** : aucune clé OpenAI ni paiement d'API n'est nécessaire. Le serveur MCP (Model Context Protocol) fournit les outils de consultation qui permettent de récupérer les données réelles du backend de démonstration.

## Architecture

```mermaid
flowchart TD
    P[Postman / navigateur] --> G[Gateway :8888]
    G --> C[Customer Service :8081]
    G --> B[EBank Service :8082]
    C --> H1[(H2 clients)]
    B --> H2[(H2 comptes)]
    B -->|OpenFeign + Circuit Breaker| C
    D[Eureka :8761] -. découverte .-> G
    C -. inscription .-> D
    B -. inscription .-> D
    T[Telegram] --> A[AI Agent :8084]
    X[Discord] --> A
    R[Client REST] --> A
    A --> O[Ollama :11434]
    A -->|MCP Streamable HTTP| M[MCP Server :8085]
    M -->|REST| C
    M -->|REST| B
```

## Technologies utilisées

- Java 17, Maven / Maven Wrapper, Spring Boot 4.2.0
- Spring Data JPA, H2, Spring Web MVC, Springdoc OpenAPI 3.3.0
- Spring Cloud 2026.0.0, Netflix Eureka, Gateway WebFlux, OpenFeign, Resilience4j
- Spring AI 2.1.0, Ollama, MCP Streamable HTTP
- Telegram Bot API, Discord JDA 5.3.0
- IntelliJ IDEA, Git, Postman

## Services et ports

| Module | Port | Rôle |
|---|---:|---|
| discovery-service | 8761 | Annuaire Eureka |
| customer-service | 8081 | Gestion CRUD des clients |
| ebank-service | 8082 | Consultation des comptes et enrichissement avec OpenFeign |
| gateway-service | 8888 | Routage vers les services découverts via Eureka |
| ebank-mcp-server | 8085 | Quatre outils MCP de consultation |
| ai-agent-service | 8084 | Chat REST, mémoire et intégration Telegram/Discord |
| Ollama (hors dépôt) | 11434 | Modèle de langage local |

## Données initiales de démonstration

| Client | ID client / compte | Type | Solde |
|---|---:|---|---:|
| Ahmed | 1 | COURANT | 12 500 MAD |
| Salma | 2 | EPARGNE | 8 200 MAD |
| Yassine | 3 | COURANT | 15 300 MAD |

Les bases H2 sont en mémoire : les modifications disparaissent à l'arrêt, et les données initiales sont recréées au démarrage.

## Comment démarrer le projet sur Windows

### 1. Prérequis

- Installer [Java 17](https://adoptium.net/), [IntelliJ IDEA](https://www.jetbrains.com/idea/download/), [Git](https://git-scm.com/download/win) et [Ollama](https://ollama.com/download).
- Postman est facultatif (le navigateur suffit pour les requêtes GET).
- Vérifier Java dans l'invite de commandes : `java -version`. Maven peut être utilisé sans installation globale via le wrapper inclus dans chaque module.
- Ouvrir une invite de commandes puis récupérer le modèle local :
```bat
ollama pull qwen3:1.7b
ollama list
```
Si Ollama ne tourne pas, lancer l'application Ollama ou `ollama serve` dans une fenêtre séparée. La commande `ollama run qwen3:1.7b` permet de vérifier le modèle.

### 2. Ouvrir les services Java

1. Extraire le ZIP ou cloner le dépôt GitHub.
2. Dans IntelliJ, cliquer sur **File > Open** et ouvrir le dossier de chaque service (celui contenant son `pom.xml`). Ouvrir dans une nouvelle fenêtre si demandé.
3. Dans **File > Project Structure**, vérifier le SDK Java 17.
4. Attendre l'import Maven. En cas de téléchargement initial, une connexion Internet est nécessaire.
5. Ouvrir la classe principale de chaque service, puis cliquer sur le triangle vert à côté de `main`. Attendre le message `Started ...Application` avant de passer au suivant.

### 3. Ordre de démarrage

| Ordre | Service | Classe principale |
|---:|---|---|
| 1 | discovery-service | DiscoveryServiceApplication |
| 2 | customer-service | CustomerServiceApplication |
| 3 | ebank-service | EbankServiceApplication |
| 4 | gateway-service | GatewayServiceApplication |
| 5 | ebank-mcp-server | EbankMcpServerApplication |
| 6 | Ollama | Application Ollama / `ollama serve` si nécessaire |
| 7 | ai-agent-service | AiAgentServiceApplication |

Alternative : dans un terminal placé à la racine de chaque module, exécuter `mvnw.cmd spring-boot:run` (CMD) ou `.\mvnw.cmd spring-boot:run` (PowerShell), un terminal par service.

### 4. Tester le backend

| URL | Résultat attendu |
|---|---|
| http://localhost:8761 | Customer, EBank et Gateway avec statut UP |
| http://localhost:8081/customers | Les trois clients |
| http://localhost:8081/customers/1 | Ahmed |
| http://localhost:8082/accounts/raw | Comptes sans détails clients |
| http://localhost:8082/accounts | Comptes enrichis avec les clients |
| http://localhost:8082/accounts/1 | Compte d'Ahmed |
| http://localhost:8888/customers | Clients via Gateway |
| http://localhost:8888/accounts | Comptes via Gateway |
| http://localhost:8888/customer-service/customers | Route préfixée |
| http://localhost:8888/ebank-service/accounts | Route préfixée |
| http://localhost:8081/swagger-ui/index.html | Swagger Customer |
| http://localhost:8082/swagger-ui/index.html | Swagger EBank |

Le service clients fournit aussi POST /customers, PUT /customers/{id} et DELETE /customers/{id}. Les endpoints comptes sont en lecture seule.

Pour tester la tolérance aux pannes, arrêter uniquement Customer Service, puis recharger /accounts sur 8082. Le fallback OpenFeign renvoie une liste de clients vide : EBank continue de retourner les comptes avec `customer: null`. Relancer Customer Service et attendre la récupération du circuit (fenêtre configurée à 10 secondes).

La Gateway finale utilise des routes explicitement déclarées avec `lb://CUSTOMER-SERVICE` et `lb://EBANK-SERVICE`, et `StripPrefix=1` pour les chemins préfixés. La résolution des instances est effectuée avec Eureka. Le discovery locator automatique est désactivé dans la configuration finale. OpenFeign appelle Customer Service via l'URL configurée.

### 5. Tester l'agent avec REST

Dans Postman, créer une requête **GET** vers `http://127.0.0.1:8084/api/ai/chat`. Dans l'onglet **Params**, ajouter :
- `question` : Quel est le solde du compte de Ahmed ?
- `conversationId` : demo1

Résultat : compte 1, type COURANT, solde **12500.00 MAD**. La représentation décimale peut varier sans changer la valeur.

Exemple dans le navigateur : [consulter le solde d'Ahmed](http://127.0.0.1:8084/api/ai/chat?question=Quel%20est%20le%20solde%20du%20compte%20de%20Ahmed%20%3F&conversationId=demo1).

Autres questions :
- Donne-moi la liste des clients.
- Quel est le solde du compte de Salma ?
- Quel est le solde du compte de Yassine ?
- Quel est le solde du compte de Mohamed ? (aucun compte trouvé)
- Je m'appelle Ahmed. Puis : Comment je m'appelle ? (même conversationId)

Le serveur MCP expose `/mcp` sur le port 8085, en Streamable HTTP. Il n'est pas une API GET ordinaire. Le client MCP intégré à Spring AI s'y connecte automatiquement.

| Outil MCP | Action |
|---|---|
| lister_clients | GET /customers |
| lister_comptes | GET /accounts |
| chercher_client | GET /customers/{id} |
| consulter_solde_par_nom | Recherche un client dans les comptes enrichis, retourne le montant et la devise |

L'agent utilise ChatMemory et Conversation ID pour les échanges ordinaires. Pour une question de solde par nom reconnue par le contrôleur, celui-ci appelle directement l'outil MCP et extrait le texte JSON sans faire reformuler le montant par le modèle. Cette branche ne passe pas par la mémoire du modèle ; les questions doivent correspondre au format attendu.

### 6. Telegram et Discord (facultatifs)

Les bots sont désactivés lorsqu'aucun token n'est fourni. Ne jamais mettre un token dans GitHub, dans un fichier source, ni dans une capture.

**Telegram** : créer un bot avec BotFather et récupérer un token neuf. **Discord** : créer un bot sur le portail développeur Discord, activer Message Content Intent, l'inviter dans un serveur privé de test avec lecture et envoi de messages, puis récupérer un token neuf.

Dans IntelliJ, dans le module AI Agent : **Run > Edit Configurations > AiAgentServiceApplication > Environment variables** (si le champ n'est pas visible, utiliser Modify options). Ajouter `TELEGRAM_BOT_TOKEN` et/ou `DISCORD_BOT_TOKEN` dans la configuration locale. Les variables de `.env.example` sont uniquement un aide-mémoire ; ce fichier n'est pas chargé automatiquement.

Redémarrer l'agent. Dans Telegram, envoyer /start puis une question en français. Dans Discord, utiliser `!bank Quel est le solde du compte de Ahmed ?` dans un salon du serveur privé. Les conversations sont isolées par identifiant de chat Telegram ou par serveur et utilisateur Discord.

### 7. Dépannage

- Port déjà occupé : arrêter l'ancienne instance, ou vérifier le port avec `netstat -ano | findstr :8084`.
- Services absents dans Eureka : vérifier que Discovery est démarré, attendre quelques secondes et recharger.
- MCP indisponible : lancer le serveur 8085 avant l'agent.
- Ollama indisponible : vérifier que le serveur 11434 répond et que le modèle est téléchargé.
- Erreur Maven : vérifier la connexion, Java 17 et recharger Maven.
- Bot inactif : vérifier les variables d'environnement, les permissions et Message Content Intent côté Discord. Ne jamais partager les tokens.
- Réponse lente : le modèle local dépend des ressources de l'ordinateur.

## Résultats et limites

Le projet démontre la communication OpenFeign, la dégradation contrôlée avec Resilience4j, le routage Gateway via Eureka, les tests Swagger/Postman, l'exécution locale du modèle, le client MCP intégré, la mémoire conversationnelle et les deux bots. Les captures ci-dessous proviennent des tests effectués pendant la réalisation, sur des données fictives. Il n'y a pas de rapport de test d'un client MCP externe autonome. La démonstration n'est pas une application bancaire de production : absence d'authentification et de contrôle d'accès bancaire, données en mémoire, questions hors format et réponses génératives non garanties. Utiliser uniquement un environnement de démonstration privé.

## Captures d'écran


### Backend

**Customer Service : liste des trois clients**

![Customer Service : liste des trois clients](captures/01_clients_8081.png)

**EBank Service : comptes enrichis avec les clients**

![EBank Service : comptes enrichis avec les clients](captures/02_comptes_openfeign.png)

**Comptes enrichis avant interruption du Customer Service**

![Comptes enrichis avant interruption du Customer Service](captures/03_avant_panne.png)

**Après interruption : comptes conservés, customer = null**

![Après interruption : comptes conservés, customer = null](captures/04_fallback_resilience4j.png)


### Gateway

**Gateway : accès à /customers sur le port 8888**

![Gateway : accès à /customers sur le port 8888](captures/05_gateway_clients.png)

**Gateway : accès à /accounts sur le port 8888**

![Gateway : accès à /accounts sur le port 8888](captures/06_gateway_comptes.png)

**Eureka : Customer, EBank et Gateway enregistrés UP**

![Eureka : Customer, EBank et Gateway enregistrés UP](captures/07_eureka.png)

**Gateway : route préfixée /customer-service/customers**

![Gateway : route préfixée /customer-service/customers](captures/08_gateway_route_clients.png)

**Gateway : route préfixée /ebank-service/accounts**

![Gateway : route préfixée /ebank-service/accounts](captures/09_gateway_route_comptes.png)


### Tests REST

**Swagger UI : exécution de la requête clients**

![Swagger UI : exécution de la requête clients](captures/10_swagger_customer.png)

**Swagger UI : réponse HTTP 200 pour les comptes**

![Swagger UI : réponse HTTP 200 pour les comptes](captures/11_swagger_ebank.png)

**Postman : réponse HTTP 200 de la liste des comptes**

![Postman : réponse HTTP 200 de la liste des comptes](captures/12_postman_comptes.png)

**Postman : réponse HTTP 200 de la liste des clients**

![Postman : réponse HTTP 200 de la liste des clients](captures/13_postman_clients.png)


### IA et MCP

**Ollama : téléchargement et réponse du modèle qwen3:1.7b**

![Ollama : téléchargement et réponse du modèle qwen3:1.7b](captures/14_ollama_local.png)

**IntelliJ : premier démarrage du serveur MCP (trois outils à ce stade)**

![IntelliJ : premier démarrage du serveur MCP (trois outils à ce stade)](captures/15_serveur_mcp.png)

**Agent REST : liste des clients via MCP**

![Agent REST : liste des clients via MCP](captures/16_agent_liste_clients.png)

**Mémoire REST : le prénom est communiqué à l’agent**

![Mémoire REST : le prénom est communiqué à l’agent](captures/17_memoire_prenom.png)

**Mémoire REST : le prénom est rappelé dans la conversation**

![Mémoire REST : le prénom est rappelé dans la conversation](captures/18_memoire_reponse.png)


### Bots

**Telegram : liste des clients**

![Telegram : liste des clients](captures/19_telegram_clients.png)

**Telegram : conversation, solde et rappel du prénom**

![Telegram : conversation, solde et rappel du prénom](captures/20_telegram_conversation.png)


### Vérification finale

**API comptes : référence des trois soldes et devises**

![API comptes : référence des trois soldes et devises](captures/21_comptes_reference.png)

**Discord : soldes de Yassine, Ahmed et Salma**

![Discord : soldes de Yassine, Ahmed et Salma](captures/22_discord_soldes.png)

**Discord : soldes exacts et réponse pour un client absent**

![Discord : soldes exacts et réponse pour un client absent](captures/23_discord_client_absent.png)


## Organisation du dépôt

```text
ebank-ai-agent/
├── README.md
├── .gitignore
├── .env.example
├── captures/
├── rapport/
├── discovery-service/
├── customer-service/
├── ebank-service/
├── gateway-service/
├── ebank-mcp-server/
└── ai-agent-service/
```

Chaque module contient son `pom.xml`, son dossier `src` et son Maven Wrapper. Les fichiers IntelliJ locaux et les dossiers de compilation ne sont pas inclus, afin de garder le dépôt propre et d'éviter de publier des identifiants. Le rapport est disponible dans le dossier `rapport/`.

## Ressources pédagogiques

- [Présentation du projet](https://www.youtube.com/watch?v=ua5XHtSPI3Y)
- [Partie 1 – micro-services backend](https://www.youtube.com/watch?v=cdFz3VemT1Q)
- [Partie 2 – Spring AI et MCP](https://www.youtube.com/watch?v=JHvxSZTWSsY)
- [Partie 3](https://youtu.be/wDheR7_2jkQ)
