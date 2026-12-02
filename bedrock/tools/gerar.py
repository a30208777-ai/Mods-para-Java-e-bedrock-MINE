"""Gera manifests, player.json (com escalas) e arquivos fixos dos packs Bedrock One Mapas.
Uso: python3 bedrock/tools/gerar.py   (rodar da raiz do repositorio)"""
import json, os, uuid

RAIZ = os.path.join(os.path.dirname(__file__), "..")
NS = uuid.UUID("6f0a1c2e-0a4e-4d6b-9a51-0e3a2c1b0001")
# versao unica do projeto: arquivo VERSAO na raiz (altere com: python3 versao.py)
with open(os.path.join(os.path.dirname(__file__), "..", "..", "VERSAO"), encoding="utf-8") as _f:
    VERSAO = [int(x) for x in _f.read().strip().split(".")]
SERVER = "2.1.0"
SERVER_UI = "2.0.0"
MIN_ENGINE = [1, 26, 30]
ESCALAS = [0.3, 0.35, 0.4, 0.5, 0.6, 0.72, 0.8, 0.85, 0.9, 1.0, 1.08, 1.1, 1.15, 1.2, 1.3, 1.4, 1.45, 1.5, 1.6]

def u(nome):
    return str(uuid.uuid5(NS, nome))

def escrever(caminho, dados):
    caminho = os.path.join(RAIZ, caminho)
    os.makedirs(os.path.dirname(caminho), exist_ok=True)
    with open(caminho, "w", encoding="utf-8") as f:
        if isinstance(dados, str):
            f.write(dados)
        else:
            json.dump(dados, f, indent=2, ensure_ascii=False)
            f.write("\n")

CORE_BP = u("core_bp")
CORE_RP = u("core_rp")

# ---------- Container (BP + RP) ----------
escrever("OneMapasContainer_BP/manifest.json", {
    "format_version": 2,
    "header": {
        "name": "One Mapas Official Mods Container",
        "description": "Nucleo obrigatorio que interliga os mods de racas One Mapas (Lobisomem, Vampiro, Anao, Fada, Elfo, Orc).",
        "uuid": CORE_BP, "version": VERSAO, "min_engine_version": MIN_ENGINE},
    "modules": [
        {"type": "data", "uuid": u("core_bp_data"), "version": VERSAO},
        {"type": "script", "language": "javascript", "uuid": u("core_bp_script"), "version": VERSAO, "entry": "scripts/main.js"}],
    "dependencies": [
        {"uuid": CORE_RP, "version": VERSAO},
        {"module_name": "@minecraft/server", "version": SERVER},
        {"module_name": "@minecraft/server-ui", "version": SERVER_UI}],
    "metadata": {"authors": ["One Mapas"]}
})
escrever("OneMapasContainer_RP/manifest.json", {
    "format_version": 2,
    "header": {
        "name": "One Mapas Official Mods Container (Recursos)",
        "description": "Texturas e textos do One Mapas Official Mods Container.",
        "uuid": CORE_RP, "version": VERSAO, "min_engine_version": MIN_ENGINE},
    "modules": [{"type": "resources", "uuid": u("core_rp_res"), "version": VERSAO}],
    "dependencies": [{"uuid": CORE_BP, "version": VERSAO}],
})

# player.json: vanilla (Mojang/bedrock-samples) + grupos de escala usados pelo Container
with open(os.path.join(os.path.dirname(__file__), "player_vanilla.json"), encoding="utf-8") as f:
    player = json.load(f)
ent = player["minecraft:entity"]
grupos = ent.setdefault("component_groups", {})
eventos = ent.setdefault("events", {})
nomes = []
for e in ESCALAS:
    n = "omomc:escala_%d" % round(e * 100)
    nomes.append(n)
    grupos[n] = {"minecraft:scale": {"value": e}}
for e in ESCALAS:
    n = "omomc:escala_%d" % round(e * 100)
    eventos[n] = {"remove": {"component_groups": [x for x in nomes if x != n]}, "add": {"component_groups": [n]}}
escrever("OneMapasContainer_BP/entities/player.json", player)
escrever("OneMapasContainer_BP/scripts/escalas.js",
         "// gerado por tools/gerar.py\nexport const ESCALAS = %s;\n" % json.dumps(ESCALAS))

def item(id_, icone, nome_lang, max_stack=1, foil=True):
    return {"format_version": "1.21.90", "minecraft:item": {
        "description": {"identifier": id_, "menu_category": {"category": "equipment"}},
        "components": {
            "minecraft:icon": icone,
            "minecraft:display_name": {"value": nome_lang},
            "minecraft:max_stack_size": max_stack,
            "minecraft:glint": foil,
            "minecraft:use_modifiers": {"use_duration": 0.1, "movement_modifier": 1.0},
            "minecraft:cooldown": {"category": id_, "duration": 1.0}}}}

escrever("OneMapasContainer_BP/items/grimorio.json", item("omomc:grimorio", "omomc_grimorio", "item.omomc:grimorio.name"))
escrever("OneMapasContainer_BP/items/amuleto.json", item("omomc:amuleto", "omomc_amuleto", "item.omomc:amuleto.name"))
escrever("OneMapasContainer_RP/textures/item_texture.json", {
    "resource_pack_name": "onemapas", "texture_name": "atlas.items",
    "texture_data": {
        "omomc_grimorio": {"textures": "textures/items/book_enchanted"},
        "omomc_amuleto": {"textures": "textures/items/totem"}}})
escrever("OneMapasContainer_RP/texts/languages.json", ["pt_BR", "en_US"])
escrever("OneMapasContainer_RP/texts/pt_BR.lang",
         "item.omomc:grimorio.name=Grimorio das Racas\nitem.omomc:amuleto.name=Amuleto de Transformacao\n")
escrever("OneMapasContainer_RP/texts/en_US.lang",
         "item.omomc:grimorio.name=Grimoire of Races\nitem.omomc:amuleto.name=Transformation Amulet\n")

# ---------- mods de raca (BP) ----------
RACAS = {
    "lobisomem": ("Lobisomem", "Raca Lobisomem com transformacao em lobo; lua cheia forca a transformacao."),
    "vampiro": ("Vampiro", "Raca Vampiro com forma de morcego (voo), roubo de vida e fraqueza ao sol."),
    "anao": ("Anao", "Raca Anao com Furia da Montanha, mineracao rapida e minerios em dobro."),
    "fada": ("Fada", "Raca Fada com forma alada (voo), po de fada que cura e tamanho minusculo."),
    "elfo": ("Elfo", "Raca Elfo com Graca Elfica, flechas mais fortes e agilidade."),
    "orc": ("Orc", "Raca Orc com Furia Orc, tamanho gigante, rugido e forca bruta."),
    "deus": ("Deus", "Raca Deus: todos os poderes das racas, sem fraquezas. Somente operadores."),
}
for rid, (nome, desc) in RACAS.items():
    escrever("%s_BP/manifest.json" % nome, {
        "format_version": 2,
        "header": {"name": "One Mapas - %s" % nome,
                   "description": desc + " Requer One Mapas Official Mods Container.",
                   "uuid": u(rid + "_bp"), "version": VERSAO, "min_engine_version": MIN_ENGINE},
        "modules": [
            {"type": "data", "uuid": u(rid + "_bp_data"), "version": VERSAO},
            {"type": "script", "language": "javascript", "uuid": u(rid + "_bp_script"), "version": VERSAO, "entry": "scripts/main.js"}],
        "dependencies": [
            {"uuid": CORE_BP, "version": VERSAO},
            {"module_name": "@minecraft/server", "version": SERVER}],
        "metadata": {"authors": ["One Mapas"]}
    })
print("ok")

# ---------- Terror (BP + RP) ----------
TERROR_BP, TERROR_RP = u("terror_bp"), u("terror_rp")
escrever("Terror_BP/manifest.json", {
    "format_version": 2,
    "header": {"name": "One Mapas - Terror",
               "description": "Medo, sons, sussurros e o Vulto. Nao altera o mundo nem causa dano. Requer One Mapas Official Mods Container.",
               "uuid": TERROR_BP, "version": VERSAO, "min_engine_version": MIN_ENGINE},
    "modules": [
        {"type": "data", "uuid": u("terror_bp_data"), "version": VERSAO},
        {"type": "script", "language": "javascript", "uuid": u("terror_bp_script"), "version": VERSAO, "entry": "scripts/main.js"}],
    "dependencies": [
        {"uuid": CORE_BP, "version": VERSAO},
        {"uuid": TERROR_RP, "version": VERSAO},
        {"module_name": "@minecraft/server", "version": "2.3.0"}],
    "metadata": {"authors": ["One Mapas"]}
})
escrever("Terror_RP/manifest.json", {
    "format_version": 2,
    "header": {"name": "One Mapas - Terror (Recursos)", "description": "Visual do Vulto.",
               "uuid": TERROR_RP, "version": VERSAO, "min_engine_version": MIN_ENGINE},
    "modules": [{"type": "resources", "uuid": u("terror_rp_res"), "version": VERSAO}],
    "dependencies": [{"uuid": TERROR_BP, "version": VERSAO}],
})

# copia a biblioteca comum para cada mod de raca
with open(os.path.join(os.path.dirname(__file__), "omomc.js"), encoding="utf-8") as f:
    lib = f.read()
for rid, (nome, _) in list(RACAS.items()) + [("terror", ("Terror", ""))]:
    escrever("%s_BP/scripts/omomc.js" % nome, "// COPIA de bedrock/tools/omomc.js - edite la e rode tools/gerar.py\n" + lib)
print("lib copiada")
