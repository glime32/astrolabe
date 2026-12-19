# Un objet 3D (item_display) devant les yeux, vu avec et sans menu ouvert.
console 'execute as Essai at @s anchored eyes positioned ^ ^ ^1.5 run summon item_display ~ ~ ~ {Tags:["essai"],item:{id:"minecraft:diamond_pickaxe",count:1},billboard:"center",brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.5f,0.5f,0.5f]}}'
sleep 3
capture objet-3d-seul
console "execute as Essai run astrolabe"
sleep 4
capture objet-3d-menu
