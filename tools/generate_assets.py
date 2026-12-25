#!/usr/bin/env python3
"""Gera texturas, sons e JSONs do Constelarium (numpy, pillow, ffmpeg)."""
import json, random, subprocess, tempfile, wave
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
A, D, M = ROOT / "assets/constelarium", ROOT / "data/constelarium", "constelarium"
random.seed(7); np.random.seed(7)

def js(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=1), encoding="utf-8")

def png(rel, img):
    p = A / "textures" / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    img.save(p)

def canvas(s=16): return Image.new("RGBA", (s, s), (0, 0, 0, 0))

GOLD, CYAN, PURPLE, DARK = (255, 214, 110, 255), (120, 230, 255, 255), (150, 80, 230, 255), (35, 28, 70, 255)

def star(d, cx, cy, r, c):
    d.line([(cx - r, cy), (cx + r, cy)], c); d.line([(cx, cy - r), (cx, cy + r)], c)
    d.rectangle([cx - 1, cy - 1, cx + 1, cy + 1], c); d.point((cx, cy), (255, 255, 255, 255))

def noise(base, var, s=16):
    im = Image.new("RGBA", (s, s))
    for x in range(s):
        for y in range(s):
            v = random.randint(-var, var)
            im.putpixel((x, y), tuple(max(0, min(255, c + v)) for c in base) + (255,))
    return im

def item(name, draw, handheld=False):
    im = canvas(); draw(ImageDraw.Draw(im)); png(f"item/{name}.png", im)
    js(A / f"models/item/{name}.json", {"parent": "minecraft:item/" + ("handheld" if handheld else "generated"),
                                        "textures": {"layer0": f"{M}:item/{name}"}})

def staff(tip, wood):
    def f(d):
        d.line([(2, 14), (10, 6)], wood, 2)
        d.ellipse([8, 1, 14, 7], outline=tip); star(d, 11, 4, 2, tip)
    return f

item("apprentice_staff", staff(CYAN, (120, 86, 55, 255)), True)
item("astral_staff", staff(GOLD, DARK), True)
def book(d):
    d.rectangle([3, 2, 13, 14], DARK, GOLD); d.line([(5, 2), (5, 14)], GOLD); star(d, 9, 8, 3, CYAN)
item("grimoire", book)
item("astralite_shard", lambda d: d.polygon([(8, 1), (12, 6), (9, 15), (4, 8)], CYAN, (230, 255, 255, 255)))
def elixir(d):
    d.rectangle([6, 2, 9, 5], (200, 200, 220, 255)); d.ellipse([3, 5, 12, 14], CYAN, (230, 240, 255, 255)); star(d, 7, 10, 2, GOLD)
item("ether_elixir", elixir)
def amulet(d):
    d.arc([3, 0, 12, 10], 0, 360, GOLD); d.ellipse([5, 8, 11, 14], CYAN, GOLD)
item("ether_amulet", amulet)
def heart(d):
    d.polygon([(8, 14), (2, 7), (4, 3), (8, 5), (12, 3), (14, 7)], GOLD, (255, 255, 220, 255)); star(d, 8, 8, 2, CYAN)
item("star_heart", heart)
def sigil(d):
    d.ellipse([1, 1, 14, 14], DARK, PURPLE); d.polygon([(8, 3), (12, 11), (4, 11)], outline=(220, 170, 255, 255)); d.point((8, 8), (255, 255, 255, 255))
item("void_sigil", sigil)

# blocos
def cube(name, tex):
    png(f"block/{name}.png", tex)
    js(A / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{M}:block/{name}"}})
    js(A / f"blockstates/{name}.json", {"variants": {"": {"model": f"{M}:block/{name}"}}})
    js(A / f"models/item/{name}.json", {"parent": f"{M}:block/{name}"})

for name, base in (("astralite_ore", (125, 125, 125)), ("deepslate_astralite_ore", (72, 72, 78))):
    im = noise(base, 14); d = ImageDraw.Draw(im)
    for x, y in ((4, 4), (11, 6), (6, 12), (12, 12)): star(d, x, y, 2, CYAN)
    cube(name, im)

top = noise((45, 36, 85), 8); d = ImageDraw.Draw(top)
d.ellipse([1, 1, 14, 14], outline=GOLD); d.line([(4, 11), (6, 5), (11, 4), (12, 10), (4, 11)], CYAN)
for x, y in ((4, 11), (6, 5), (11, 4), (12, 10)): star(d, x, y, 1, GOLD)
side = noise((55, 48, 80), 10); d = ImageDraw.Draw(side); d.line([(0, 4), (15, 4)], GOLD); star(d, 8, 10, 3, CYAN)
png("block/altar_top.png", top); png("block/altar_side.png", side)
def box(a, b):
    return {"from": a, "to": b, "faces": {f: {"texture": "#top" if f in ("up", "down") else "#side"}
                                         for f in ("up", "down", "north", "south", "east", "west")}}
js(A / "models/block/astral_altar.json", {"parent": "minecraft:block/block",
   "textures": {"top": f"{M}:block/altar_top", "side": f"{M}:block/altar_side", "particle": f"{M}:block/altar_side"},
   "elements": [box([1, 0, 1], [15, 3, 15]), box([4, 3, 4], [12, 10, 12]), box([0, 10, 0], [16, 14, 16])]})
js(A / "blockstates/astral_altar.json", {"variants": {"": {"model": f"{M}:block/astral_altar"}}})
js(A / "models/item/astral_altar.json", {"parent": f"{M}:block/astral_altar"})

# partículas e projéteis (brancos: a cor é aplicada no código)
def glow(size, rays=0.0, color=(255, 255, 255)):
    y, x = np.mgrid[0:size, 0:size]; c = (size - 1) / 2
    dx, dy = (x - c) / c, (y - c) / c
    r = np.hypot(dx, dy)
    a = np.clip(1 - r, 0, 1) ** 1.8
    if rays: a = np.clip(a + rays * np.clip(1 - r, 0, 1) * np.exp(-np.minimum(abs(dx), abs(dy)) * 12), 0, 1)
    rgba = np.zeros((size, size, 4), np.uint8); rgba[..., :3] = color; rgba[..., 3] = (a * 255).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")

rune = canvas(); d = ImageDraw.Draw(rune); d.line([(4, 13), (8, 2), (12, 13), (3, 6), (13, 6), (4, 13)], (255, 255, 255, 255))
for name, img in (("star", glow(16, 1.0)), ("glow", glow(16)), ("rune", rune), ("void", glow(16, .5, (190, 110, 255)))):
    png(f"particle/{name}.png", img)
    js(A / f"particles/{name}.json", {"textures": [f"{M}:{name}"]})
png("entity/star_bolt.png", glow(32, 1.0, (190, 240, 255)))
png("entity/meteor.png", glow(32, .6, (255, 140, 50)))
png("entity/void_bolt.png", glow(32, .8, (170, 70, 255)))
herald = noise((38, 18, 62), 16, 64); d = ImageDraw.Draw(herald)
for _ in range(90):
    x, y = random.randrange(64), random.randrange(64); d.point((x, y), random.choice([PURPLE, CYAN, (230, 200, 255, 255)]))
d.rectangle([48, 0, 63, 7], (255, 235, 160, 255))
png("entity/void_herald.png", herald)

# ícones das magias (ordem do enum Spell)
SPELLS = ["lance", "comet", "lens", "aegis", "aurora", "well", "meteor", "supernova"]
for i, name in enumerate(SPELLS):
    im = canvas(); d = ImageDraw.Draw(im); d.ellipse([0, 0, 15, 15], DARK, GOLD)
    [lambda: d.line([(4, 12), (12, 4)], CYAN, 2), lambda: (d.line([(3, 12), (9, 6)], GOLD, 2), star(d, 10, 5, 2, GOLD)),
     lambda: (d.ellipse([3, 5, 12, 10], outline=CYAN), star(d, 8, 8, 1, CYAN)), lambda: d.polygon([(8, 3), (12, 5), (8, 13), (4, 5)], outline=CYAN),
     lambda: [d.arc([3, 3 + k * 3, 12, 9 + k * 3], 180, 360, c) for k, c in enumerate([(120, 255, 180, 255), CYAN, PURPLE])],
     lambda: [d.arc([3 + k, 3 + k, 12 - k, 12 - k], k * 90, k * 90 + 270, PURPLE) for k in range(4)],
     lambda: [star(d, x, y, 1, (255, 150, 60, 255)) for x, y in ((5, 5), (10, 7), (7, 11))], lambda: star(d, 8, 8, 6, GOLD)][i]()
    png(f"spell/{name}.png", im)

# ---------------- sons ----------------
SR = 44100
def t(d): return np.linspace(0, d, int(SR * d), False)
def sweep(f0, f1, d):
    f = np.geomspace(f0, f1, int(SR * d)); return np.sin(2 * np.pi * np.cumsum(f) / SR)
def hiss(d, k=8):
    return np.convolve(np.random.uniform(-1, 1, int(SR * d)), np.ones(k) / k, "same")
def env(x, attack=.01, power=2.0):
    n = len(x); e = (1 - np.arange(n) / n) ** power; a = max(1, int(SR * attack)); e[:a] *= np.linspace(0, 1, a); return x * e
def chime(notes, d, gap):
    out = np.zeros(int(SR * (d + gap * len(notes))))
    for i, f in enumerate(notes):
        s = env(np.sin(2 * np.pi * f * t(d)) + .3 * np.sin(2 * np.pi * f * 2.76 * t(d)), .005, 3)
        o = int(SR * gap * i); out[o:o + len(s)] += s
    return out

SOUNDS = {
    "cast": env(sweep(500, 1600, .35) + .5 * hiss(.35, 4)),
    "impact": env(sweep(300, 60, .4) + hiss(.4, 6), .002, 3),
    "dash": env(hiss(.5, 12) * 2 + .5 * sweep(200, 900, .5), .06, 2),
    "shield": chime([392, 587, 784], .9, .05),
    "heal": chime([523, 659, 784, 1047], .8, .11),
    "lens": chime([1319, 1760], .6, .08),
    "vortex": env(sweep(70, 180, 1.6) * (1 + .6 * np.sin(2 * np.pi * 9 * t(1.6))) + .4 * hiss(1.6, 40), .3, 1),
    "meteor": env(sweep(1400, 120, .9) + .8 * hiss(.9, 10), .15, 1),
    "explosion": env(sweep(120, 30, 1.4) * 1.5 + 2 * hiss(1.4, 25), .003, 2.5),
    "charge": sweep(80, 1200, 1.5) * np.linspace(0, 1, int(SR * 1.5)) ** 2,
    "ritual": env(sum(np.sin(2 * np.pi * f * t(3)) for f in (220, 277, 330, 441)), .8, 1),
    "learn": chime([659, 831, 988, 1319, 1661], 1.1, .09),
    "fail": env(sweep(220, 140, .3), .01, 1),
    "herald_ambient": env(sweep(90, 70, 2) + .6 * sweep(137, 99, 2), .5, 1.5),
    "herald_hurt": env(sweep(260, 90, .35) + .5 * hiss(.35, 3)),
    "herald_death": env(sweep(400, 30, 2.5) + hiss(2.5, 30), .05, 1.5),
}
(A / "sounds").mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as tmp:
    for name, x in SOUNDS.items():
        wav = Path(tmp) / f"{name}.wav"
        with wave.open(str(wav), "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
            w.writeframes((x / (np.abs(x).max() + 1e-9) * 26000).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-c:a", "libvorbis", "-q:a", "4",
                        str(A / f"sounds/{name}.ogg")], check=True)
js(A / "sounds.json", {n: {"subtitle": f"subtitles.{M}.{n}", "sounds": [f"{M}:{n}"]} for n in SOUNDS})

# ---------------- receitas, loot, tags, worldgen, conquistas ----------------
def it(i): return {"item": i if ":" in i else f"{M}:{i}"}
def shaped(out, pattern, keys, count=1):
    js(D / f"recipes/{out}.json", {"type": "minecraft:crafting_shaped", "pattern": pattern,
       "key": {k: it(v) for k, v in keys.items()}, "result": {"item": f"{M}:{out}", "count": count}})
def shapeless(out, ings, count=1):
    js(D / f"recipes/{out}.json", {"type": "minecraft:crafting_shapeless", "ingredients": [it(i) for i in ings],
       "result": {"item": f"{M}:{out}", "count": count}})

S = "astralite_shard"
shapeless("grimoire", ["minecraft:book", S])
shaped("apprentice_staff", ["  S", " T ", "T  "], {"S": S, "T": "minecraft:stick"})
shaped("astral_staff", [" H ", "SAS", " G "], {"H": "star_heart", "S": S, "A": "apprentice_staff", "G": "minecraft:gold_block"})
shaped("astral_altar", ["SBS", " O ", "OOO"], {"S": S, "B": "minecraft:book", "O": "minecraft:cobbled_deepslate"})
shapeless("ether_elixir", ["minecraft:glass_bottle", S, "minecraft:glowstone_dust"])
shaped("ether_amulet", [" G ", "G G", " S "], {"G": "minecraft:gold_ingot", "S": S})
shaped("void_sigil", ["ASA", "SES", "ASA"], {"A": "minecraft:amethyst_shard", "S": S, "E": "minecraft:ender_eye"})

def self_drop(n):
    js(D / f"loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
       "entries": [{"type": "minecraft:item", "name": f"{M}:{n}"}],
       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
self_drop("astral_altar")
for n in ("astralite_ore", "deepslate_astralite_ore"):
    js(D / f"loot_tables/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{
        "type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": f"{M}:{n}", "conditions": [{"condition": "minecraft:match_tool",
             "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}]},
            {"type": "minecraft:item", "name": f"{M}:{S}", "functions": [
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                {"function": "minecraft:explosion_decay"}]}]}]}]})
js(D / "loot_tables/entities/void_herald.json", {"type": "minecraft:entity", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{M}:star_heart",
     "functions": [{"function": "minecraft:set_count", "count": 2}]}]},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{M}:{S}",
     "functions": [{"function": "minecraft:set_count", "count": {"min": 8, "max": 14}}]}]}]})

ores = [f"{M}:astralite_ore", f"{M}:deepslate_astralite_ore"]
tags = ROOT / "data/minecraft/tags/blocks"
js(tags / "mineable/pickaxe.json", {"values": ores + [f"{M}:astral_altar"]})
js(tags / "needs_iron_tool.json", {"values": ores})
js(D / "worldgen/configured_feature/ore_astralite.json", {"type": "minecraft:ore", "config": {"size": 6, "discard_chance_on_air_exposure": 0.0,
   "targets": [{"target": {"predicate_type": "minecraft:tag_match", "tag": f"minecraft:{tag}_ore_replaceables"},
                "state": {"Name": o}} for tag, o in (("stone", ores[0]), ("deepslate", ores[1]))]}})
js(D / "worldgen/placed_feature/ore_astralite.json", {"feature": f"{M}:ore_astralite", "placement": [
   {"type": "minecraft:count", "count": 8}, {"type": "minecraft:in_square"},
   {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid",
    "min_inclusive": {"absolute": -48}, "max_inclusive": {"absolute": 48}}}, {"type": "minecraft:biome"}]})
js(D / "forge/biome_modifier/ore_astralite.json", {"type": "forge:add_features", "biomes": "#minecraft:is_overworld",
   "features": f"{M}:ore_astralite", "step": "underground_ores"})

def adv(name, icon, need, parent=None, frame="task"):
    a = {"display": {"icon": {"item": f"{M}:{icon}"}, "frame": frame,
         "title": {"translate": f"advancements.{M}.{name}"}, "description": {"translate": f"advancements.{M}.{name}.desc"}},
         "criteria": {"has": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [f"{M}:{need}"]}]}}}}
    if parent: a["parent"] = f"{M}:{parent}"
    else: a["display"]["background"] = "minecraft:textures/block/deepslate.png"
    js(D / f"advancements/{name}.json", a)
adv("root", S, S); adv("grimoire", "grimoire", "grimoire", "root"); adv("heart", "star_heart", "star_heart", "grimoire", "challenge")

# ---------------- idiomas ----------------
NAMES = {  # chave: (en, pt)
 f"itemGroup.{M}": ("Constelarium", "Constelarium"),
 f"item.{M}.apprentice_staff": ("Apprentice Staff", "Cajado de Aprendiz"), f"item.{M}.astral_staff": ("Astral Staff", "Cajado Astral"),
 f"item.{M}.grimoire": ("Star Grimoire", "Grimório Estelar"), f"item.{M}.astralite_shard": ("Astralite Shard", "Fragmento de Astralita"),
 f"item.{M}.ether_elixir": ("Ether Elixir", "Elixir de Éter"), f"item.{M}.ether_amulet": ("Ether Amulet", "Amuleto de Éter"),
 f"item.{M}.star_heart": ("Star Heart", "Coração Estelar"), f"item.{M}.void_sigil": ("Void Sigil", "Sigilo do Vazio"),
 f"block.{M}.astralite_ore": ("Astralite Ore", "Minério de Astralita"),
 f"block.{M}.deepslate_astralite_ore": ("Deepslate Astralite Ore", "Minério de Astralita em Ardósia"),
 f"block.{M}.astral_altar": ("Astral Altar", "Altar Astral"),
 f"entity.{M}.void_herald": ("Void Herald", "Arauto do Vazio"), f"entity.{M}.star_bolt": ("Star Bolt", "Projétil Estelar"),
 f"entity.{M}.spell_field": ("Spell Field", "Campo Mágico"),
 f"key.{M}.cycle": ("Next spell", "Próxima magia"), f"key.categories.{M}": ("Constelarium", "Constelarium"),
 f"gui.{M}.ether": ("Ether %s/%s", "Éter %s/%s"), f"gui.{M}.rank": ("Attunement %s (%s XP)", "Sintonia %s (%s XP)"),
 f"gui.{M}.selected": ("Selected", "Selecionada"), f"gui.{M}.click": ("Click to select", "Clique para selecionar"),
 f"gui.{M}.locked": ("Catalyst: %s | rank %s | %s levels", "Catalisador: %s | sintonia %s | %s níveis"),
 f"msg.{M}.unknown": ("You have not learned this constellation", "Você não aprendeu esta constelação"),
 f"msg.{M}.no_ether": ("Not enough ether", "Éter insuficiente"), f"msg.{M}.cooldown": ("Still recharging", "Ainda recarregando"),
 f"msg.{M}.night": ("The altar only answers at night, under open sky", "O altar só responde à noite, a céu aberto"),
 f"msg.{M}.requires": ("Requires attunement %s and %s levels", "Requer sintonia %s e %s níveis"),
 f"msg.{M}.known": ("You already know this constellation", "Você já conhece esta constelação"),
 f"msg.{M}.busy": ("A ritual is already under way", "Já há um ritual em andamento"),
 f"msg.{M}.learned": ("Constellation learned: %s", "Constelação aprendida: %s"),
 f"msg.{M}.rank": ("Attunement rose to %s", "Sua sintonia subiu para %s"),
 f"msg.{M}.hint": ("Hold a catalyst and use the altar (see the grimoire)", "Segure um catalisador e use o altar (veja o grimório)"),
 f"advancements.{M}.root": ("Fallen Light", "Luz Caída"), f"advancements.{M}.root.desc": ("Find astralite", "Encontre astralita"),
 f"advancements.{M}.grimoire": ("Sky Reader", "Leitor do Céu"), f"advancements.{M}.grimoire.desc": ("Craft the grimoire", "Crie o grimório"),
 f"advancements.{M}.heart": ("Heart of a Star", "Coração de Estrela"), f"advancements.{M}.heart.desc": ("Defeat the Void Herald", "Derrote o Arauto do Vazio"),
}
for key, en, pt, den, dpt in [
 ("lance", "Stellar Lance", "Lança Estelar", "A fast bolt of starlight", "Projétil veloz de luz estelar"),
 ("comet", "Comet Step", "Passo do Cometa", "Dash where you look, no fall damage", "Avanço na direção do olhar, sem dano de queda"),
 ("lens", "Lunar Lens", "Lente Lunar", "Night vision and reveals creatures", "Visão noturna e revela criaturas"),
 ("aegis", "Orion's Aegis", "Égide de Órion", "Absorption and resistance", "Absorção e resistência"),
 ("aurora", "Aurora", "Aurora", "Heals you and nearby players", "Cura você e jogadores próximos"),
 ("well", "Gravity Well", "Poço Gravitacional", "Pulls enemies together", "Atrai e prende inimigos"),
 ("meteor", "Meteor Shower", "Chuva de Meteoros", "Meteors fall where you aim", "Meteoros caem onde você mira"),
 ("supernova", "Supernova", "Supernova", "Charges, then erases everything around you", "Carrega e devasta tudo ao redor")]:
    NAMES[f"spell.{M}.{key}"] = (en, pt); NAMES[f"spell.{M}.{key}.desc"] = (den, dpt)
for n in SOUNDS: NAMES[f"subtitles.{M}.{n}"] = ("Astral magic", "Magia astral")
for i, lang in enumerate(("en_us", "pt_br")):
    js(A / f"lang/{lang}.json", {k: v[i] for k, v in NAMES.items()})
print("assets gerados em", ROOT)
