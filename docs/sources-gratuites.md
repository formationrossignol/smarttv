# Sources sans abonnement TV ni tuner — 24 décembre 2026

## Décision de conception

Ne pas dépendre de l'opérateur. Ordre : manifeste natif dont l'autorisation est déclarée par l'utilisateur, lecteur officiel embarqué quand documenté, application officielle, page officielle. Un échec natif propose les autres chemins plutôt que de récupérer des jetons ou contourner des restrictions.

| Chaînes | Accès gratuit officiel | Intégration retenue |
|---|---|---|
| TF1, TMC, TFX, LCI, TF1 Séries Films | [TF1+](https://help.tf1.fr/hc/fr/articles/16165603277074-TF1-une-offre-payante-ou-gratuite), [plan du site](https://www.tf1.fr/plan-du-site) | Liens de directs, application officielle |
| M6, W9, 6ter, Gulli | [M6+](https://www.m6.fr/conditions-generales-d-utilisation), art. 2 | Liens de directs, application officielle |
| France 2, 3, 4, 5, franceinfo | [france.tv sur TV](https://www.francetelevisions.fr/et-vous/notre-tele/comment-regarder-francetv-sur-votre-televiseur-18292) | Application officielle |
| ARTE | [Aide ARTE](https://faq.arte.tv/hc/fr/articles/18704301124124-Regardez-ARTE-sur-tous-vos-%C3%A9crans) | Application et direct officiel |
| LCP/Public Sénat, NOVO19, L'Équipe | [liste des partenaires en direct de TF1+](https://help.tf1.fr/hc/fr/articles/31065530854674-Puis-je-visionner-d-autres-cha%C3%AEnes-TV-que-celles-du-Groupe-TF1-sur-la-plateforme-TF1) | Application TF1+ et pages de directs |
| BFMTV, RMC Découverte | [RMC+](https://www.rmcbfmplay.com/direct-tv/bfm-tv), [RMC Découverte](https://www.rmcbfmplay.com/direct-tv/rmc-decouverte) | Application et pages officielles |
| France 24 | [France Médias Monde](https://www.francemediasmonde.com/fr/actualites/france-24-en-francais-desormais-disponible-sur-la-plateforme-france-tv/), [chaîne YouTube officielle](https://www.youtube.com/channel/UCCCPCZNChQdGa9EkATeye4g), [vidéo de direct](https://www.youtube.com/watch?v=l8PMl7tUDIE) | Lecteur embarqué expérimental + YouTube externe + france.tv |
| CNEWS, CSTAR, T18, RMC Story, RMC Life, TV5MONDE | Destinations officielles existantes du catalogue | À valider individuellement, pas de promesse de lecture gratuite sur tous les dispositifs |

## Open source : enseignements

- [Free-TV/IPTV](https://github.com/Free-TV/IPTV) documente une liste de chaînes, mais l'origine d'un lien n'établit pas l'autorisation d'exploiter un manifeste dans un autre lecteur.
- [Streamlink](https://github.com/streamlink/streamlink) et [l'extension Kodi france.tv](https://github.com/melmorabity/plugin.video.francetv) illustrent l'intégration technique. Le code libre n'accorde pas les droits de diffusion des programmes. Pas de récupération d'API privées, de headers d'authentification, de sessions ou de flux issus de ces listes.
- [XML TV Fr](https://xmltvfr.fr/xmltv.php) reste un candidat de grille, import conditionné à l'autorisation de l'utilisateur. Aucun guide ni image n'est automatiquement importé avant consentement.
- [Dailymotion](https://developers.dailymotion.com/reference/migration-guide-new-embed-endpoint) exige un Player ID valide pour embarquer ses contenus ; pas d'usage d'un ID emprunté ni d'ancien endpoint. CNEWS est diffusé sur ce service mais non intégré ici.

## Lecteur officiel embarqué : protocole

Les [conditions YouTube](https://www.youtube.com/t/terms) prévoient le lecteur intégré. [Documentation Google](https://developers.google.com/youtube/terms/required-minimum-functionality) : identité d'application dans Referer, taille suffisante, aucune superposition ni modification de la publicité/des contrôles, WebView système. [Référence IFrame](https://developers.google.com/youtube/iframe_api_reference) : l'intégrité de l'application peut être vérifiée. Le lecteur a ses propres restrictions, y compris l'autorisation d'intégration par l'éditeur. L'identifiant de la vidéo peut changer ; il n'est pas résolu par scraping.

Validation à faire sur Android TV 16 arm64 et Xiaomi physique :
1. Installer l'APK, vérifier que les réglages ne proposent plus B.tv ni Molotov.
2. Choisir France 24, Regarder, vérifier le chargement du lecteur, play via D-pad et une image réellement en direct. Noter date/appareil/version et éventuel message du lecteur. Tester Retour et que la lecture s'arrête hors écran.
3. En cas de blocage YouTube, utiliser Ouvrir YouTube ou france.tv depuis le menu Sources. Ne pas contourner les restrictions.
4. TF1 et M6 : tester ouverture du lien ou de l'application, connexion gratuite et direct depuis le service. Ne pas qualifier une redirection de lecture intégrée.
5. Importer une grille autorisée, vérifier horaires réels, relance et retrait de l'autorisation.
6. Tester HLS/DASH/Widevine avec les sources autorisées déjà prévues dans le laboratoire ; aucun échantillon de test ne constitue une chaîne TNT.

Compilation et tests Java ne prouvent pas la lecture sur un appareil. Aucun média n'a été récupéré durant cette étude.

### Retour du test utilisateur — 24 décembre 2026

L'ancien identifiant France 24 indiqué ci-dessus est indisponible ; ne plus l'utiliser. Le lien du direct publié dans la description de la [chaîne officielle France 24 en anglais](https://www.youtube.com/channel/UCQfwfsi5VrQ8yKZ-UWmAEFg) renvoie à https://f24.my/YTliveFR. La version 1.3.1 tente uniquement les redirections publiques depuis la page de direct de la chaîne et ce lien. La destination réelle de ces redirections n'a pas été vérifiée depuis notre environnement, et la résolution peut échouer si YouTube renvoie une page HTML plutôt qu'une redirection. Dans ce cas, ouvrir la page du direct officielle, sans contournement.

## Critère d'achat — 1.4.0

- L'émulateur utilisateur affiche un refus de compatibilité dans YouTube officiel ; le résolveur de liens n'a pas trouvé de vidéo valide. Ne pas traiter ces deux symptômes comme une preuve d'incompatibilité Xiaomi.
- Priorité : 4 tests de lecture de la mire locale/HTTPS, puis validation sur les services officiels. L'indication Widevine est descriptive seulement.
- L'API documentée [search.list](https://developers.google.com/youtube/data/reference/rest/v3/search/list) filtre les diffusions actives et intégrables ; [videos](https://developers.google.com/youtube/data/reference/rest/v3/videos) permet de contrôler le statut et les horaires du direct. Un script local vérifie ces champs pour France 24 / franceinfo, sans secret dans le dépôt. Ne pas qualifier les résultats de chaînes natives ; la lecture demeure dans le lecteur YouTube officiel, si celui-ci l'autorise.
- Les sources tierces recensées n'apportent pas d'autorisation vérifiable d'utiliser les manifestes des diffuseurs. Aucun nouveau flux TNT natif n'a donc été préconfiguré. Les portails officiels de l'Assemblée nationale/Sénat ne constituent pas les chaînes TNT LCP/Public Sénat 24 h/24, et sont parfois hors séance.
