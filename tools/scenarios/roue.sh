# Démo de la roue : /warp, quelques crans, tour complet, onglet Homes. À lancer avec RALENTI et FILM.
film=$ici/essais/film/$(date +%Y%m%d-%H%M%S)
mkdir -p "$film"
n=0
rafale() { local fin=$((SECONDS + $1)); while [ $SECONDS -lt $fin ]; do spectacle -b -n -f -o "$film/$(printf %04d $n).png" > /dev/null 2>&1; n=$((n + 1)); done; }
scene() { echo $n >> "$film/scenes.txt"; for c in "$@"; do console "execute as Essai run $c"; done; rafale "$FILM"; }
scene "warp"
scene "astrolabe tourner 1"
scene "astrolabe tourner 1"
scene "astrolabe tourner 3"
scene "astrolabe tourner -2"
scene "astrolabe homes"
scene "astrolabe tourner 1"
echo "$n images dans $film"
