#!/usr/bin/env bash
set -Eeuo pipefail

LOG=/tmp/sizecraft-codespace-deploy.log
exec > >(tee "$LOG") 2>&1
REPO="shako650/sizecraft-vps-deploy"
REPORT=/tmp/deploy-result.md

upload_report() {
  local status="$1"
  {
    echo "# SizeCraft VPS deployment: $status"
    echo ""
    echo '```text'
    tail -n 220 "$LOG"
    echo '```'
  } > "$REPORT"
  local encoded sha
  encoded="$(base64 -w0 "$REPORT")"
  sha="$(gh api "repos/$REPO/contents/results/deploy-result.md" --jq '.sha' 2>/dev/null || true)"
  if [ -n "$sha" ]; then
    gh api -X PUT "repos/$REPO/contents/results/deploy-result.md" -f message="Deploy result update" -f content="$encoded" -f branch="main" -f sha="$sha" >/dev/null || true
  else
    gh api -X PUT "repos/$REPO/contents/results/deploy-result.md" -f message="Deploy result" -f content="$encoded" -f branch="main" >/dev/null || true
  fi
}
trap 'code=$?; if [ $code -eq 0 ]; then upload_report "SUCCESS"; else upload_report "FAILED ($code)"; fi' EXIT

echo "== SizeCraft full build and VPS deployment =="
if [ -z "${VPS_SSH_PASSWORD:-}" ]; then
  echo "ERROR: Codespaces secret VPS_SSH_PASSWORD is missing or not granted to this repository."
  exit 1
fi
export SSHPASS="$VPS_SSH_PASSWORD"

sudo apt-get update -qq
sudo apt-get install -y -qq unzip zip curl sshpass iproute2 python3

echo "== Gradle 8.7 =="
if [ ! -x /tmp/gradle-8.7/bin/gradle ]; then
  curl -fsSL https://services.gradle.org/distributions/gradle-8.7-bin.zip -o /tmp/gradle.zip
  unzip -q /tmp/gradle.zip -d /tmp
fi
GRADLE=/tmp/gradle-8.7/bin/gradle

echo "== Placeholder PNG icon for server jar =="
python3 - <<'PY'
from pathlib import Path
import struct, zlib
def chunk(t, data):
    return struct.pack('>I', len(data)) + t + data + struct.pack('>I', zlib.crc32(t + data) & 0xffffffff)
def make_png(path):
    w, h = 16, 16
    raw = b''.join(b'\x00' + b'\x00\xaa\xff\xff' * w for _ in range(h))
    png = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 2, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND', b'')
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    Path(path).write_bytes(png)
make_png('mods/sizecraft/src/main/resources/assets/sizecraft/icon.png')
make_png('mods/accounts/src/main/resources/assets/sizecraft_accounts/icon.png')
PY

echo "== Build SizeCraft 1.8.5 server mod =="
(cd mods/sizecraft && "$GRADLE" clean build -x test --no-daemon --no-configuration-cache)
test -f mods/sizecraft/build/libs/sizecraft-1.8.5.jar

echo "== Build Accounts 2.0 server mod =="
(cd mods/accounts && "$GRADLE" clean build -x test --no-daemon --no-configuration-cache)
test -f mods/accounts/build/libs/sizecraft-accounts-2.0.0.jar

echo "== Official Fabric server runtime =="
RUNTIME="$PWD/server-runtime"
rm -rf "$RUNTIME"
mkdir -p "$RUNTIME/mods" "$RUNTIME/config"
curl -fsSL https://maven.fabricmc.net/net/fabricmc/fabric-installer/1.0.1/fabric-installer-1.0.1.jar -o /tmp/fabric-installer.jar
java -jar /tmp/fabric-installer.jar server -mcversion 1.20.1 -loader 0.16.14 -installDir "$RUNTIME"
test -f "$RUNTIME/fabric-server-launch.jar"
test -f "$RUNTIME/server.jar"

curl -fsSL 'https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.92.13+1.20.1/fabric-api-0.92.13+1.20.1.jar' -o "$RUNTIME/mods/fabric-api-0.92.13+1.20.1.jar"
cp mods/sizecraft/build/libs/sizecraft-1.8.5.jar "$RUNTIME/mods/sizecraft-1.8.5.jar"
cp mods/accounts/build/libs/sizecraft-accounts-2.0.0.jar "$RUNTIME/mods/sizecraft-accounts-2.0.0.jar"

python3 - <<'PY'
import shutil, os
zip_path = shutil.make_archive('/tmp/sizecraft-server-full', 'zip', root_dir='/tmp/nonexistent' if False else 'server-runtime')
print('Created bundle:', zip_path, os.path.getsize(zip_path), 'bytes')
PY
ZIP_FILE="/tmp/sizecraft-server-full.zip"

echo "== Upload bundle to VPS 159.194.238.129 =="
sshpass -e scp -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null "$ZIP_FILE" root@159.194.238.129:/tmp/sizecraft-server-full.zip

echo "== Deploy on VPS =="
sshpass -e ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null root@159.194.238.129 bash -s <<'REMOTE'
set -euo pipefail
TARGET=/opt/sizecraft-rp
TMP_DIR=$(mktemp -d /tmp/sizecraft-install.XXXXXX)
trap 'rm -rf "$TMP_DIR"' EXIT
unzip -q /tmp/sizecraft-server-full.zip -d "$TMP_DIR"
if ! command -v docker >/dev/null 2>&1 || ! docker compose version >/dev/null 2>&1; then
  echo 'ERROR: Docker or Compose v2 missing on VPS'
  exit 1
fi

pick_port() {
  python3 - "$1" <<'PY'
import subprocess, sys
start = int(sys.argv[1])
out = subprocess.check_output(['ss', '-ltn'], text=True)
used = set()
for line in out.splitlines()[1:]:
    parts = line.split()
    if len(parts) >= 4 and ':' in parts[3]:
        try: used.add(int(parts[3].rsplit(':', 1)[1]))
        except ValueError: pass
for p in range(start, 25700):
    if p not in used:
        print(p); break
PY
}
GAME_PORT=$(pick_port 25565)
ACCOUNT_PORT=$(pick_port 25566)
while [ "$ACCOUNT_PORT" = "$GAME_PORT" ]; do ACCOUNT_PORT=$((ACCOUNT_PORT + 1)); done

if [ -e "$TARGET" ]; then
  BACKUP="${TARGET}.backup.$(date +%Y%m%d-%H%M%S)"
  echo "Existing SizeCraft directory backed up to $BACKUP"
  mv "$TARGET" "$BACKUP"
fi
mkdir -p "$TARGET"
mv "$TMP_DIR" "$TARGET/runtime"
mkdir -p "$TARGET/runtime/config" "$TARGET/runtime/mods"

cat > "$TARGET/runtime/config/sizecraft-accounts.json" <<EOF
{
  "apiBase": "http://159.194.238.129:$ACCOUNT_PORT",
  "apiPort": $ACCOUNT_PORT,
  "requireAuth": true,
  "autoServer": "",
  "autoServerPort": $GAME_PORT
}
EOF

if [ ! -f "$TARGET/runtime/server.properties" ]; then
  cat > "$TARGET/runtime/server.properties" <<'EOF'
level-name=world
max-players=20
difficulty=normal
EOF
fi
sed -i "s/^server-port=.*/server-port=$GAME_PORT/" "$TARGET/runtime/server.properties"
sed -i 's/^online-mode=.*/online-mode=false/' "$TARGET/runtime/server.properties"
sed -i 's/^enable-command-block=.*/enable-command-block=false/' "$TARGET/runtime/server.properties"
sed -i 's/^spawn-protection=.*/spawn-protection=0/' "$TARGET/runtime/server.properties"
echo 'eula=true' > "$TARGET/runtime/eula.txt"

cat > "$TARGET/docker-compose.yml" <<EOF
services:
  sizecraft:
    image: eclipse-temurin:17-jre
    container_name: sizecraft-rp
    restart: unless-stopped
    network_mode: host
    working_dir: /server
    command: ["java", "-Xms512M", "-Xmx2G", "-jar", "fabric-server-launch.jar", "nogui"]
    volumes:
      - $TARGET/runtime:/server
EOF

cat > "$TARGET/PORTS.txt" <<EOF
Game server: 159.194.238.129:$GAME_PORT
Account module: http://159.194.238.129:$ACCOUNT_PORT
Launcher settings:
  Server address: 159.194.238.129
  Game port: $GAME_PORT
  Module port: $ACCOUNT_PORT
EOF

cd "$TARGET"
docker compose -p sizecraft-rp pull
docker compose -p sizecraft-rp up -d
sleep 40
curl -fsS "http://127.0.0.1:$ACCOUNT_PORT/api/launcher/health" || { docker logs --tail=120 sizecraft-rp; exit 1; }
echo ""
timeout 10 bash -c "</dev/tcp/127.0.0.1/$GAME_PORT" || { docker logs --tail=120 sizecraft-rp; exit 1; }
echo ""
echo "== DEPLOY SUCCESS =="
cat "$TARGET/PORTS.txt"
docker ps --filter name=sizecraft-rp --format '{{.Names}} {{.Status}}'
REMOTE

echo "== ALL DONE =="
