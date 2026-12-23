# TalkSpace 2.3

Messagerie Android en **Java + XML (Material 3)** et **SQLite**. Projet EMSI 2026-2027.
Les données restent sur le téléphone : il n'y a pas de serveur. Pour simuler un échange, on se connecte tour à tour avec deux comptes.

## Lancer le projet

1. Android Studio : **File > Open**, puis choisir le dossier `TalkSpace`.
2. Attendre la synchronisation Gradle, puis lancer sur un émulateur ou un téléphone (Android 8 ou plus).
3. APK : **Build > Generate App Bundles or APKs > Generate APKs**.

**Comptes de démonstration**, mot de passe `123456` :
`nissrin@emsi.ma`, `rihab@emsi.ma`, `chaima@emsi.ma`, `sokaina@emsi.ma`, `maroua@emsi.ma`.
Réponse à la question secrète : `emsi`.

## Fonctionnalités

- **Compte** : inscription, connexion mémorisée, mot de passe oublié par question secrète, blocage de 30 s après 5 échecs.
- **Discussions** : recherche, filtres, non lus, épingle, archive, sourdine, brouillons, tri par activité.
- **Messages** : réponses citées, réactions, favoris, transfert, modification, suppression, photos, fichiers, recherche, accusés de lecture réels.
- **Groupes** : rôles admin et membre, ajout et retrait, sondages.
- **Rappels** : alarmes qui sonnent application fermée, liées ou non à une discussion.
- **Profil et paramètres** : photo, statut, statistiques, thème clair ou sombre, notifications.

## Organisation du code

Un dossier par fonctionnalité, dans `app/src/main/java/com/talkspace/app/` :

| Dossier | Contenu |
|---|---|
| `core` | Base SQLite, modèles, écran de base, composants communs |
| `accueil` | Navigation, discussions, contacts, appel REST |
| `auth` | Connexion, inscription, sécurité |
| `profil` | Profil et changement de mot de passe |
| `chat` | Écran de discussion, messages, pièces jointes, favoris |
| `groupes` | Groupes, rôles, sondages |
| `rappels` | Alarmes, notifications, paramètres |

Chemin d'une donnée : **écran > DAO > SQLite**. Les écrans n'écrivent jamais de SQL, et les DAO sont appelés hors du thread principal grâce à `BaseActivity.charger()` et `ecrire()`.

## Tests

- `app/src/test` : tests rapides sur ordinateur (`gradlew test`).
- `app/src/androidTest` : tests de la base, sur émulateur (`gradlew connectedAndroidTest`).

La répartition du travail est dans [docs/REPARTITION.md](docs/REPARTITION.md).
