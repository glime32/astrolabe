<p align="center"><img src="docs/banner.png" alt="Astrolabe" width="100%"></p>

<p align="center"><img src="docs/demo.gif" alt="The /warp menu turning in game" width="100%"></p>

Astrolabe is a full-screen navigation menu for Paper servers. A player types `/warp` and gets a dial with every world on it. The dial turns, and the selected world's item spins in 3D at its centre. Its card on the left shows the description and the live player count. A second tab lists the player's homes.

The whole menu is a normal chest screen. The server builds the textures, the sounds and the animation, so players use an unmodded client and install nothing.

*[Version française plus bas.](#français)*

## What it does

- Turn the dial with the mouse wheel, by clicking above or below its centre, by clicking a row, or with the number keys 1 to 9. Clicking the item in the centre joins that world.
- Destinations can be worlds on this server or other servers behind Velocity or BungeeCord. For other servers, the player count comes from the proxy.
- In the Homes tab, players create a home where they stand, rename it, go there or delete it. Teleporting waits 3 seconds and is cancelled if the player moves or takes damage.
- While the menu is open, the player's inventory is stored in their player data and given back on close. It is also given back on join if the server crashed, and when the plugin is disabled.
- The plugin builds the resource pack at startup and serves it on its own port (8163 by default). It points at the game's own textures and ships none of Mojang's files.

## Requirements

Paper 26.3 and Java 25. Players need a 26.3 client or newer.

## Install

**Download:** [latest release](https://github.com/glime32/astrolabe/releases/latest), ready to use.

1. Put `astrolabe-0.1.0.jar` in `plugins/` and start the server once.
2. Open port 8163, or set `pack.port` to a port that is already open.
3. Edit `plugins/Astrolabe/config.yml` and restart.

## Configuration

```yaml
destinations:
  survival:
    nom: Survival
    sous-titre: "Where it all starts"
    description: "Build, explore, survive."
    icone: minecraft:iron_pickaxe   # spins in 3D in the centre of the dial
    monde: world
  skyblock:
    nom: Skyblock
    icone: minecraft:oak_sapling
    serveur: skyblock               # a server behind your proxy

maisons:
  limite: 5     # astrolabe.maisons.<n> raises it, astrolabe.maisons.illimite removes it
  attente: 3    # seconds before teleporting

molette: true   # turn the dial with the mouse wheel
```

The menu text is in French for now.

## Commands and permissions

| Command | |
|---|---|
| `/warp`, `/astrolabe`, `/nav`, `/menu` | open the menu |
| `/warp homes` | open it on the Homes tab |

| Permission | Default | |
|---|---|---|
| `astrolabe.menu` | everyone | open the menu |
| `astrolabe.maisons.<n>` | nobody | allow n homes |
| `astrolabe.maisons.illimite` | op | no home limit |

Players can also open the menu by right-clicking with a compass (`boussole-en-main` in the config).

## How the screen is drawn

A chest title is a line of text, and a resource pack can turn any character into an image. The plugin writes the title as a row of custom characters with negative spaces between them, so each image lands on an exact pixel of the screen. It reopens the inventory every tick to animate it. The item in the centre is a real item. Its model changes with each frame of the turn and is drawn larger than a slot. The mouse wheel works because every slot holds an invisible bundle: scrolling over a bundle sends the server a "select" packet.

## Build

```
cd plugin
./gradlew build
```

The jar is in `plugin/build/libs/`. `tools/essai-en-jeu.sh` starts a test server and a real client in a hidden KWin session. It films the menu, and `tools/film.sh` turns the film into the video above.

## Commissions

I make custom plugins and menus like this one. Contact: [glime32.github.io/portfolio](https://glime32.github.io/portfolio).

## Licence

MIT. The background landscape and the dial are original pixel art made for this project.

---

## Français

Astrolabe est un menu de navigation en plein écran pour les serveurs Paper. Le joueur tape `/warp` et voit un cadran avec tous les mondes. Le cadran tourne, et l'objet du monde choisi tourne en 3D en son centre. La fiche à gauche donne la description et le nombre de joueurs en direct. Un second onglet montre les homes du joueur.

Rien à installer côté joueur : le menu est un simple coffre, et le serveur fabrique lui-même le pack de textures, puis le sert sur son propre port.

On tourne le cadran avec la molette, en cliquant dessus ou avec les touches 1 à 9. Un clic sur l'objet du centre fait rejoindre le monde. Les destinations peuvent être des mondes du serveur ou d'autres serveurs derrière Velocity ou BungeeCord. Pendant que le menu est ouvert, l'inventaire du joueur est rangé dans ses données, puis rendu à la fermeture, et même à la reconnexion après un plantage.

Il faut Paper 26.3 et Java 25. La configuration est dans `plugins/Astrolabe/config.yml`. Les commandes et les permissions sont dans les tableaux plus haut.

Pour une commande de plugin ou de menu sur mesure : [glime32.github.io/portfolio](https://glime32.github.io/portfolio).
