#!/bin/bash
# استرجاع مفتاح توقيع يلا نشوف من نسخة base64، والتأكد إنه نفس المفتاح المثبت.
# الاستخدام: keystore/restore.sh <ملف-base64>   أو   cat base64.txt | keystore/restore.sh
set -e
APP=$(cd "$(dirname "$0")/.." && pwd)
OUT="$APP/keystore/keystore.jks"
SRC=${1:-}
if [ -n "$SRC" ]; then
  B64_FILE="$SRC"
else
  B64_FILE=$(mktemp)
  cat > "$B64_FILE"
fi
if [ ! -r "$B64_FILE" ]; then
  printf '%s\n' "مش لاقي ملف الـbase64: $B64_FILE" >&2
  exit 1
fi
: "${KSPASS:?عيّن KSPASS بكلمة سر المخزن (الحقل storepass في الخزنة)}"

tr -d '[:space:]' < "$B64_FILE" | base64 -d > "$OUT"
chmod 600 "$OUT"

JAVA_HOME=${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")}
KEYTOOL="$JAVA_HOME/bin/keytool"
[ -x "$KEYTOOL" ] || KEYTOOL=keytool

GOT=$("$KEYTOOL" -list -v -keystore "$OUT" -storepass "$KSPASS" 2>/dev/null \
  | awk -F': ' '/SHA256:/ {print $2; exit}' | tr -d ':' | tr 'A-Z' 'a-z')
WANT=$(tr -d '[:space:]' < "$APP/keystore/fingerprint.txt" | tr 'A-Z' 'a-z')

if [ "$GOT" != "$WANT" ]; then
  printf '%s\n' "المفتاح المسترجع بصمته $GOT، والمثبتة $WANT — مش نفس المفتاح." >&2
  rm -f "$OUT"
  exit 1
fi
printf '%s\n' "المفتاح اترجع في $OUT وبصمته مطابقة: $GOT"
