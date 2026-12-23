# Répartition du travail

Chaque membre est responsable d'un module complet : écrans, code, données et tests. Cette proposition reprend les rôles de l'ancien README ; les noms peuvent être échangés.

## Vue d'ensemble

| Membre | Module | Dossiers Java | Tables SQLite | Tests |
|---|---|---|---|---|
| Nissrin Lachgar | Accueil, contacts et architecture | `accueil`, `core/db`, `core/util`, `core/modele`, `core/Base*` | `conversation`, `participant` | `ConversationDaoTest`, `MigrationV2Test` |
| Rihab Gouriani | Comptes, sécurité et profil | `auth`, `profil` | `utilisateur` | `CompteDaoTest`, `MotDePasseTest`, `ValidationTest` |
| Chaima Abzikar | Messagerie | `chat` | `message`, `reaction`, `favori` | `MessageDaoTest` |
| Sokaina Amjad | Rappels, notifications et design | `rappels`, `core/ui`, `res/values` | `rappel` | `RappelDaoTest` |
| Maroua Chakour | Groupes, sondages et qualité | `groupes` | `sondage_option`, `sondage_vote` | `GroupeDaoTest`, `TextesEtDatesTest` |

## Détail par personne

### Nissrin : accueil, contacts et architecture
- **À maîtriser** : `TalkSpaceDatabase` (schéma), `MigrationV2` (mise à jour sans perte), `ConversationDao` (requête de la liste), `MainActivity` (onglets), `ImportContacts` (API REST et JSON).
- **À présenter** : pourquoi une seule instance de la base, et comment les données passent de SQLite à l'écran.
- **À développer** : photo de groupe, recherche dans tous les messages.

### Rihab : comptes, sécurité et profil
- **À maîtriser** : `MotDePasse` (PBKDF2 et sel), `CompteDao`, `LoginActivity`, `InscriptionActivity`, `EditerProfilActivity`.
- **À présenter** : la différence entre un SHA-256 simple et un hachage salé, et la protection contre les essais répétés.
- **À développer** : suppression de compte, déverrouillage par empreinte.

### Chaima : messagerie
- **À maîtriser** : `MessageDao`, `ChatActivity`, `MessageAdapter` (RecyclerView et DiffUtil), `PiecesJointes`, `MenuMessage`.
- **À présenter** : le calcul de l'accusé de lecture (`dernier_lu_id`) et l'envoi d'une photo.
- **À développer** : messages vocaux, aperçu avant l'envoi d'une image.

### Sokaina : rappels, notifications et design
- **À maîtriser** : `Alarmes` (AlarmManager), `RappelReceiver` (BroadcastReceiver), `Notifications`, `ParametresActivity`, `AvatarView`, `themes.xml` et les deux `colors.xml`.
- **À présenter** : comment un rappel sonne application fermée et survit à un redémarrage.
- **À développer** : rappels répétés, réponse depuis la notification.

### Maroua : groupes, sondages et qualité
- **À maîtriser** : `GroupeDao` (droits vérifiés dans la base), `SondageDao` (une voix par personne), `InfosGroupeActivity`, `NouveauGroupeActivity`.
- **À présenter** : les rôles, la passation quand la dernière admin quitte le groupe, et la stratégie de tests.
- **À développer** : date limite des sondages, choix multiples.

## Travailler ensemble avec Git

1. Une branche par module : `module/accueil`, `module/comptes`, `module/messages`, `module/rappels`, `module/groupes`.
2. Des commits courts au nom de leur vraie auteure.
3. Une autre membre relit avant la fusion dans `main`.
4. `core`, `strings.xml` et `AndroidManifest.xml` sont partagés : prévenir le groupe avant de les modifier.
5. Lancer les tests avant chaque fusion.
