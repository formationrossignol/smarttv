# Protocole de validation

## État initial – 23 décembre 2026

| Cas | Statut |
|---|---|
| Démo DASH claire | Non exécutée sur Android |
| Démo DASH Widevine | Non exécutée sur Android |
| Lecture native TF1 | Bloquée : source directe et permission non identifiées |
| Lecture native M6 | Bloquée : source directe et permission non identifiées |
| Navigation D-pad, animations | À valider sur émulateur et Stick |
| Test HDCP / codecs physiques | À faire |

Les tickets publics de Catch-up TV & More documentent des intégrations historiques et des incidents, pas une garantie de fonctionnement actuel ni une autorisation d'intégration. Exemples : [M6 #1683](https://github.com/Catch-up-TV-and-More/plugin.video.catchuptvandmore/issues/1683), [TF1/W9 #1758](https://github.com/Catch-up-TV-and-More/plugin.video.catchuptvandmore/issues/1758). La documentation [Media3 DRM](https://developer.android.com/media/media3/exoplayer/drm) décrit le support Widevine. Les échantillons viennent du [catalogue ExoPlayer de démonstration](https://github.com/google/ExoPlayer/blob/release-v2/demos/main/src/main/assets/media.exolist.json). Les références de test peuvent changer : vérifier leur disponibilité sans substituer de flux tiers non autorisé.

## Séquence

1. Compiler, installer et ouvrir sur émulateur TV, puis sur Xiaomi TV Stick 4K Gen 2.
2. Tester DASH clair, mesurer première image, vérifier image/son.
3. Tester Widevine via la licence de démonstration publiée, noter le résultat (un échec émulateur ne préjuge pas du matériel réel).
4. Tester le focus D-pad, les retours, la mise en veille, le redémarrage, la coupure de réseau.
5. Obtenir auprès de [TF1+](https://help.tf1.fr/hc/fr/articles/33894269497618-Besoin-de-nous-contacter) et [M6+](https://support.m6plus.m6.fr/hc/fr/requests/new) une réponse écrite sur la possibilité d'intégrer un lecteur tiers personnel : URL/API documentée, compte gratuit, licences et publicité.
6. Seulement si les deux sources sont autorisées : saisir les manifestes et licences fournis, noter première image et son, vérifier 2 heures de lecture et 100 changements de chaîne (si flux compatibles).
7. GO produit seulement si TF1 ET M6 sont accessibles gratuitement et de façon autorisée dans Media3, pas simplement via le site officiel.

## Résultat à renseigner par appareil

| Date | Appareil/OS | Source | Image | Son | Première image ms | Durée | Interruptions | Résultat |
|---|---|---|---|---|---|---|---|---|
| | | | | | | | | |

Ne jamais mettre de jetons, secrets, cookies, manifestes privés ou identifiants dans un ticket, un commit ou les logs.

## Interface v0.2 – tests TV à ajouter

- Vérifier le focus oral/visuel et les actions OK/Retour sur chaque bouton.
- Confirmer que le panneau Laboratoire s'ouvre et se ferme sans masquer les chaînes.
- Démarrer un flux de démonstration et vérifier la disparition progressive de l'écran d'attente.
- Entrer en plein écran puis en sortir avec Retour ou OK ; confirmer le retour du focus.
- Tester la lisibilité et l'absence de débordement à 720p et 1080p, avec tailles de police par défaut et agrandies.
- Contrôler que les animations n'entraînent pas d'images perdues sur le Stick.

## Catalogue v0.3

- Numérotation : [Arcom](https://www.arcom.fr/television-et-video-la-demande/la-numerotation-des-chaines).
- Destination officielle : [TF1+](https://play.google.com/store/apps/details?id=fr.tf1.mytf1), [M6+](https://play.google.com/store/apps/details?id=fr.m6.m6replay), [france.tv](https://play.google.com/store/apps/details?id=fr.francetv.pluzz), [RMC+ TV](https://play.google.com/store/apps/details?id=com.nextinteractive.rmcbfmplay.tv), [ARTE](https://play.google.com/store/apps/details?id=tv.arte.plus7), [CANAL+](https://play.google.com/store/apps/details?id=com.canal.android.canal), [T18](https://t18.fr/direct), [NOVO19](https://www.tf1.fr/novo19/direct), [L’Équipe](https://www.lequipe.fr/tv/en-direct/).
- Option Molotov Basic : exclusivement pour les chaînes figurant dans la [liste officielle gratuite](https://aide.molotov.tv/hc/fr/articles/7729126838673-Offre-de-base-de-Molotov-gratuite), en France métropolitaine. Pour LCP / Public Sénat et TV5 Monde, route france.tv (pas de promesse Molotov Basic).
- Tester les 27 positions et la navigation par défilement horizontal. Vérifier indépendamment la présence et le lancement TV des applications réelles; les ID Google Play ne garantissent pas la disponibilité sur chaque modèle.
- L'image d'ambiance est générée, non issue des chaînes ni d'un EPG. Vérifier le masquage de l'image lors de la première frame réelle, les effets de contraste des panneaux et le focus sur télécommande.

### V0.9 — Parcours visuel

1. Démarrer l'application : logo animé, horloge, carte sélectionnée, titre de démonstration. Naviguer entre TF1, M6 et une chaîne d'actualité ; vérifier que le visuel d'ambiance change sans flash sombre.
2. Marquer deux chaînes par l'étoile ou un appui long, ouvrir Favoris, retirer une chaîne, redémarrer et vérifier les favoris conservés. Depuis Guide TV, ouvrir une chaîne non favorite.
3. Importer une grille autorisée avec catégories et images ; vérifier le programme actuel, sa progression et le programme suivant. Tester une image absente et une image claire ou sombre.
4. Activer les aperçus dans Réglages, configurer uniquement un manifeste autorisé. Après le retour à l'accueil, maintenir le focus deux secondes : aperçu silencieux. Changer de chaîne, ouvrir un dialogue, attendre quinze secondes ou lancer la lecture : l'aperçu doit être libéré. Une chaîne sans manifeste ne doit pas déclencher de vidéo.
5. Lire un échantillon de laboratoire, passer en plein écran ; les contrôles doivent disparaître après quatre secondes, réapparaître au D-pad et permettre pause, reprise et sortie. Retour doit interrompre la lecture en mode navigation.
