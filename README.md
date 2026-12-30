# Assistant de cours

[English version](README.en.md)

Un enseignant dépose un cours en PDF. Les étudiants posent des questions et reçoivent une réponse qui cite la page, ou créent un petit quiz.

Les modèles d'IA tournent sur votre propre ordinateur avec Ollama : pas de compte, pas de frais, et les cours ne sont pas envoyés à un service externe.

## Fonctionnement

```
PDF ──> pages ──> passages courts ──> vecteurs dans PostgreSQL (pgvector)

Question ──> 5 passages les plus proches ──> modèle de langage ──> réponse + pages
```

C'est le principe du RAG (génération augmentée par la recherche). Le modèle doit répondre uniquement à partir des passages trouvés dans le cours, et ses réponses sont vérifiées :

- **Rien d'utile dans le cours ?** Le modèle n'est pas appelé, et l'étudiant apprend que le cours ne répond pas.
- **Le modèle cite une page qu'il n'a pas reçue ?** Cette page est retirée. S'il ne reste aucune page valable, la réponse n'est pas affichée.
- **Une question du quiz est mal formée ?** Elle est écartée : il faut quatre choix différents, une réponse possible et une vraie page.

Ces contrôles ne prouvent pas qu'une réponse est juste. C'est pourquoi les passages sont affichés à côté.

**Technologies :** Java 21, Spring Boot 4, Spring AI, Spring Security, PostgreSQL avec pgvector, Flyway, Ollama, React, TypeScript, JUnit 5, Testcontainers.

## Lancer le projet

Il faut Java 21, Node.js 22, Docker et [Ollama](https://ollama.com). Le premier démarrage télécharge deux modèles, environ 3 Go au total.

```bash
docker compose up -d
export TEACHER_PASSWORD=choisissez-un-mot-de-passe
./mvnw spring-boot:run
```

Dans un deuxième terminal :

```bash
cd frontend
npm install
npm run dev
```

Ouvrez http://localhost:5173. La variable `CHAT_MODEL` permet de choisir un autre modèle Ollama.

## API

| Requête | Rôle |
|---|---|
| `GET /api/courses` | Lister les cours |
| `POST /api/courses/{id}/questions` | Poser une question |
| `POST /api/courses/{id}/quiz?count=5` | Créer un quiz |
| `POST /api/courses`, `DELETE /api/courses/{id}` | Ajouter ou supprimer un cours (enseignant seulement) |

## Tests

```bash
./mvnw test
```

Les tests appellent l'application en HTTP avec un vrai PostgreSQL. Les modèles d'IA sont remplacés par des réponses fixes, y compris fausses : ils vérifient l'application, pas la qualité des modèles.

## Limites

- Les PDF scannés sont refusés, car ils contiennent des images et non du texte.
- Le seuil de similarité (`app.minimum-similarity`) n'a pas été réglé sur de vrais cours.
- Il y a un seul compte enseignant et aucune limite sur le nombre de questions : ne mettez pas l'application en ligne telle quelle.
