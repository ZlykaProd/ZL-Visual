"""Regenerate the optional in-game resource pack. All geometry is in model units."""
from pathlib import Path
import json
root = Path(__file__).resolve().parents[1]/"src/main/resources/resourcepacks/forge"
out = root/"assets/minecraft/models/item"
out.mkdir(parents=True, exist_ok=True)
shapes = root/"assets/zlvisuals/models/item"
shapes.mkdir(parents=True, exist_ok=True)

def rounded(obj):
    if isinstance(obj, dict):
        return {key:rounded(value) for key,value in obj.items()}
    if isinstance(obj, list):
        return [rounded(value) for value in obj]
    return round(obj, 4) if isinstance(obj, float) else obj

def write(path, obj):
    data = rounded(obj)
    pieces = data.pop("elements", None)
    text = json.dumps(data, ensure_ascii=False, indent=2)
    if pieces:
        rows = [json.dumps(box, separators=(",",":")) for box in pieces]
        text = text[:-2]+',\n  "elements": [\n    '+',\n    '.join(rows)+'\n  ]\n}'
    path.write_text(text+"\n", encoding="utf-8")

write(root/"pack.mcmeta",{"pack":{"description":"ZL Visuals  •  Клинки, копья и булава","min_format":[75,0],"max_format":[75,0]}})

metals = dict(wooden=("oak_planks","birch_planks","dark_oak_planks"), stone=("stone","polished_andesite","deepslate_tiles"),
    copper=("copper_block","orange_terracotta","exposed_copper"),iron=("iron_block","white_concrete","gray_concrete"),
    golden=("gold_block","yellow_concrete","polished_blackstone"), diamond=("diamond_block","light_blue_concrete","dark_prismarine"),
    netherite=("netherite_block","polished_blackstone","amethyst_block"),heavy=("polished_deepslate","iron_block","oxidized_copper"))
def trans(rx,ry,rz,x,y,z,s):
    return {"rotation":[rx,ry,rz],"translation":[x,y,z],"scale":[s,s,s]}
def display(pole):
    d={"gui":trans(12,21,-40,0,-.7,0,.51 if pole else .82),
       "ground":trans(0,0,-35,0,3,0,.42 if pole else .55),
       "fixed":trans(0,180,36,0,0,0,.48 if pole else .75)}
    for side,k in (("right",1),("left",-1)):
        d["firstperson_"+side+"hand"]=trans(-12,-38*k,-11*k,-.9,.65,-1.3,.74) if pole else trans(-9,-32*k,-12*k,.4,1.4,-1,.76)
        d["thirdperson_"+side+"hand"]=trans(0,-75*k,8*k,0,1.5,0,1.03) if pole else trans(0,-78*k,4*k,0,5.3,-.25,.84)
    return d

def model(kind,metal):
    core,edge,trim=metals[metal]
    palette={"blade":core,"edge":edge,"trim":trim,"band":"gold_block" if metal!="golden" else "diamond_block",
        "grip":"stripped_dark_oak_log","guard":"polished_blackstone","jewel":"sea_lantern","particle":core}
    pieces=[]
    def box(w,lo,hi,d,tex,x=8,z=8):
        def face(side):
            a,b=(w,hi-lo) if side in ("south","north") else ((d,hi-lo) if side in ("west","east") else (w,d))
            return {"texture":"#"+tex,"uv":[2,1.5,min(15,2+max(2,a*1.6)),min(15,1.5+max(2,b))]}
        pieces.append({"from":[round(x-w/2,4),lo,round(z-d/2,4)],"to":[round(x+w/2,4),hi,round(z+d/2,4)],
            "faces":{s:face(s) for s in ("up","down","north","south","east","west")}})
    if kind=="sword":
        box(1.48,-2.5,4,1.5,"grip")
        for y in (-2.4,-1.2,.1,1.4,2.7):box(1.6,y,y+.26,1.64,"trim")
        box(2.34,-3.45,-2.4,2.05,"guard")
        box(1.65,-4,-3.45,1.55,"band")
        box(7.5,3.55,4.85,1.9,"guard")
        for k in (-1,1):
            box(1.2,4.85,5.77,1.8,"band",8+3.16*k)
            box(1.18,5.77,6.42,1.65,"trim",8+3.16*k)
            box(.52,4.85,15.95,.68,"edge",8+1.23*k)
            box(.52,15.95,17.2,.66,"edge",8+.88*k)
        box(1.94,4.85,15.95,1.12,"blade")
        box(1.25,15.95,17.2,1.05,"blade")
        box(1.27,17.2,18.3,.76,"edge")
        box(.62,18.3,19,.58,"edge")
        box(.5,5.7,14.4,1.19,"trim")
        box(2.57,3.01,5.64,2.15,"band")
        box(1.45,3.62,5.03,2.34,"jewel")
    if kind=="spear":
        box(1.26,-9.6,18.5,1.26,"grip")
        box(1.85,-10.9,-9.6,1.85,"trim")
        box(1.24,-12,-10.9,1.24,"blade")
        for y in (-8.7,1.1,2.6,4.1,5.6,7.1,8.6,10.1,15.6):box(1.36,y,y+.45,1.36,"guard")
        box(1.78,16.9,18.7,1.8,"band")
        box(3.2,18.7,20.2,1.57,"guard")
        box(2.72,20.2,23.5,1.25,"blade")
        box(.77,19.5,24.8,1.63,"trim")
        for k in (-1,1):
            box(.63,20.2,22.2,.74,"edge",8+1.68*k)
            box(.75,22.2,23.5,.75,"edge",8+1.37*k)
        box(1.85,23.5,25.17,1.14,"blade")
        box(1.2,25.17,26.36,.9,"edge")
        box(.6,26.36,27.5,.6,"edge")
        box(.96,18.93,19.9,1.78,"jewel")
    if kind=="mace":
        box(1.82,-2.85,10.1,1.82,"grip")
        for y in (-2.72,-1,.72,2.44,4.16,5.88,7.6):box(1.96,y,y+.36,1.96,"trim")
        box(2.52,-3.67,-2.85,2.52,"edge")
        box(3.05,8.65,10.35,3.05,"band")
        box(6.7,10.35,16.3,6.7,"blade")
        for y in (10,15.75):box(7.25,y,y+1,7.25,"trim")
        for k in (-1,1):
            box(2,10.9,15.8,4,"edge",8+3.9*k)
            box(4,10.9,15.8,2,"edge",8,8+3.9*k)
            box(1.76,12.24,14.23,.52,"jewel",8,8+4.9*k)
        box(5.15,16.75,17.8,5.15,"edge")
        box(3.23,17.8,18.46,3.23,"guard")
    return {"gui_light":"side","textures":{k:"minecraft:block/"+v for k,v in palette.items()},
            "display":display(kind=="spear"),"elements":pieces}

# Share geometry between materials. Only the palettes vary.
for kind in ("sword","spear"):
    shape=model(kind,"iron")
    del shape["textures"]
    write(shapes/(kind+".json"),shape)
    for metal in metals:
        if metal=="heavy":
            continue
        write(out/(metal+"_"+kind+".json"),{
            "parent":"zlvisuals:item/"+kind, "textures":model(kind,metal)["textures"]
        })
        if kind=="spear":
            write(out/(metal+"_spear_in_hand.json"),{"parent":"minecraft:item/"+metal+"_spear"})
write(out/"mace.json",model("mace","heavy"))
