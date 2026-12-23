#!/usr/bin/env bash
# Install and launch Antenne.tv from GitHub Actions on one selected Android TV.
# Compatible with macOS Bash 3.2; also usable with an existing SDK on Linux.
set -euo pipefail

REPO="formationrossignol/smarttv"
WORKFLOW="android.yml"
ARTIFACT="antenne-poc-debug"
PACKAGE="fr.antenne.poc"
ACTIVITY="$PACKAGE/.MainActivity"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
DEVICE="" AVD="" PAIR="" RUN="" APK="" SETUP=0 LOCAL_SIGN=0
WORK="" SERIAL=""
say() { printf '\n[antenne.tv] %s\n' "$*"; }
die() { printf '\n[antenne.tv] ERREUR : %s\n' "$*" >&2; exit 1; }
usage() {
  cat <<'HELP'
Antenne.tv — déploiement depuis Mac

  bash scripts/deploy-mac.sh --setup --avd AntenneTV
  bash scripts/deploy-mac.sh --setup --device 192.168.1.50:5555
  bash scripts/deploy-mac.sh --device 192.168.1.50:37123 --pair 192.168.1.50:42111
  bash scripts/deploy-mac.sh --device 192.168.1.50:5555 --local-sign

Options :
  --setup          Installer gh / Android Platform Tools manquants via Homebrew.
  --avd NOM        Démarrer ou réutiliser un AVD Android TV existant.
  --device CIBLE   IP:port ADB ou numéro de série d'un appareil déjà connecté.
  --pair IP:PORT   Appairer par code sur Android TV compatible (port d'appairage).
  --run ID         Télécharger un build GitHub Actions précis.
  --apk CHEMIN     Installer un APK local, sans GitHub CLI.
  --local-sign     Signer avec une clé de développement locale persistante.
                   Nécessite apksigner (SDK Build Tools) + JDK + openssl.
  --help           Afficher cette aide.

Sans --avd ni --device : utiliser uniquement un appareil ADB connecté,
ou démarrer l'unique AVD installé. Si plusieurs cibles, préciser laquelle.
Sans --run ni --apk : télécharger le dernier build réussi de main (push).
Aucune désinstallation ni effacement de données automatique.
HELP
}
need_value() { [[ $# -ge 2 && -n "$2" && "$2" != --* ]] || die "Valeur manquante pour $1"; }
while [[ $# -gt 0 ]]; do
  case "$1" in
    --setup) SETUP=1; shift ;;
    --local-sign) LOCAL_SIGN=1; shift ;;
    --avd) need_value "$@"; AVD="$2"; shift 2 ;;
    --device) need_value "$@"; DEVICE="$2"; shift 2 ;;
    --pair) need_value "$@"; PAIR="$2"; shift 2 ;;
    --run) need_value "$@"; RUN="$2"; shift 2 ;;
    --apk) need_value "$@"; APK="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) die "Option inconnue : $1 (voir --help)" ;;
  esac
done
[[ -z "$AVD" || -z "$DEVICE" ]] || die "Choisir --avd ou --device, pas les deux."
[[ -z "$PAIR" || ( -n "$DEVICE" && "$DEVICE" == *:* && -z "$AVD" ) ]] || die "--pair exige --device IP:port de connexion."
[[ -z "$APK" || -z "$RUN" ]] || die "Choisir --apk ou --run, pas les deux."
[[ -z "$RUN" || "$RUN" =~ ^[0-9]+$ ]] || die "Identifiant de workflow invalide."
[[ -z "$APK" || -f "$APK" ]] || die "APK introuvable : $APK"
[[ -z "$DEVICE" || "$DEVICE" != -* ]] || die "Numéro de série invalide."
[[ -z "$PAIR" || "$PAIR" == *:* && "$PAIR" != -* ]] || die "Adresse d'appairage invalide."

# Homebrew peut être installé hors PATH, sur Mac M-series ou Intel.
for brew_dir in /opt/homebrew/bin /usr/local/bin; do
  [[ ! -x "$brew_dir/brew" ]] || export PATH="$brew_dir:$PATH"
done
find_adb() {
  if [[ -x "$SDK/platform-tools/adb" ]]; then printf '%s\n' "$SDK/platform-tools/adb"; else command -v adb; fi
}
brew_install() {
  command -v brew >/dev/null 2>&1 || die "Installer Homebrew depuis https://brew.sh/ puis relancer avec --setup."
  brew install "$@"
}
ADB="$(find_adb || true)"
if [[ -z "$ADB" && $SETUP -eq 1 ]]; then
  say "Installation des Android Platform Tools via Homebrew"
  brew_install --cask android-platform-tools
  ADB="$(find_adb || true)"
fi
[[ -n "$ADB" ]] || die "ADB manquant. Relancer avec --setup ou installer Android SDK Platform Tools."
if [[ -z "$APK" ]]; then
  if ! command -v gh >/dev/null 2>&1 && [[ $SETUP -eq 1 ]]; then
    say "Installation de GitHub CLI via Homebrew"
    brew_install gh
  fi
  command -v gh >/dev/null 2>&1 || die "GitHub CLI manquant. Relancer avec --setup ou utiliser --apk."
  if ! gh auth status --hostname github.com >/dev/null 2>&1; then
    [[ -t 0 ]] || die "Connectez-vous avec gh auth login --hostname github.com avant de relancer."
    say "Connexion GitHub (confirmation dans le navigateur)"
    gh auth login --hostname github.com --web
  fi
fi
WORK="$(mktemp -d "${TMPDIR:-/tmp}/antenne-deploy.XXXXXX")"
trap '[[ -z "$WORK" ]] || rm -rf -- "$WORK"' EXIT

# Récupère un artefact du dernier workflow push réussi sur main.
if [[ -z "$APK" ]]; then
  if [[ -z "$RUN" ]]; then
    RUN="$(gh run list -R "$REPO" -w "$WORKFLOW" -b main -e push -s success -L 1 --json databaseId --jq '.[0].databaseId // empty')"
  fi
  [[ "$RUN" =~ ^[0-9]+$ ]] || die "Aucun build réussi trouvé. Vérifier https://github.com/$REPO/actions."
  say "Téléchargement de l'APK (workflow $RUN)"
  gh run download "$RUN" -R "$REPO" -n "$ARTIFACT" -D "$WORK/download" || die "Artefact introuvable ou expiré. Vérifier le workflow $RUN."
  APK="$(find "$WORK/download" -type f -name 'app-debug.apk' -print | head -n 1)"
  [[ -n "$APK" && -f "$APK" ]] || die "APK app-debug.apk absent de l'artefact."
fi

# Option destinée aux mises à jour successives : réutilise la même signature
# locale plutôt que les clés debug éphémères des runners GitHub Actions.
if [[ $LOCAL_SIGN -eq 1 ]]; then
  SIGNER="$SDK/build-tools/35.0.0/apksigner"
  if [[ ! -x "$SIGNER" ]]; then
    SIGNER="$(find "$SDK/build-tools" -type f -name apksigner -print 2>/dev/null | sort | tail -n 1 || true)"
  fi
  [[ -n "$SIGNER" && -x "$SIGNER" ]] || die "Installer Android SDK Build Tools 35.0.0 depuis Android Studio > SDK Manager."
  if [[ -z "${JAVA_HOME:-}" && -x /usr/libexec/java_home ]]; then
    JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
    [[ -z "$JAVA_HOME" ]] || export JAVA_HOME PATH="$JAVA_HOME/bin:$PATH"
  fi
  command -v keytool >/dev/null 2>&1 || die "JDK 17 requis pour la signature locale."
  command -v openssl >/dev/null 2>&1 || die "openssl requis pour la signature locale."
  KEY_DIR="$HOME/.config/antenne-tv/deploy"
  KEYSTORE="$KEY_DIR/antenne-dev.p12"
  PASSFILE="$KEY_DIR/keystore.pass"
  (umask 077; mkdir -p "$KEY_DIR"; chmod 700 "$KEY_DIR")
  if [[ ! -f "$KEYSTORE" && ! -f "$PASSFILE" ]]; then
    say "Création d'une clé de développement privée sur ce Mac"
    (umask 077; openssl rand -hex 24 > "$PASSFILE")
    ANTENNE_KEY_PASS="$(cat "$PASSFILE")"; export ANTENNE_KEY_PASS
    if ! keytool -genkeypair -storetype PKCS12 -keystore "$KEYSTORE" -alias antenne-dev -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Antenne TV Local Development" -storepass:env ANTENNE_KEY_PASS -keypass:env ANTENNE_KEY_PASS -noprompt; then
      die "Création de clé incomplète. Inspecter $KEY_DIR avant de réessayer."
    fi
    chmod 600 "$KEYSTORE"
  fi
  [[ -f "$KEYSTORE" && -f "$PASSFILE" ]] || die "Clé ou mot de passe manquant. Ne pas régénérer la clé si l'application est déjà installée."
  chmod 600 "$KEYSTORE" "$PASSFILE"
  ANTENNE_KEY_PASS="$(cat "$PASSFILE")"; export ANTENNE_KEY_PASS
  say "Signature locale persistante"
  "$SIGNER" sign --ks "$KEYSTORE" --ks-key-alias antenne-dev --ks-pass env:ANTENNE_KEY_PASS --key-pass env:ANTENNE_KEY_PASS --out "$WORK/signed.apk" "$APK"
  unset ANTENNE_KEY_PASS
  "$SIGNER" verify "$WORK/signed.apk" || die "La signature locale n'a pas pu être vérifiée."
  APK="$WORK/signed.apk"
fi

"$ADB" start-server >/dev/null
online_devices() { "$ADB" devices | awk 'NR > 1 && $2 == "device" {print $1}'; }
is_online() { online_devices | grep -Fxq -- "$1"; }
EMULATOR="$SDK/emulator/emulator"
if [[ ! -x "$EMULATOR" ]]; then EMULATOR="$(command -v emulator || true)"; fi
# Demande une cible explicite en cas d'ambiguïté.
if [[ -z "$AVD" && -z "$DEVICE" ]]; then
  DEVICES="$(online_devices)"
  COUNT="$(printf '%s\n' "$DEVICES" | awk 'NF{n++} END{print n+0}')"
  if [[ "$COUNT" -eq 1 ]]; then DEVICE="$DEVICES"
  elif [[ "$COUNT" -gt 1 ]]; then die "Plusieurs appareils ADB : utilisez --device ou --avd.";
  elif [[ -n "$EMULATOR" ]]; then
    AVDS="$("$EMULATOR" -list-avds)"
    COUNT="$(printf '%s\n' "$AVDS" | awk 'NF{n++} END{print n+0}')"
    [[ "$COUNT" -eq 1 ]] || die "Créer un AVD TV dans Android Studio Device Manager ou indiquer --avd NOM."
    AVD="$AVDS"
  else die "Aucun appareil ADB. Utiliser --device IP:port ou créer un AVD Android TV."; fi
fi
if [[ -n "$AVD" ]]; then
  [[ -n "$EMULATOR" ]] || die "Android Emulator absent. Installer Android Studio et le composant Emulator."
  "$EMULATOR" -list-avds | grep -Fxq -- "$AVD" || die "AVD '$AVD' inconnu. Créer un profil TV avec API >=29 dans Device Manager."
  find_avd_serial() {
    local id name
    for id in $(online_devices); do
      [[ "$id" == emulator-* ]] || continue
      name="$("$ADB" -s "$id" emu avd name 2>/dev/null | head -n 1 | tr -d '\r' || true)"
      [[ "$name" != "$AVD" ]] || { printf '%s\n' "$id"; return 0; }
    done
    return 1
  }
  SERIAL="$(find_avd_serial || true)"
  if [[ -z "$SERIAL" ]]; then
    say "Démarrage de l'émulateur $AVD"
    LOG_DIR="$HOME/.config/antenne-tv"
    mkdir -p "$LOG_DIR"
    nohup "$EMULATOR" -avd "$AVD" -no-snapshot-load > "$LOG_DIR/emulator.log" 2>&1 </dev/null &
    for ((i=0;i<120;i++)); do
      SERIAL="$(find_avd_serial || true)"
      [[ -z "$SERIAL" ]] || break
      sleep 2
    done
    [[ -n "$SERIAL" ]] || die "L'émulateur ne répond pas. Journal : $LOG_DIR/emulator.log"
  fi
else
  if [[ -n "$PAIR" ]]; then
    say "Appairage ADB : saisissez le code affiché par la TV"
    "$ADB" pair "$PAIR"
  fi
  SERIAL="$DEVICE"
  if [[ "$DEVICE" == *:* ]]; then
    say "Connexion à $DEVICE"
    "$ADB" connect "$DEVICE"
  fi
fi

say "Attente du démarrage : $SERIAL"
READY=0
for ((i=0;i<120;i++)); do
  if is_online "$SERIAL"; then
    BOOT="$("$ADB" -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
    if [[ "$BOOT" == 1 ]]; then READY=1; break; fi
  fi
  sleep 2
done
[[ "$READY" -eq 1 ]] || die "Appareil non disponible. Vérifier le réseau, le débogage et la confirmation affichée sur la TV."
API="$("$ADB" -s "$SERIAL" shell getprop ro.build.version.sdk | tr -d '\r')"
[[ "$API" =~ ^[0-9]+$ && "$API" -ge 29 ]] || die "Android API 29 minimum requis (API détectée : $API)."
FEATURES="$("$ADB" -s "$SERIAL" shell pm list features | tr -d '\r')"
[[ "$FEATURES" == *android.software.leanback* || "$FEATURES" == *android.hardware.type.television* ]] || die "Cible non Android TV. Choisir un AVD TV ou le Xiaomi TV Stick."

say "Installation ou mise à jour sur $SERIAL"
if ! RESULT="$("$ADB" -s "$SERIAL" install -r "$APK" 2>&1)"; then
  printf '%s\n' "$RESULT" >&2
  if [[ "$RESULT" == *UPDATE_INCOMPATIBLE* ]]; then
    die "Signature différente : aucune désinstallation automatique. Pour les prochains déploiements, utiliser systématiquement --local-sign dès la première installation. Une désinstallation manuelle effacerait les favoris."
  fi
  die "Installation refusée. Les données existantes n'ont pas été effacées."
fi
printf '%s\n' "$RESULT"
"$ADB" -s "$SERIAL" shell pm path "$PACKAGE" | grep -q '^package:' || die "Package non trouvé après l'installation."
say "Lancement d'Antenne.tv"
LAUNCH="$("$ADB" -s "$SERIAL" shell am start -W -n "$ACTIVITY")"
printf '%s\n' "$LAUNCH"
[[ "$LAUNCH" != *"Error"* && "$LAUNCH" != *"Exception"* ]] || die "Lancement Android refusé."
say "Installation terminée. Antenne.tv est lancé sur $SERIAL."
