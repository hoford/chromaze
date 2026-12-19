#!/bin/bash
set -eu
cd "$(dirname "$0")"
for recipe in scifi_panels brushed_metal; do
 node "$1/bin/ptexture.js" bake "$recipe" --size 256 --out build/steel
done
cp build/steel/brushed_metal_albedo.png src/main/assets/grain.png
"$2" -p mobile -a opengl -o src/main/assets/floor.filamat floor.mat
"$2" -p mobile -a opengl -o src/main/assets/chrome.filamat chrome.mat
python3 geometry.py
