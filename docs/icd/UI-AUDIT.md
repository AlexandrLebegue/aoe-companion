# UI-AUDIT — refonte visuelle AoE Companion

Direction retenue (skill `unslop`) :

- **Produit** : compagnon mobile pour piloter des sessions d'agents sur une instance Agent of Empires.
- **Caractère** : calme, précis, un peu chaleureux.
- **Monde** : console d'opérateur de nuit, veille de partie — noir profond et or ; déclinaison claire blanc et orange brûlé.
- **Moments** : la liste des sessions (hiérarchie projet > session, ligne de session dense et lisible) et le fil de conversation (bulles, outils, approbations).
- **Signature** : un point d'état vivant sur chaque session, seule couleur autorisée à varier ; l'or / l'orange reste l'accent unique.

Le diagnostic ci-dessous liste l'état **avant** puis l'action appliquée. Toutes les couleurs passent désormais par les tokens du thème (`MaterialTheme.colorScheme` + `LocalAoEColors`) ; plus aucun `Color(0x…)` dans les écrans.

## `ui/theme/Theme.kt`

Avant :
- Dégradé vertical bleu nuit + deux halos radiaux (violet en haut à droite, cyan en bas à gauche) dans `SpaceBackground`.
- Palette cyan / violet / ambre / vert / rose, soit cinq accents concurrents.
- `Typography` et `Shapes` jamais définis : valeurs Material par défaut, titres lourds, boutons pilule.
- Aucun token sémantique (succès, avertissement, danger) hors `error`.

Après :
- `SpaceBackground` = simple fond plein `background` du thème, sans dégradé ni halo.
- Deux jeux de tokens documentés en commentaire : sombre noir profond + un seul or, clair blanc + un seul orange. Structure identique (surface, surface élevée, contour, texte primaire/secondaire/atténué, accent, accent sur surface).
- `Typography` : échelle cohérente, poids 400/500/600, sentence case, pas de tracking décoratif.
- `Shapes` : cartes/panneaux 20–24 dp, boutons/champs 14–16 dp, petits éléments 8–12 dp.
- `LocalAoEColors` expose les tokens sémantiques (succès, avertissement, danger, terminal, code, accent doux) pour éviter tout littéral dans les écrans.

## `ui/common/StatusUi.kt`

Avant : couleurs de statut cyan/violet/ambre/rose/vert, pastille translucide colorée rappelant les pills « glow ».

Après : statut = point coloré sémantique + libellé sur surface élevée et hairline. L'information n'est jamais portée par la couleur seule (le libellé reste). Un seul vert/rouge/ambre sémantique, l'accent or/orange pour les états de transition.

## `ui/common/MarkdownText.kt`

Avant : fond de code `Color(0x33808080)`, liens en `Color(0xFF7FB4FF)` (bleu hors palette).

Après : fond de code et couleur de lien issus des tokens (`codeBackground`, `primary`).

## `ui/sessions/SessionsScreen.kt`

Avant :
- Logo d'en-tête dans une tuile à dégradé primaire/secondaire.
- `projectAccent()` attribue une couleur arc-en-ciel par projet (cyan, violet, vert, ambre, bleu, rose).
- Étiquettes en majuscules avec `letterSpacing = 2.sp` / `0.8.sp` (« PROJETS », « ACTIVES », « ATTENTE », « NON LUES », « SANTÉ »).
- Fonds de cartes en dur bleu nuit (`0xFF0D1728`, `0xFF0E182A`, `0xFF271F10`…).
- Tuiles de workspace en dégradé, pastilles de comptage, coins 18–20 dp, marges 6/9/10/14 dp hors grille.
- Squelette de chargement en animation infinie.
- Barre de résumé à quatre chiffres tous colorés différemment.

Après :
- En-tête sobre : marque plate + recherche arrondie, plus de dégradé.
- `projectAccent` supprimé ; les projets utilisent une surface neutre et l'or/orange uniquement pour favoris, sélection et non-lu.
- Étiquettes en casse de phrase, sans tracking.
- Surfaces de carte issues des tokens ; fonds d'alerte dérivés de `warning`/`danger` à faible opacité.
- Marges et rayons sur la grille 4 dp ; pastille de comptage remplacée par un texte secondaire.
- Squelette statique discret (pas de boucle).
- Résumé : chiffres en texte primaire, seul le chiffre qui compte prend l'accent ; libellés en casse de phrase.

## `ui/detail/SessionDetailScreen.kt`

Avant : ambre `0xFFF0A43A` répété en dur, vert `0xFF5FBF83`, terminal `0xFF0B0E10`/`0xFFD5E2DF`, bulles utilisateur en `primaryContainer`, bandeaux 8 dp, compositeur lourd.

Après : bandeaux dérivés des tokens sémantiques, terminal sur tokens dédiés, bulles utilisateur en accent doux, rayons homogènes (cartes 16–20, bulles 16, contrôles 14), séparations par hairlines. Aucun comportement ni libellé modifié.

## `ui/create/CreateSessionScreen.kt`

Avant : sections en `surfaceVariant.copy(alpha = 0.35f)`, titres de section en `labelLarge` gras et primaire, rayons 12 dp, marges 10/14 dp.

Après : cartes de formulaire sur surface élevée avec hairline et rayon 20 dp, titres de section en `titleSmall` neutre, champs arrondis 14 dp, grille 4 dp. Libellés et flux inchangés.

## `ui/settings/*`

Avant : titres de section primaire/gras, séparateurs et marges hétérogènes, formulaire de connexion collé.

Après : titres de section en casse de phrase sur texte secondaire, cartes de section, rayons et écarts sur la grille. `ConnectionForm` garde strictement ses champs et libellés.

## `ui/management/ManagementScreen.kt`

Avant : `SectionCard` en `surfaceVariant` 10 dp, titres primaire/gras, cartes de skills 8 dp, listes serrées, indicateurs bruts.

Après : cartes 20 dp sur surface élevée + hairline, titres neutres, listes aérées sur la grille, mêmes actions et textes.

## `ui/diff/DiffScreen.kt`

Avant : vert `0xFF5FBF83` en dur, surfaces d'erreur sans rayon/padding cohérent, lignes de diff 10 sp.

Après : vert sémantique du thème, bandeaux arrondis 16 dp avec padding 12/16, listes de fichiers en cartes neutres. Aucune logique de diff touchée.

## Hors périmètre

- Aucun ViewModel modifié, aucun champ d'`UiState` ajouté : pas de `REQUESTS-ui.md` nécessaire.
- `AndroidManifest.xml`, `report/`, `aoe-store/`, `net/`, `data/` non touchés.
