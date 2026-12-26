#!/usr/bin/env bash
set -euo pipefail

REPO="shako650/sizecraft-vps-deploy"
TAG="${1:-v1.0.0}"
TARGET="/opt/sizecraft-rp"
TMP_DIR="$(mktemp -d /tmp/sizecraft-deploy.XXXXXX)"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "== SizeCraft VPS deploy =="
echo "Target: $TARGET"

if ! command -v docker >/dev/null 2>&1; then
  echo "ERROR: Docker is not installed. Existing services are untouched." >&2
  exit 1
fi
if ! docker compose version >/dev/null 2>&1; then
  echo "ERROR: Docker Compose v2 is required." >&2
  exit 1
fi
if ! command -v ss >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1; then
  apt-get update -qq && apt-get install -y -qq iproute2 unzip
fi
if ! command -v python3 >/dev/null 2>&1; then
  apt-get update -qq && apt-get install -y -qq python3
fi

echo "== Existing containers (read-only) =="
docker ps --format '{{.Names}}\t{{.Image}}\t{{.Ports}}' || true

echo "== Downloading release bundles =="
python3 - "$REPO" "$TAG" "$TMP_DIR" <<'PY'
import sys, urllib.parse, urllib.request
repo, tag, out = sys.argv[1:4]
files = [
    "SizeCraft-Сервер-RP-1.8.5.zip",
    "SizeCraft-Accounts-Module-Server-2.0.zip",
]
for i, name in enumerate(files):
    url = f"https://github.com/{repo}/releases/download/{tag}/{urllib.parse.quote(name)}"
    dest = f"{out}/bundle-{i}.zip"
    print("Downloading:", url, flush=True)
    urllib.request.urlretrieve(url, dest)
PY

mkdir -p "$TMP_DIR/unpacked" "$TMP_DIR/addon"
unzip -q "$TMP_DIR/bundle-0.zip" -d "$TMP_DIR/unpacked"
unzip -q "$TMP_DIR/bundle-1.zip" -d "$TMP_DIR/addon"

pick_port() {
  python3 - "$1" <<'PY'
import socket, subprocess, sys
start = int(sys.argv[1])
out = subprocess.check_output(['ss', '-ltn'], text=True)
used = set()
for line in out.splitlines()[1:]:
    parts = line.split()
    if len(parts) >= 4 and ':' in parts[3]:
        try: used.add(int(parts[3].rsplit(':', 1)[1]))
        except ValueError: pass
for port in range(start, 25700):
    if port not in used:
        print(port)
        break
else:
    raise SystemExit("No free port found")
PY
}

GAME_PORT="$(pick_port 25565)"
ACCOUNT_PORT="$(pick_port 25566)"
while [ "$ACCOUNT_PORT" = "$GAME_PORT" ]; do ACCOUNT_PORT=$((ACCOUNT_PORT + 1)); done

if [ -e "$TARGET" ]; then
  BACKUP="${TARGET}.backup.$(date +%Y%m%d-%H%M%S)"
  echo "Existing SizeCraft directory backed up to $BACKUP"
  mv "$TARGET" "$BACKUP"
fi

mkdir -p "$TARGET"
mv "$TMP_DIR/unpacked/SizeCraft Сервер" "$TARGET/runtime"
mkdir -p "$TARGET/runtime/config" "$TARGET/runtime/mods"
rm -f "$TARGET/runtime/mods"/sizecraft-accounts-*.jar
cp "$TMP_DIR/addon/mods/sizecraft-accounts-2.0.0.jar" "$TARGET/runtime/mods/"
cp "$TMP_DIR/addon/config/sizecraft-accounts.json" "$TARGET/runtime/config/"

cat > "$TARGET/runtime/config/sizecraft-accounts.json" <<EOF
{
  "apiBase": "http://159.194.238.129:$ACCOUNT_PORT",
  "apiPort": $ACCOUNT_PORT,
  "requireAuth": true,
  "autoServer": "",
  "autoServerPort": $GAME_PORT
}
EOF

if [ -f "$TARGET/runtime/server.properties" ]; then
  sed -i "s/^server-port=.*/server-port=$GAME_PORT/" "$TARGET/runtime/server.properties"
  sed -i 's/^online-mode=.*/online-mode=false/' "$TARGET/runtime/server.properties"
  sed -i 's/^enable-command-block=.*/enable-command-block=false/' "$TARGET/runtime/server.properties"
  sed -i 's/^spawn-protection=.*/spawn-protection=0/' "$TARGET/runtime/server.properties"
  sed -i 's/^level-name=.*/level-name=world/' "$TARGET/runtime/server.properties"
fi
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

echo "$GAME_PORT" > "$TARGET/GAME_PORT"
echo "$ACCOUNT_PORT" > "$TARGET/ACCOUNT_PORT"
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

echo "== Waiting for services =="
sleep 35
curl -fsS "http://127.0.0.1:$ACCOUNT_PORT/api/launcher/health" || { docker logs --tail=120 sizecraft-rp; exit 1; }
echo ""
timeout 10 bash -c "</dev/tcp/127.0.0.1/$GAME_PORT" || { docker logs --tail=120 sizecraft-rp; exit 1; }
docker logs --tail=50 sizecraft-rp

echo ""
echo "== SizeCraft is running =="
cat "$TARGET/PORTS.txt"
echo "Logs: docker logs -f sizecraft-rp"
echo "Stop: cd $TARGET && docker compose -p sizecraft-rp down"
