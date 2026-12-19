#!/bin/bash
# Assemble le dernier film de essais/film/ (tools/essai-en-jeu.sh avec FILM et RALENTI) en démo :
# images identiques enlevées, lecture à 20 images par seconde comme dans le jeu, pause après chaque scène.
#   tools/film.sh [sortie sans extension]      par défaut essais/demo
ici=$(cd "$(dirname "$0")/.." && pwd)
film=$(ls -d "$ici"/essais/film/*/ | tail -1)
sortie=${1:-$ici/essais/demo}
t=$(mktemp -d)
mapfile -t debuts < "$film/scenes.txt"
total=$(ls "$film"/*.png | wc -l)
entrees=()
for k in "${!debuts[@]}"; do
    a=${debuts[$k]} b=${debuts[$((k + 1))]:-$total}
    for ((i = a; i < b; i++)); do printf "file '%s'\nduration 0.05\n" "$film/$(printf %04d $i).png"; done > "$t/$k.txt"
    nice -n 19 ffmpeg -loglevel error -y -f concat -safe 0 -i "$t/$k.txt" \
        -vf "mpdecimate=hi=200:lo=100:frac=0.1,setpts=N/20/TB,tpad=stop_mode=clone:stop_duration=1.4" \
        -r 20 -c:v libx264 -preset slow -pix_fmt yuv420p -crf 10 "$t/$k.mp4" || exit 1
    echo "file '$t/$k.mp4'" >> "$t/tout.txt"
done
nice -n 19 ffmpeg -loglevel error -y -f concat -safe 0 -i "$t/tout.txt" -c copy "$sortie.mp4" &&
nice -n 19 ffmpeg -loglevel error -y -i "$sortie.mp4" -vf "scale=1920:-1:flags=neighbor" -loop 0 -c:v libwebp -lossless 1 "$sortie.webp" &&
ls -la "$sortie.mp4" "$sortie.webp"
