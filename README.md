# Antenne.tv — Android TV POC

Laboratoire expérimental pour déterminer si un lecteur Android TV peut lire les chaînes TF1 et M6 par Internet, sans antenne, tuner, serveur ou abonnement TV supplémentaire.

## Ce que ce POC fait réellement

- Interface TV cinéma : fond noir, accents champagne, typographie éditoriale, composition horizontale, image d’ambiance originale générée et incrustée, panneau translucide et dégradés discrets, focus D-pad animé de 130–170 ms, fondu vidéo de 210–220 ms, panneau laboratoire séparé et mode plein écran.
- Lecture des mires originales et silencieuses HLS/DASH et qualification du direct HLS Full HD, avec mesures de stabilité; test DRM sur une source autorisée configurée.
- 25 chaînes nationales gratuites et 2 chaînes bonus, sans manifeste natif préconfiguré. France 24 dispose de son application Android TV officielle et d’un candidat de lecteur YouTube embarqué expérimental ; pour chaque chaîne, un flux natif HTTPS peut être renseigné seulement avec autorisation, sinon l’application propose le service officiel. La redirection vers le direct spécifique dépend du diffuseur.
- Les URL explicitement configurées sont conservées dans les préférences privées de l’application et ne sont pas envoyées à une télémétrie.
- Tests de validation des sources et workflow de compilation APK.

Le POC ne valide pas en lui-même l'accès natif à TF1/M6. Les mires sont des vidéos de test et non des chaînes TNT. Aucun contournement DRM, aucune API privée ou récupération de jeton.

## Compiler

JDK 17, SDK 35, Gradle 8.11.1. Sans wrapper embarqué initialement. Installer les outils via leurs distributions officielles puis :

```bash
gradle :app:assembleDebug :app:lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions compile un APK debug téléchargeable dans les artefacts du workflow. Ne pas traiter un build réussi comme une preuve de lecture des flux : exécuter le protocole dans [docs/validation.md](docs/validation.md).

## Tests indépendants du SDK

```bash
mkdir -p /tmp/antenne-tests
javac --release 17 -d /tmp/antenne-tests app/src/main/java/fr/antenne/poc/Source.java app/src/main/java/fr/antenne/poc/ChannelCatalog.java app/src/main/java/fr/antenne/poc/ProgrammeGuide.java app/src/main/java/fr/antenne/poc/Ambience.java tests/SourceTest.java tests/CatalogTest.java tests/GuideTest.java
java -cp /tmp/antenne-tests fr.antenne.poc.SourceTest
java -cp /tmp/antenne-tests fr.antenne.poc.CatalogTest
java -cp /tmp/antenne-tests fr.antenne.poc.GuideTest
```

Pour minimiser les dépendances, ce POC utilise des vues natives Android et Java 17 ; une migration Kotlin/Compose TV pourra être envisagée après le GO.

## Catalogue v0.3 et aperçu

Le catalogue contient les 25 services nationaux en clair de la TNT métropolitaine (numérotation [Arcom](https://www.arcom.fr/television-et-video-la-demande/la-numerotation-des-chaines)) et France 24 / TV5 Monde en bonus (hors numérotation nationale). Les pages d'atterrissage et identifiants d'applications proviennent des plateformes officielles et fiches Google Play. Le site ouvert n'est pas injecté dans un lecteur tiers. Une app installée peut s'ouvrir sur sa page d'accueil; aucune deeplink vers une chaîne n'est garantie.

Aucun manifeste natif de ces chaînes n'a été validé. Les échantillons de démonstration sont distincts et accessibles dans Laboratoire. Sources propose les destinations officielles et permet de configurer la chaîne actuellement mise en surbrillance; aucun jeton ni compte n'est conservé. Le visuel alpin original est décoratif, hors programme, explicitement identifié comme aperçu d'ambiance. Les panneaux translucides sont rendus avec des gradients et bordures natifs, sans flou temps réel gourmand.

## V0.4 — Guide TV et couleurs

- Chaque chaîne reçoit une teinte dédiée pour le relief, le focus et la progression. Les cartes restent sombres et contrastées.
- Le guide fictif « Horizons alpins » est explicitement signalé en démonstration (42 %, pas un programme réellement diffusé). Il peut être désactivé.
- Guide TV permet de charger un fichier XMLTV HTTPS, brut ou gzip, après confirmation de l’autorisation. Le candidat [XML TV Fr](https://xmltvfr.fr/xmltv.php) publie un guide TNT pour lecteurs compatibles, mais les droits de réutilisation des visuels tiers ne sont pas validés par ce projet ; aucune requête automatique ni image de chaîne copiée dans le dépôt. L'autre option permet une source de son choix. Les logos et visuels HTTPS sont chargés à la demande depuis le fichier confirmé, avec restrictions de taille, timeouts et cache mémoire ; les images non disponibles restent remplacées par une illustration ou le nom typographique.
- Le titre, les horaires en Europe/Paris, la progression relative et le programme suivant sont calculés à partir des horaires XMLTV. Le guide est conservé en mémoire pendant la session et la progression est actualisée toutes les 30 secondes ; réimporter pour actualiser les données de grille. Le guide peut être incomplet et aucune lecture vidéo n’est impliquée.
- En l’absence de programme courant, l'interface indique son indisponibilité, sans inventer d'horaire.
- Le pipeline installe explicitement les outils Android avant la compilation.

## V0.5 — Logos et relief

Les logos de 26 entrées sont référencés dans [logo_catalog.tsv](app/src/main/assets/logo_catalog.tsv), avec la source Wikimedia Commons, l'auteur et le statut ou la licence indiqués sur chaque page. Ils servent uniquement à identifier les chaînes ; antenne. est indépendant des diffuseurs et ne revendique aucun droit de marque. LCI reste identifiée par son nom en l'absence d'une source fiable pour son logo actuel (un guide autorisé peut le fournir). La carte partagée utilise le logo LCP.

Le pipeline essaye de télécharger les miniatures raster dans les assets de l'APK ; le script est également utilisable localement (`python3 scripts/fetch_logos.py`). Les fichiers téléchargés ne sont pas ajoutés au dépôt. Le menu Guide TV > Crédits des logos renvoie aux sources et licences. Pour un logo absent de l'APK, le lecteur peut contacter l'hôte Wikimedia au démarrage ; si ce téléchargement échoue, le nom de la chaîne reste lisible. Les logos fournis par un guide autorisé ont priorité. Les images ne sont pas recolorées ni altérées (redimensionnement d'affichage uniquement).
Licences : [CC0](https://creativecommons.org/publicdomain/zero/1.0/), [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/), [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).

Les commandes utilisent des icônes vectorielles dessinées nativement et des ombres directionnelles douces. Le focus reste contrasté pour une navigation à la télécommande. Le relief est un rendu statique local, sans flou temps réel du fond.

## V0.6 — Navigation et hiérarchie visuelle

Navigation simplifiée en onglets Direct et Guide TV, avec un réglage compact pour les sources et les outils de laboratoire. L'action principale est située dans le visuel du programme et ouvre le service choisi (ou le lecteur natif si une source autorisée a été renseignée). Le plein écran n'apparaît qu'en lecture native. Le Guide TV présente maintenant les chaînes et les programmes courants disponibles dans la grille importée, et donne accès à la configuration. Les touches directionnelles relient les onglets, l'action principale, le carrousel et les commandes de lecture ; le carrousel ne défile que lorsque la carte sort du champ visible.

Les ombres neumorphiques sont réservées aux cartes ; les onglets sont plus plats et l'action principale est remplie. Les fonds redondants derrière les logos clairs sont retirés. Inspiration : [Android TV — Buttons](https://developer.android.com/design/ui/tv/guides/components/buttons), [Navigation on TV](https://developer.android.com/design/ui/tv/guides/foundations/navigation-on-tv), [Focus system](https://developer.android.com/design/ui/tv/guides/styles/focus-system). L'application a sa propre identité visuelle.

## V0.7 — Identité Antenne.tv

Monogramme A original et mot-symbole bicolore (blanc et cyan), décliné sur le lanceur Android TV. Space Grotesk pour l'identité, Playfair Display pour le titre du programme et Manrope pour les contrôles et les chaînes. Les polices sont embarquées hors ligne ; leurs licences SIL OFL 1.1 sont dans [font-licenses](app/src/main/assets/font-licenses/). Le visuel d'ambiance ou du guide couvre toute la surface en mode navigation, avec des dégradés natifs pour conserver la lisibilité et sans panneau opaque devant le programme. Lors de la lecture intégrée, l'illustration disparaît au premier rendu. Les numéros sont retirés des libellés visuels mais conservés dans le catalogue et les descriptions accessibles.

À vérifier sur appareil : lisibilité à distance, focus D-pad, contraste avec des illustrations très claires, transitions entre navigation et lecture native.

## V0.8 — Champagne et carrousel discret

Mot-symbole Antenne.tv sans monogramme dans l'interface, suffixe or champagne (#DFBE82). Le monogramme est conservé uniquement pour l'icône et le bandeau du lanceur Android TV. Le carrousel laisse apparaître les couleurs authentiques des logos : surfaces neutres et translucides, trait discret, sélection agrandie avec filet champagne. Le texte des chaînes est centré et les logos plus grands. Les couleurs spécifiques aux chaînes restent utilisées pour l'information de programme et la progression.

## V0.9 — Navigation immersive

- Images de programme XMLTV (si disponibles), sinon cinq illustrations d'ambiance originales générées : documentaire, cinéma, sport, actualités et divertissement. La catégorie XMLTV est lue quand elle existe ; les chaînes thématiques orientent le fallback. Les scènes locales sont illustratives, pas des captures du direct.
- Fondu croisé de 320 ms, zoom léger (3,5 % sur 10 s), dégradés adaptés à la luminosité et aux couleurs échantillonnées de la photo, préchargement des deux voisins après 600 ms. Cache mémoire borné, requêtes d'images dédupliquées ; aucune requête de guide automatique.
- Horloge Europe/Paris actualisée toutes les 30 s, mini-guide (horaires, progression, programme suivant), titres fictifs explicitement identifiés dans le mode démonstration.
- Favoris locaux persistants : étoile près de l'action principale, ou appui long sur une chaîne ; onglet Favoris montre uniquement les chaînes marquées. Aucun compte ni télémétrie.
- Aperçu silencieux en option (Réglages), uniquement pour une source native renseignée et déclarée autorisée. Après 2,2 s de focus sur une carte ; arrêt après 15 s, au changement de focus, à la perte de la fenêtre ou au passage en lecture. Un seul lecteur actif à la fois ; sélection vidéo plafonnée à 640×360 en aperçu lorsque la piste le permet. Le son est désactivé. Les applications externes ne sont jamais lancées automatiquement.
- Écran de démarrage animé, focus champagne, commandes plein écran translucides lecture/pause et retour (masquées après quatre secondes, réaffichées via les touches directionnelles ou OK). Retour sort du plein écran puis arrête la lecture.
- Opt-in explicite sur la surface d'API Media3 utilisée par le POC (corrige le contrôle lint V0.8), version Media3 inchangée.

Les tests du SDK indépendant valident la lecture de catégories XMLTV et leur classement. À vérifier sur Xiaomi TV Stick : navigation D-pad, focus avec filtre favoris, transitions et mémoire, lecture native et DRM, aperçu muet et retour. Pas de nouveau flux de chaîne inclus.

## V0.10 — Accueil épuré

Le carrousel est immédiatement intégré au fond : suppression du titre « Chaînes », du compteur et de la ligne séparatrice sur l'accueil et dans Favoris. Le statut technique, le titre de la source et la commande plein écran restent visibles en lecture native. Les messages ponctuels des réglages et des redirections officielles sont désormais affichés sous forme de notifications brèves à l'écran lorsque la barre de lecture est masquée.

## Déploiement automatique sur macOS

Le script [scripts/deploy-mac.sh](scripts/deploy-mac.sh) récupère le dernier APK issu d'un push réussi sur main, l'installe via ADB puis lance Antenne.tv. Il ne recompile pas le projet. Il ne supprime jamais l'application ni ses données automatiquement.

### Sur le Mac (émulateur)

1. Installer [Android Studio](https://developer.android.com/studio), ouvrir Device Manager puis créer un profil TV nommé `AntenneTV` : choisir une image Android TV/Google TV compatible avec le processeur du Mac et de niveau API 29 minimum. Installer Android Emulator, Platform Tools et, pour la signature locale, Build Tools 35.0.0 et un JDK 17. La disponibilité d'une image TV compatible dépend du SDK et de l'architecture (Apple Silicon ou Intel) ; si aucune image ne convient, utiliser le Stick physique. Le script ne télécharge pas d'image système ni n'accepte les licences à votre place.
2. Exécuter :

```bash
git clone https://github.com/formationrossignol/smarttv.git
cd smarttv
bash scripts/deploy-mac.sh --setup --avd AntenneTV
```

`--setup` installe gh et ADB manquants si Homebrew est déjà installé ([brew.sh](https://brew.sh/)). La première connexion GitHub peut demander une confirmation dans le navigateur. Les fois suivantes, `bash scripts/deploy-mac.sh --avd AntenneTV` suffit. L'émulateur déjà actif est réutilisé.

### Sur le Xiaomi TV Stick

Le Mac et le Stick doivent être sur le même réseau de confiance. Activer les options développeur et le débogage ADB sur le Stick. Si son système propose le débogage sans fil avec appairage, noter les ports de connexion et d'appairage affichés (ils sont différents) :

```bash
# Exemple fictif : remplacer les IP et ports par ceux affichés sur le Stick.
bash scripts/deploy-mac.sh --setup --device 192.168.1.50:37123 --pair 192.168.1.50:42111
# Après appairage, utiliser le port de connexion affiché :
bash scripts/deploy-mac.sh --device 192.168.1.50:37123
```

Si le firmware propose directement ADB sur le port TCP 5555, utiliser `--device IP:5555` (sans `--pair`). Confirmer la connexion sur le téléviseur. Désactiver le débogage lorsque les essais sont terminés ; ne pas exposer ADB sur Internet.

### Mises à jour locales sans effacer les favoris

La signature debug des builds GitHub Actions peut varier d'un runner à l'autre. Pour utiliser la même signature lors de chaque installation sur vos appareils de test, ajouter `--local-sign` dès la première installation. Il faut Android SDK Build Tools et un JDK 17. La clé privée et son mot de passe aléatoire sont conservés dans `~/.config/antenne-tv/deploy` avec permissions restrictives, jamais dans le dépôt. Conserver cette clé ; en cas de signature incompatible, le script s'arrête sans désinstaller.

```bash
bash scripts/deploy-mac.sh --avd AntenneTV --local-sign
bash scripts/deploy-mac.sh --device 192.168.1.50:5555 --local-sign
```

Autres options : `--run ID` pour un build précis ; `--apk CHEMIN` pour un APK local, sans GitHub CLI ; `--help` pour la liste complète. Sans cible explicite, une unique cible ADB connectée ou un unique AVD est sélectionné ; les cas ambigus sont refusés.

Tests simulés : `bash tests/deploy-mac-test.sh` (aucun appareil, aucune requête réseau). La signature réelle et l'installation sur Mac/Xiaomi restent à vérifier.
Documentation : [ADB](https://developer.android.com/tools/adb), [Device Manager](https://developer.android.com/studio/run/managing-avds), [GitHub CLI](https://cli.github.com/manual/gh_run_download), [apksigner](https://developer.android.com/tools/apksigner).

## V1.0 — Direction cinéma

Accueil : navigation textuelle sans barrette opaque, repère actif champagne, logos flottants sur le paysage et surface optique uniquement au focus. Le titre du programme prend plus de place ; la progression est affinée, les actions principales deviennent plus sobres et les couleurs de chaîne sont utilisées pour la progression. Le fond divertissement est remplacé par une photographie d'ambiance originale générée de définition 1672×941 ; les autres restent des illustrations d'ambiance existantes. Les images du guide restent prioritaires.

Guide TV : écran sombre dédié avec colonnes chaîne, programme courant (horaire et progression) et programme suivant. Le mode démonstration est explicitement fictif ; aucun horaire réel n'est simulé. Réglages : écran harmonisé avec descriptions et état des options. Les formulaires d'import et de source restent des dialogues natifs, avec la police Manrope du thème. Lecteur : commandes et titre sur dégradé inférieur, disparition automatique conservée. Navigation directionnelle et redirections officielles inchangées en principe, à valider sur matériel.

Aucune modification de la politique des flux autorisés, aucune chaîne native supplémentaire.

## V1.1 — Finitions cinéma et confort de navigation

Nouvelle illustration cinéma originale (Paris nocturne, 1672×941), prioritaire comme fond de démonstration TF1/TMC et fallback pour la catégorie cinéma ; elle ne représente pas un programme diffusé. Les logos restent colorés, le focus reprend une teinte discrète de chaque chaîne avec un filet champagne ; le repère demeure visible quand le focus quitte le carrousel. Apparition légère du titre à chaque changement de programme, boutons ivoire, icône de favori vectorielle, surfaces de guide et réglages harmonisées.

Le synopsis est affiché lorsque le guide XMLTV autorisé fournit un champ desc (limité à 512 caractères à l'import et deux lignes à l'écran). Les programmes fictifs restent explicitement marqués. La dernière chaîne ouverte est mémorisée localement et présélectionnée au prochain démarrage, sans lancer automatiquement un service. Le réglage des transitions cinématographiques permet de supprimer le mouvement du fond et de réduire les animations principales. Le choix du service de diffusion reprend le design de l'application ; le lecteur natif affiche son mode (direct si Media3 l'indique, sinon lecture intégrée) et la résolution verticale lorsqu'elle est connue.

Les mêmes règles d'autorisation des flux s'appliquent ; aucune nouvelle URL de diffusion n'est fournie. Les tests sur le Stick restent nécessaires.

## V1.1.1 — Identité Android TV

Icône carrée « A. » ivoire et or champagne, avec couches adaptatives pour Android 8+ ; bannière 16:9 portant le nom complet Antenne.tv. Les variantes raster xhdpi et xxxhdpi sont incluses. Le manifeste désigne les nouvelles ressources mipmap. Aucun changement de fonctionnalité ou de source de diffusion.

## V1.2 — Sources, accès et zapping

- Le bouton « Regarder » est réservé aux flux natifs configurés. Si le service officiel n'est pas installé sur Android TV, « Voir les sources » affiche les options d'accès et d'installation au lieu de tenter de lancer une application absente.
- B.tv pour Android TV est une redirection optionnelle pour les chaînes TNT. Les droits dépendent de l'abonnement Bouygues ; le compte et la sélection de la chaîne restent dans le service officiel. [Application Android TV](https://play.google.com/store/apps/details?id=fr.bouyguestelecom.tv.bbui) / [assistance](https://www.assistance.bouyguestelecom.fr/s/article/installer-application-btv-plus).
- Configuration d'une source HTTPS persistante et modifiable dans le stockage privé de l'application ; aucun compte de diffuseur collecté. La présence d'un manifeste n'est pas une garantie de lecture.
- Import local M3U (fichier ou texte) après confirmation de l'autorisation et prévisualisation des chaînes reconnues. Correspondance exacte normalisée du nom de chaîne, doublons ambigus écartés ; manifestes HTTPS HLS/DASH uniquement ; les listes contenant des directives DRM, de lecteur ou HLS sont rejetées. Ne pas importer de playlists dont les droits ne sont pas établis. La configuration Widevine autorisée reste individuelle.
- Zapping natif en plein écran via touche chaîne +/− ou haut/bas lorsque les commandes sont masquées. Ne parcourt que les sources configurées, non marquées en échec durant la session. Si un flux natif échoue, affiche le code d'erreur et revient aux options de source.
- Aucune nouvelle URL de flux TNT préconfigurée : les CGU [France Télévisions](https://www.francetelevisions.fr/cgu), [M6+](https://www.m6.fr/conditions-generales-d-utilisation) / [TF1+](https://www.tf1.fr/conditions-generales) et [ARTE](https://corporate.arte.tv/fr/conditions-generales-dutilisation-cgu/) ne documentent pas ici d'accès natif tiers exploitable sans accord. B.tv n'est pas une API de flux publics ; ne pas réutiliser ses identifiants, cookies, DRM ou jetons. [Le Multiposte Free](https://assistance.free.fr/articles/99) est documenté pour ses abonnés et son réseau local, non pour Bouygues.
- Les tests Java utilisent uniquement des URL fictives ; compilation et essais physiques restent distincts des vérifications de parsing.

## 1.3.0 — Indépendance opérateur (24 décembre 2026)

- Aucune dépendance à B.tv, Molotov ou un abonnement TV opérateur : leurs raccourcis ont été retirés. Les services de diffusion restent indépendants et peuvent nécessiter un compte gratuit, la publicité, un appareil compatible et une présence en France.
- Premier candidat de lecture intégrée : France 24, **lecteur officiel YouTube**, distinct d'un flux natif Media3. Depuis la chaîne France 24, sélectionner Regarder puis utiliser les commandes du lecteur officiel. En cas de refus, le bouton Ouvrir YouTube délègue au service externe ; france.tv reste proposé dans les sources. Aucune extraction vidéo ni lecture en arrière-plan.
- Les liens de TF1, TMC, TFX, LCI, TF1 Séries Films, M6, W9, Gulli, 6ter, BFMTV, RMC Découverte, LCP/Public Sénat et L'Équipe ciblent désormais des pages officielles de direct. Si l'application officielle reconnaît le lien Android, ouverture de ce lien ; sinon ouverture normale de l'application. La sélection du direct et la lecture ne sont pas garanties.
- Réglages > État des sources montre les configurations natives, le lecteur embarqué expérimental ou le service officiel installé / à ouvrir. Un état « configuré » n'est pas une preuve de lecture. Les programmes fictifs sont désactivés par défaut.
- Guide TV : après un premier import XMLTV réussi avec consentement explicite aux actualisations, l'adresse est conservée localement. Actualisation au démarrage puis toutes les trois heures lorsque l'application est ouverte ; actualisation manuelle possible. La grille reste en mémoire pendant la session. Retirer le guide révoque les futures actualisations (une requête déjà en cours peut se terminer, mais son résultat est ignoré).

**État du POC** : 0 flux TNT natifs préconfigurés, 1 lecteur officiel embarqué candidat (France 24), 27 destinations de chaînes. Le playback France 24, le D-pad, les demandes de consentement et les contrôles du lecteur restent à tester sur émulateur et sur Xiaomi TV Stick. L'application n'intègre pas les identifiants des diffuseurs et ne prétend pas disposer de droits sur les manifestes des chaînes.

Étude de sources et critères de validation : [docs/sources-gratuites.md](docs/sources-gratuites.md).

## 1.3.1 — France 24 : correction d'un direct indisponible

Le test utilisateur du 24 décembre a confirmé que le lecteur YouTube s'affichait mais refusait l'ancien identifiant vidéo (« This live stream recording is not available »). Cet identifiant a été exclu.

L'application essaie désormais les redirections HTTP de la [page de direct de la chaîne](https://www.youtube.com/channel/UCCCPCZNChQdGa9EkATeye4g/live) puis du [lien publié par France 24](https://f24.my/YTliveFR), sans charger de manifeste ni analyser de HTML. Seuls les hôtes et destinations attendus sont acceptés, avec limite de redirections et délais réseau. Si aucune URL de vidéo exploitable n'est fournie, elle affiche un état explicite et propose la page du direct officielle en externe. Un identifiant résolu ne prouve pas l'autorisation d'intégration ni la lecture effective : YouTube conserve ses contrôles. Aucun autre identifiant n'est codé en dur.

## 1.4.0 — Diagnostic avant achat

Le test utilisateur a confirmé que YouTube officiel refuse l'émulateur TV utilisé. Avant d'acheter un appareil, séparer la pile vidéo, le réseau et les droits des diffuseurs.

1. Réglages > Diagnostic vidéo > Lancer les 4 tests. La mire synthétique originale est silencieuse (H.264, 480×270, 24 i/s, 6 secondes), distribuée en HLS fMP4 et DASH avec les mêmes trois fragments. Les deux premiers tests lisent les assets de l'APK ; les deux derniers chargent les petits fichiers de test depuis les URL HTTPS du dépôt public GitHub. Ces fichiers ne sont pas un direct TNT, ni un service d'hébergement TV. Ils ne nécessitent ni compte ni abonnement.
2. Chaque essai doit rendre une première image puis atteindre la fin ; les quatre résultats et un indicateur Widevine déclaré sont affichés. L'indicateur ne teste ni acquisition de licence ni support DRM spécifique aux chaînes. Si le test HTTPS échoue alors que le test local marche, isoler l'accès réseau ou la distribution des fragments. Un échec local ne prouve pas une incompatibilité du matériel Xiaomi.
3. Depuis le Mac, récupérer le rapport après les tests : `~/Library/Android/sdk/platform-tools/adb logcat -d -s AntenneLab:I '*:S'`. Aucune URL privée ni identifiant ne sont journalisés dans ce diagnostic.
4. Option de recherche des directs par API : `python3 scripts/check-live-sources.py`. Ce script demande une clé personnelle YouTube Data API v3 (masquée, sans stockage), vérifie les métadonnées des directs publics déclarés intégrables sur les chaînes officielles France 24 et franceinfo, et affiche les liens de lecture officiels. Il ne récupère aucun média et ne prouve ni lecture sur l'appareil ni correspondance exacte avec la chaîne TNT. La clé doit être créée par l'utilisateur dans son projet Google Cloud, restreinte à cette API, et ne jamais être envoyée dans le chat ou le dépôt. La solution ne nécessite pas de serveur.
5. Le lecteur embarqué expérimental reste distinct du diagnostic.

Tests locaux : `bash tests/lab-media-test.sh` (FFmpeg/FFprobe), `python3 tests/check-live-sources-test.py`. La CI valide également ces tests. La mire est générable via `bash scripts/generate-lab-media.sh`, sans téléchargement ni audio. Les tests de décodage FFmpeg ne prouvent pas le décodage Android ; la preuve est le rapport produit sur l'émulateur ou le matériel.

Sources officielles : [Media3, compatibilité appareils](https://developer.android.com/media/media3/exoplayer/supported-devices), [Data API, search.list](https://developers.google.com/youtube/data/reference/rest/v3/search/list), [ressource videos](https://developers.google.com/youtube/data/reference/rest/v3/videos), [quotas](https://developers.google.com/youtube/data/determine_quota_cost).

## 1.5.0 — Qualification du direct Full HD

Sur l'émulateur Android TV API 36, les quatre tests 1.4.0 ont réussi : HLS local 904 ms, DASH local 286 ms, HLS HTTPS 1069 ms, DASH HTTPS 377 ms (mire silencieuse 480×270). Widevine L3 déclaré, aucune licence testée. Ce bilan n'est pas un test de chaîne TNT.

### Vrai flux HLS en continu (sans programme tiers)

Sur le Mac, démarrer l'émulateur puis, dans le dépôt :

```bash
brew install ffmpeg  # seulement si FFmpeg manque
python3 scripts/live-lab.py
```

Le script fabrique une mire H.264 Full HD 1920×1080, 24 images/s, sans son. La fenêtre de segments de deux secondes évolue en temps réel, au lieu de lire un fichier VOD. Il utilise un serveur HTTP temporaire uniquement sur 127.0.0.1 et un tunnel ADB reverse vers localhost:18765. Aucun port LAN ni serveur distant; Ctrl+C stoppe FFmpeg, le tunnel et efface les fichiers temporaires. En présence de plusieurs appareils, ajouter `--serial IDENTIFIANT_ADB`. Le reste de l'application exige toujours HTTPS pour les sources configurées.

Dans Antenne.tv : Réglages > Direct de test HD > Tester 45 s. Attendre la fin. Le résultat doit constater un manifeste live, au moins 40 secondes de lecture active sur 45, 300 images rendues au minimum et une hauteur vidéo de 1080 pixels. Ce test HLS est mono-débit : ne valide ni la HD des diffuseurs, ni leur accès Internet, ni leur DRM. Les mesures d'interruption et de retard dépendent du lecteur; elles ne constituent pas une mesure de latence de bout en bout.

### Diagnostic individuel

Dans les options d'une chaîne disposant d'un flux HTTPS autorisé configuré, choisir « Tester le direct (45 s) ». Le diagnostic utilise la même construction de MediaItem que la lecture ordinaire. Il mesure la première image, le statut direct, la résolution, les images rendues, les interruptions, la lecture active et, si une licence Widevine est renseignée, l'événement de chargement des clés. Il ne valide une source protégée que si cet événement a été observé et la lecture effective a satisfait les critères. Le dernier verdict (sans URL ni identifiant) apparaît dans État des sources; il est effacé si la configuration change. Les anciennes démos distantes sont remplacées par les mires originales silencieuses. Aucune licence ou source TNT n'est ajoutée par défaut.

### Sources TV : état de faisabilité

Les applications officielles restent des voies d'accès séparées. La possibilité de visionner gratuitement une chaîne sur son site ne prouve pas l'autorisation d'exploiter son manifeste dans un autre lecteur. Les CGU [M6+](https://www.m6.fr/conditions-generales-d-utilisation) prévoient un compte et, sur TV compatible, l'appairage; [France Télévisions](https://www.francetelevisions.fr/cgu) permet l'export du player selon ses conditions, pas l'extraction arbitraire du flux; [ARTE](https://corporate.arte.tv/fr/conditions-generales-dutilisation-cgu/) réserve l'intégration aux codes générés pour les vidéos éligibles. Aucun manifeste natif TNT tiers confirmé pour TF1/M6. Ne pas réutiliser les jetons ou contourner les DRM. Le script de recherche YouTube reste une option de vérification des métadonnées des directs officiels; il ne constitue pas un validateur de lecture native.

Références techniques : [Media3 DASH](https://developer.android.com/media/media3/exoplayer/dash), [configuration réseau Android et ADB reverse](https://developer.android.com/codelabs/android-network-security-config?hl=fr), [Widevine](https://developers.google.com/widevine/drm/overview).

France 24 : correction de la destination qui pointait vers france.tv; le catalogue propose désormais [France 24 - Android TV](https://play.google.com/store/apps/details?id=com.france24.androidapp.gtv) et son propre site. [TV5MONDE Europe](https://play.google.com/store/apps/details?id=fr.tv5monde.androidtv) est également référencée. Leur compatibilité/disponibilité Play Store sur l’émulateur français reste à tester. Le lecteur YouTube expérimental de France 24 n’est plus l’action principale : l’application officielle installée est prioritaire, sinon le menu des sources s’ouvre.
