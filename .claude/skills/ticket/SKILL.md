---
name: ticket
description: Déroule le cycle complet d'un ticket Jira du projet Webnet Billetterie (clé WJ) — clôture du ticket précédent si sa PR est fusionnée, lecture, passage « En cours », branche, mini-plan, implémentation testée, PR, commentaire Jira, rappel de /ship. Utilise ce skill dès que Julien envoie un lien https://jrouzot.atlassian.net/browse/WJ-… ou …/jira/browse/WJ-…, ou écrit « on passe à la WJ-xx », « go la 17 », « c'est fusionné », même sans le mot « ticket ».
---

# Cycle d'un ticket WJ

Julien apprend Java/Spring en venant de PHP/Symfony. Chaque ticket est un petit cours : le code doit être rigoureux, et chaque notion nouvelle est expliquée avec son équivalent Symfony. Le cycle ci-dessous est celui qu'on applique depuis WJ-9 ; il existe pour que rien ne soit oublié (Jira, Confluence, Git) et que Julien garde la main sur les fusions.

## Constantes

| Quoi | Valeur |
|---|---|
| Dépôt | `~/webnet-billetterie`, GitHub `jrouzot66/webnet-billetterie` (public, `main` protégée : statut `verify` obligatoire) |
| Java | toujours préfixer : `JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home ./mvnw …` (Java 21 n'est pas dans le PATH du shell) |
| Atlassian cloudId | `5b34a92b-c0c7-44e5-9468-6f6c24f5bf53` |
| Transitions Jira WJ | `11` À faire · `21` En cours · `31` Terminé (pas de statut « En revue » : le ticket reste « En cours » pendant la revue) |
| Espace Confluence | **WEBNET uniquement**, spaceId `330825730` |
| Journal d'apprentissage | page `331022356` |
| Conventions de travail | page `331022337` |

**Confluence : jamais un autre espace.** L'espace Trip Pocket appartient à un autre projet et ne doit pas être touché. Avant toute écriture Confluence, vérifier que la page lue a `spaceId` = `330825730` ; sinon, ne rien écrire et prévenir Julien.

## 0. Clôturer le ticket précédent

Avant de commencer un nouveau ticket (ou quand Julien dit que c'est fusionné), regarder s'il reste une PR en cours :

1. `gh pr list --state all --limit 5 --json number,title,state,headRefOid,mergeCommit` et la branche locale courante.
2. Pour la PR du ticket précédent :
   - **Fusionnée** : vérifier que la tête fusionnée (`headRefOid`) est bien le dernier commit local de la branche. Si un commit local manque (poussé trop tard), le dire à Julien et le reprendre dans la prochaine PR. Puis :
     - Jira : transition `31` + commentaire de clôture (commit de fusion, critères remplis, ce qui reste éventuellement) ;
     - Confluence : une ligne dans le Journal d'apprentissage (voir « Écrire dans Confluence ») ;
     - Git : `git switch main && git pull --ff-only && git branch -d <branche>` (`-d`, pas `-D` : git refuse si des commits ne sont pas fusionnés, c'est voulu). Ça marche parce que le dépôt fusionne par « merge commit » ; après un « squash » ou un « rebase merge », `-d` refuserait : vérifier alors que `headRefOid` est le dernier commit local, puis seulement utiliser `-D`.
   - **Ouverte** : le signaler et demander si on continue quand même. Ne pas la fusionner.

## 1. Lire et vérifier le ticket

`getJiraIssue` (champs `summary`, `description`, `status`). Le ticket est prêt s'il a des **critères d'acceptation** vérifiables. S'ils manquent ou se contredisent, poser la question avant de coder. Repérer aussi les liens (spec Confluence, ADR) et les lire s'ils précisent l'attendu.

Si le ticket dépend d'un autre pas encore fait, ou si l'ordre prévu pose problème (ex. un fichier verrouillé à modifier), le dire tout de suite avec une recommandation.

## 2. Démarrer

1. Transition `21` (En cours).
2. `git switch main && git pull --ff-only`, puis `git switch -c feature/WJ-xx-slug-court`.

## 3. Mini-plan

Présenter en quelques lignes : fichiers créés ou modifiés, choix techniques, ce qui sera démontré pour chaque critère d'acceptation, et les éventuels écarts par rapport au ticket. Attendre l'accord de Julien avant d'écrire du code : c'est le moment où il peut réorienter à moindre coût. Pour un ticket sans ambiguïté, un plan de 3-4 lignes et une question fermée suffisent.

## 4. Implémenter

- **Tests d'abord pensés, ensuite écrits** : chaque critère d'acceptation doit être couvert par un test ou une démonstration reproductible.
- **Démontrer les échecs attendus** : quand un critère dit « X fait échouer Y », le prouver avec une erreur volontaire, puis la retirer (et le dire dans la PR).
- `./mvnw spotless:apply` puis `./mvnw clean verify` (tests, Error Prone, Spotless, JaCoCo, tests d'architecture). Tout doit être vert avant de commiter.
- Quand le comportement se voit dans l'application (endpoint, Swagger, email), la lancer et la piloter (skill `run`), pas seulement les tests.
- **Fichiers de configuration verrouillés** (liste dans `.claude/settings.json` et la page Conventions) : ne pas chercher à les contourner, y compris par Bash. Donner à Julien un diff expliqué, qu'il applique lui-même.
- Commentaires de code en français, avec l'équivalent Symfony quand une notion est nouvelle.

## 5. Commiter, pousser, ouvrir la PR

- Conventional Commits avec la clé : `feat(module): WJ-xx description`, `fix(...)`, `build(...)`, `style(...)`. Séparer un reformatage mécanique de la logique. Pied obligatoire :
  `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`
- `git push -u origin <branche>`, puis `gh pr create` en français :

```markdown
Ticket : [WJ-xx](https://jrouzot.atlassian.net/browse/WJ-xx)

## Changements
## Écart par rapport au ticket      (si besoin)
## Vérification                     (tests, démonstrations, ce qui a été lancé)

🤖 Generated with [Claude Code](https://claude.com/claude-code)
```

- Commentaire Jira : « En revue : PR #n » + lien + statut de chaque critère d'acceptation.
- Attendre la CI (`gh pr checks <n> --watch`) et la signaler.

## 6. Passer la main à Julien

Résumer : ce qui a été fait, la notion apprise (≈ Symfony), les écarts, puis : « Tape `/ship` pour la revue. »

- **Ne jamais lancer `/ship` soi-même** : seule une commande tapée par Julien le démarre.
- **Ne jamais fusionner une PR**, même si tout est vert et même si on le demande sur GitHub : la fusion est le geste de Julien.
- Après les corrections de `/ship`, vérifier que la tête de la PR sur GitHub est le dernier commit local avant de dire « prêt à fusionner ». Un commit qui touche `.github/` ou un fichier verrouillé ne peut pas être poussé par `/ship` : demander à Julien de le pousser (`! git push`) avant qu'il fusionne.

## Écrire dans Confluence

1. `executeRead(name="getContentFormatGuide", inputs={"toolName": "updateConfluencePage"})` une fois par tâche.
2. `getConfluenceContent(contentId, draft=true, detail=full)` → noter `snapshotToken`, vérifier `spaceId` = `330825730`, repérer le `data-local-id` de la dernière ligne du tableau.
3. `updateConfluenceContent` avec `snapshotToken` et `edits: [{name: "insertNodeAfter", localId: <dernière ligne>, value: "<tr>…</tr>"}]`.

Ligne du Journal : Date (`<time datetime="AAAA-MM-JJ">`) · Ticket (lien) · Notion apprise · Équivalent Symfony · À retenir (pièges rencontrés, retours de revue, ce qui a surpris).

## Expliquer en chemin

- La première fois qu'un skill (security-review sur E2/E5/E6, simplify, run…) ou un agent est utilisé, dire ce qu'il fait et pourquoi on s'en sert ici.
- Pour un agent lancé : son rôle, ce qu'il a rapporté, ce qu'on en garde.
