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
if ! command -v ss >/dev/null 2>&1 || ! command -v unzip >/dev/null 2>&1 || ! command -v python3 >/dev/null 2>&1; then
  apt-get update -qq && apt-get install -y -qq iproute2 unzip python3
fi

echo "== Existing containers (read-only) =="
docker ps --format '{{.Names}}\t{{.Image}}\t{{.Ports}}' || true

echo "== Finding files in GitHub release $TAG =="
python3 - "$REPO" "$TAG" "$TMP_DIR" <<'PY'
import json, sys, urllib.request, urllib.error
repo, tag, out = sys.argv[1:4]
api = f"https://api.github.com/repos/{repo}/releases/tags/{tag}"
headers = {"Accept": "application/vnd.github+json", "User-Agent": "sizecraft-deploy"}
try:
    with urllib.request.urlopen(urllib.request.Request(api, headers=headers), timeout=30) as response:
        release = json.load(response)
except urllib.error.HTTPError as error:
    if error.code == 404:
        print(f"ERROR: Release {tag} is not published. Open GitHub Releases and click Publish release first.", file=sys.stderr)
    else:
        print(f"ERROR: GitHub API returned {error.code}", file=sys.stderr)
    raise SystemExit(2)
assets = release.get("assets", [])
prefixes = ["SizeCraft-Сервер-RP-1.8.5", "SizeCraft-Accounts-Module-Server-2.0"]
for i, prefix in enumerate(prefixes):
    exact = next((a for a in assets if a["name"] == prefix + ".zip"), None)
    asset = exact or next((a for a in assets if a["name"].startswith(prefix)), None)
    if not asset:
        print(f"ERROR: Asset starting with {prefix} was not found in release {tag}.", file=sys.stderr)
        raise SystemExit(2)
    url = asset["browser_download_url"]
    dest = f"{out}/bundle-{i}.zip"
    print("Downloading asset:", asset["name"], flush=True)
    request = urllib.request.Request(url, headers={"User-Agent": "sizecraft-deploy"})
    with urllib.request.urlopen(request, timeout=300) as response, open(dest, "wb") as output:
        while True:
            chunk = response.read(1024 * 1024)
            if not chunk: break
            output.write(chunk)
PY

mkdir -p "$TMP_DIR/unpacked" "$TMP_DIR/addon"
unzip -q "$TMP_DIR/bundle-0.zip" -d "$TMP_DIR/unpacked"
unzip -q "$TMP_DIR/bundle-1.zip" -d "$TMP_DIR/addon"

ACCOUNT_JAR="$(find "$TMP_DIR/addon" -name 'sizecraft-accounts-2.0.0.jar' -print -quit)"
ACCOUNT_CONFIG="$(find "$TMP_DIR/addon" -name 'sizecraft-accounts.json' -print -quit)"
if [ -z "$ACCOUNT_JAR" ] || [ -z "$ACCOUNT_CONFIG" ]; then
  echo "ERROR: Required account module files were not found in the module archive." >&2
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
cp "$ACCOUNT_JAR" "$TARGET/runtime/mods/"
cp "$ACCOUNT_CONFIG" "$TARGET/runtime/config/"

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
level-type=minecraft:normal
generate-structures=true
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
