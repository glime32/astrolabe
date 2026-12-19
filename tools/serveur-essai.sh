#!/bin/bash
# Lance le serveur Paper local avec le plugin, attend qu'il soit prêt, puis l'arrête.
# Usage : tools/serveur-essai.sh [secondes à garder ouvert après « Done »]
set -u
ici=$(cd "$(dirname "$0")/.." && pwd)
dossier=$ici/serveur
garder=${1:-5}
mkdir -p "$dossier/plugins"
cp "$ici/plugin/build/libs/"astrolabe-*.jar "$dossier/plugins/astrolabe.jar"
cd "$dossier"
[ -f eula.txt ] || echo "eula=true" > eula.txt
if [ ! -f server.properties ]; then
    cat > server.properties <<'P'
online-mode=false
server-ip=127.0.0.1
server-port=25599
level-type=minecraft\:flat
view-distance=4
simulation-distance=4
spawn-protection=0
motd=Astrolabe (essai)
P
fi
entree=$(mktemp -u "$XDG_RUNTIME_DIR/paper-essai.XXXX")
mkfifo "$entree"
exec 3<>"$entree"
nice -n 19 java -Xms512M -Xmx1G -jar paper-26.3-277.jar --nogui <&3 > essai.log 2>&1 &
pid=$!
echo "serveur pid $pid"
for _ in $(seq 1 240); do
    grep -qE 'Done \(|Exception|Error occurred' essai.log && break
    kill -0 $pid 2>/dev/null || break
    sleep 1
done
sleep "$garder"
echo stop >&3
for _ in $(seq 1 30); do kill -0 $pid 2>/dev/null || break; sleep 1; done
kill -0 $pid 2>/dev/null && kill $pid
exec 3>&-
rm "$entree"
grep -nE 'Astrolabe|astrolabe|Done \(|ERROR|WARN.*ouss|Exception' essai.log | head -40
