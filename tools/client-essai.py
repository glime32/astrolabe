#!/usr/bin/env python3
"""Prépare un client Minecraft 26.3 vanilla hors ligne, à partir du cache de Modrinth (lecture seule).

    client-essai.py DOSSIER_JEU NATIFS ADRESSE
écrit options.txt et servers.dat (pack du serveur accepté) dans DOSSIER_JEU,
puis affiche la commande java, un argument par ligne.
"""
import gzip
import json
import os
import struct
import sys
from pathlib import Path

meta = Path.home() / ".local/share/ModrinthApp/meta"
version = "26.3-0.19.5"
jeu, natifs, adresse = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3]
v = json.loads((meta / f"versions/{version}/{version}.json").read_text())


def permis(regles):
    ok = not regles
    for r in regles or []:
        os_ = r.get("os", {})
        if os_.get("name") not in (None, "linux") or os_.get("arch") == "x86" or r.get("features"):
            continue
        ok = r["action"] == "allow"
    return ok


chemins = []
for lib in v["libraries"]:
    nom = lib["name"]
    if nom.startswith(("net.fabricmc", "org.ow2.asm")) or not permis(lib.get("rules")):
        continue
    art = lib.get("downloads", {}).get("artifact")
    if art and lib.get("include_in_classpath", True):
        p = meta / "libraries" / art["path"]
        if not p.exists():
            # Modrinth peut annoncer une version pas encore téléchargée : prendre celle qui est là
            natif = "-natives-" in p.name and p.name[p.name.index("-natives-"):]
            autres = [j for j in p.parent.parent.glob("*/*.jar")
                      if (j.name.endswith(natif) if natif else "-natives-" not in j.name)]
            if not autres:
                continue
            p = sorted(autres)[-1]
        if str(p) not in chemins:
            chemins.append(str(p))
chemins.append(str(meta / f"versions/{version}/{version}.jar"))


def nbt_texte(s):
    b = s.encode()
    return struct.pack(">H", len(b)) + b


def nbt_serveurs():
    entree = (b"\x08" + nbt_texte("name") + nbt_texte("Astrolabe (essai)")
              + b"\x08" + nbt_texte("ip") + nbt_texte(adresse)
              + b"\x01" + nbt_texte("acceptTextures") + b"\x01" + b"\x00")
    liste = b"\x09" + nbt_texte("servers") + b"\x0a" + struct.pack(">i", 1) + entree
    return b"\x0a" + nbt_texte("") + liste + b"\x00"


jeu.mkdir(parents=True, exist_ok=True)
(jeu / "servers.dat").write_bytes(nbt_serveurs())
(jeu / "options.txt").write_text("\n".join([
    "version:5023", "guiScale:4", "fullscreen:true", "lang:fr_fr", "onboardAccessibility:false",
    "tutorialStep:none", "skipMultiplayerWarning:true", "joinedFirstServer:true",
    "renderDistance:2", "simulationDistance:5", "maxFps:30", "soundCategory_master:0.0",
    "narrator:0", "menuBackgroundBlurriness:0", "pauseOnLostFocus:false",
]) + "\n")

cmd = ["java", "-Xms512M", "-Xmx2G", "-XX:StackShadowPages=32", "--enable-native-access=ALL-UNNAMED",
       "--add-exports", "java.base/jdk.internal.misc=ALL-UNNAMED",
       f"-Djna.tmpdir={natifs}/jna", f"-Dorg.lwjgl.system.SharedLibraryExtractPath={natifs}/lwjgl",
       f"-Dio.netty.native.workdir={natifs}/netty",
       "-cp", ":".join(chemins), "net.minecraft.client.main.Main",
       "--username", "Essai", "--version", "26.3", "--gameDir", str(jeu),
       "--assetsDir", str(meta / "assets"), "--assetIndex", v["assetIndex"]["id"],
       "--uuid", "00000000-0000-3000-8000-000000000001", "--accessToken", "0",
       "--versionType", "release", "--width", os.environ.get("LARGEUR", "1920"), "--height", os.environ.get("HAUTEUR", "1080"),
       "--quickPlayMultiplayer", adresse]
print("\n".join(cmd))
