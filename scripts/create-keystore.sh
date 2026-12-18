#!/usr/bin/env bash
# Erzeugt einmalig den Release-Schlüssel und trägt die Zugangsdaten in
# ~/.gradle/gradle.properties ein. Keystore und Passwort bleiben außerhalb des Repos.
# WICHTIG: ~/.android/intervall-release.jks sichern – ohne ihn lassen sich spätere
# Versionen nicht als Update installieren.
set -euo pipefail

STORE="$HOME/.android/intervall-release.jks"
PROPS="$HOME/.gradle/gradle.properties"
ALIAS="intervall"
JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}"

if [[ -f "$STORE" ]]; then
    echo "Keystore existiert bereits: $STORE"
    exit 0
fi

mkdir -p "$(dirname "$STORE")" "$(dirname "$PROPS")"
PASSWORD="$(head -c 32 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 32)"

"$JAVA_HOME/bin/keytool" -genkeypair -v \
    -keystore "$STORE" -storetype PKCS12 \
    -alias "$ALIAS" -keyalg RSA -keysize 4096 -validity 10000 \
    -storepass "$PASSWORD" -keypass "$PASSWORD" \
    -dname "CN=Intervall, O=Privat" >/dev/null 2>&1
chmod 600 "$STORE"

touch "$PROPS"
chmod 600 "$PROPS"
sed -i '/^INTERVALL_/d' "$PROPS"
cat >> "$PROPS" <<PROPS_EOF
INTERVALL_STORE_FILE=$STORE
INTERVALL_STORE_PASSWORD=$PASSWORD
INTERVALL_KEY_ALIAS=$ALIAS
INTERVALL_KEY_PASSWORD=$PASSWORD
PROPS_EOF

echo "Keystore erstellt: $STORE"
echo "Zugangsdaten eingetragen in: $PROPS"
