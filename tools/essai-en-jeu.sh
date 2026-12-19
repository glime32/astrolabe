#!/bin/bash
# Essai complet en jeu, sans rien afficher sur le bureau : serveur Paper local, client 26.3
# hors ligne (joueur « Essai ») dans un KWin virtuel sur un bus privé, captures du menu.
#   tools/essai-en-jeu.sh [ÉCHELLE_GUI]     captures dans essais/
ici=$(cd "$(dirname "$0")/.." && pwd)
if [ -z "$ESSAI_BUS" ]; then
    T=$(mktemp -d -t essai-minecraft-XXXXXX)
    mkdir -p "$T/home/.config" "$T/run" "$T/natifs" "$ici/essais"
    chmod 700 "$T/run"
    cp ~/.config/kwinrc ~/.config/kwalletrc ~/.config/kdeglobals "$T/home/.config/" 2>/dev/null
    awk '/^\[/{p=($0=="[Plugins]")} {if(p) sub(/Enabled=true$/,"Enabled=false"); print}' ~/.config/kwinrc > "$T/home/.config/kwinrc"
    python3 -I "$ici/tools/client-essai.py" "$T/jeu" "$T/natifs" 127.0.0.1:25599 > "$T/client.cmd" || exit 1
    [ -n "$1" ] && awk -v g="$1" '{if($0 ~ /^guiScale:/) $0="guiScale:" g; print}' "$T/jeu/options.txt" > "$T/o" && mv "$T/o" "$T/jeu/options.txt"
    cat > "$T/bus.conf" <<'EOF'
<!DOCTYPE busconfig PUBLIC "-//freedesktop//DTD D-Bus Bus Configuration 1.0//EN" "http://www.freedesktop.org/standards/dbus/1.0/busconfig.dtd">
<busconfig>
  <type>session</type>
  <listen>unix:tmpdir=/tmp</listen>
  <auth>EXTERNAL</auth>
  <policy context="default"><allow send_destination="*" eavesdrop="true"/><allow eavesdrop="true"/><allow own="*"/></policy>
</busconfig>
EOF
    ESSAI_BUS=1 T=$T timeout -k 5 450 dbus-run-session --config-file="$T/bus.conf" -- "$0" < /dev/null
    code=$?
    echo "journaux gardés : $T (client.log, kwin.log)"
    exit $code
fi

cd "$ici/serveur" || exit 1
mkdir -p plugins/Astrolabe
cp "$ici/plugin/build/libs/"astrolabe-*.jar plugins/astrolabe.jar
cp "$ici/tools/demo-config.yml" plugins/Astrolabe/config.yml
id=$(python3 -I -c 'import hashlib,uuid;h=bytearray(hashlib.md5(b"OfflinePlayer:Essai").digest());h[6]=h[6]&15|48;h[8]=h[8]&63|128;print(uuid.UUID(bytes=bytes(h)))')
cat > plugins/Astrolabe/maisons.yml <<EOF
$id:
- {nom: Base, monde: world, x: 40.5, y: -60, z: -12.5, yaw: 0, pitch: 0, icone: 'minecraft:lantern'}
- {nom: Mine, monde: world, x: -230.5, y: -60, z: 85.5, yaw: 0, pitch: 0, icone: 'minecraft:iron_pickaxe'}
- {nom: Ferme, monde: world, x: 12.5, y: -60, z: 140.5, yaw: 0, pitch: 0, icone: 'minecraft:wheat'}
EOF
mkfifo "$T/console"
exec 3<>"$T/console"
nice -n 19 java -Xms512M -Xmx1G -Dastrolabe.ralenti="${RALENTI:-1}" $JOPTS -jar paper-26.3-277.jar --nogui <&3 > essai.log 2>&1 &
serveur=$!
attendre() { for _ in $(seq 1 "$2"); do grep -qE "$1" "$3" && return 0; sleep 1; done; return 1; }
console() { echo "$1" >&3; }
fin() {
    [ -n "$client" ] && kill "$client" 2>/dev/null
    [ -n "$kw" ] && kill "$kw" 2>/dev/null
    console stop
    for _ in $(seq 1 30); do kill -0 $serveur 2>/dev/null || break; sleep 1; done
    kill $serveur 2>/dev/null
    wait 2>/dev/null
}
trap fin EXIT
attendre 'Done \(' 120 essai.log || { echo "serveur pas prêt"; exit 1; }
console "gamerule doDaylightCycle false"
console "time set 6000"

export HOME=$T/home XDG_RUNTIME_DIR=$T/run
unset XDG_CONFIG_HOME WAYLAND_DISPLAY DISPLAY
kwin_wayland --virtual --width "${LARGEUR:-1920}" --height "${HAUTEUR:-1080}" --no-lockscreen --no-global-shortcuts --no-kactivities \
    --xwayland --socket wl-essai < /dev/null > "$T/kwin.log" 2>&1 &
kw=$!
for _ in $(seq 50); do [ -S "$T/run/wl-essai" ] && break; sleep 0.1; done
sleep 2
export WAYLAND_DISPLAY=wl-essai
d=$(grep -o 'DISPLAY=:[0-9]*' "$T/kwin.log" | tail -1 | cut -d= -f2)
export DISPLAY=${d:-:1}
mapfile -t cmd < "$T/client.cmd"
nice -n 10 "${cmd[@]}" > "$T/client.log" 2>&1 &
client=$!
attendre 'Essai joined the game' 150 essai.log || { echo "le client n'a pas rejoint"; tail -5 "$T/client.log"; exit 1; }
sleep 15
capture() { spectacle -b -n -f -o "$ici/essais/$1.png" > /dev/null 2>&1 && echo "$ici/essais/$1.png"; }
if [ -n "$SCENARIO" ]; then
    . "$SCENARIO"
elif [ -n "$FILM" ]; then
    # FILM=secondes par scène : rafale de captures, à assembler par tools/film.sh
    film=$ici/essais/film/$(date +%Y%m%d-%H%M%S)
    mkdir -p "$film"
    n=0
    rafale() { local fin=$((SECONDS + FILM)); while [ $SECONDS -lt $fin ]; do spectacle -b -n -f -o "$film/$(printf %04d $n).png" > /dev/null 2>&1; n=$((n + 1)); done; }
    scene() { echo $n >> "$film/scenes.txt"; console "execute as Essai run astrolabe $1"; rafale; }
    scene ""
    scene "choisir 4"
    scene "choisir 2"
    scene "choisir 5"
    scene "maisons"
    echo "$n images dans $film"
else
    console "execute as Essai run astrolabe"
    sleep 4
    capture en-jeu-mondes
    console "execute as Essai run astrolabe choisir 4"
    sleep 3
    capture en-jeu-mondes-4
    console "execute as Essai run astrolabe maisons"
    sleep 4
    capture en-jeu-maisons
fi
grep -nE 'ERROR|resource pack|Resource pack|font|Font' "$T/client.log" | grep -v 'Narrator' | head -20
