"""Offline build for Minecraft 26.3, 26.4, or 26.4.1 with Fabric Loader 0.20.1."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
from tempfile import TemporaryDirectory
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent
FABRIC = "0.20.1"
TARGETS = ("26.3", "26.4", "26.4.1")
RES = ROOT / "src/main/resources"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jdk", type=Path, required=True)
    parser.add_argument("--meta", type=Path, required=True)
    parser.add_argument("--test-only", action="store_true")
    parser.add_argument("--minecraft", choices=TARGETS, default="26.3")
    args = parser.parse_args()
    suffix = ".exe" if os.name == "nt" else ""
    tools = {name: args.jdk.resolve() / "bin" / (name + suffix) for name in ("java", "javac", "javap", "jar")}
    meta = args.meta.resolve()
    version = f"{args.minecraft}-{FABRIC}"
    manifest = meta / "versions" / version / (version + ".json")
    if not manifest.is_file():
        parser.error(f"Missing cached manifest: {manifest}")
    game = manifest.with_suffix(".jar")
    deps = {}
    for library in json.loads(manifest.read_text(encoding="utf-8"))["libraries"]:
        coord = library["name"].split(":")
        if len(coord) != 3:  # Native classifiers are not needed on the Java classpath.
            continue
        g, n, v = coord
        artifact = library.get("downloads", {}).get("artifact", {}).get("path")
        candidate = meta / "libraries" / (artifact or f"{g.replace('.', '/')}/{n}/{v}/{n}-{v}.jar")
        if candidate.is_file():
            deps[(g, n)] = candidate
    for pair in (("net.fabricmc", "fabric-loader"), ("net.fabricmc", "sponge-mixin")):
        if pair not in deps:
            parser.error(f"Missing Fabric build dependency: {pair}")
    for need in [*tools.values(), game]:
        if not need.is_file():
            parser.error(f"Missing cached input: {need}")
    out = ROOT / "build"
    out.mkdir(exist_ok=True)
    with TemporaryDirectory(prefix="work-", dir=out) as temp:
        work = Path(temp)
        env = dict(os.environ, TEMP=temp, TMP=temp, TMPDIR=temp)
        def run(tool, *command, **kwargs):
            result = subprocess.run([str(tools[tool]), *map(str, command)], cwd=work, env=env, **kwargs)
            if result.returncode:
                raise SystemExit(f"{tool} failed ({result.returncode})")
            return result
        classes = work / "classes"
        tests = work / "tests"
        classes.mkdir()
        tests.mkdir()
        cp = os.pathsep.join(map(str, [game, *deps.values()]))
        flags = ("-encoding", "UTF-8", "--release", "25", "-proc:none", "-Xlint:all,-classfile", "-Werror")
        sources = sorted((ROOT / "src/main/java").rglob("*.java"))
        if args.minecraft != "26.3":
            screen = ROOT / "src/main/java/b23/mmp/client/MaterialCatalogScreen.java"
            text = screen.read_text(encoding="utf-8")
            # 26.4 moved pointer coordinates onto the extractor and hid widget visibility.
            edits = (
                ("row.visible = row.active = index < listedRows().size();", "row.setVisible(row.active = index < listedRows().size());"),
                ("if (!row.visible) continue;", "if (!row.isVisible()) continue;"),
                ("extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta)", "extractContents(GuiGraphicsExtractor g)"),
                ("extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta)", "extractBackground(GuiGraphicsExtractor g)"),
                ("extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {", "extractRenderState(GuiGraphicsExtractor g) {\n        int mouseX = g.mouseX(), mouseY = g.mouseY();"),
                ("super.extractRenderState(g, mouseX, mouseY, delta);", "super.extractRenderState(g);"),
            )
            for old, new in edits:
                if text.count(old) != 1:
                    raise ValueError(f"26.4 screen adapter no longer matches: {old}")
                text = text.replace(old, new)
            target_screen = work / screen.name
            target_screen.write_text(text, encoding="utf-8")
            sources[sources.index(screen)] = target_screen
        if sources:
            # Use a javac argfile to avoid Windows command-line limits.
            argfile = work / "javac.args"
            argv = [*flags, "-cp", cp, "-d", classes, *sources]
            argfile.write_text("\n".join('"' + str(a).replace('\\', '/') + '"' for a in argv), encoding="utf-8")
            run("javac", "@" + str(argfile))
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", os.pathsep.join((str(classes), str(RES), cp)),
            ROOT / "src/test/java/b23/mmp/AppearanceTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", os.pathsep.join((str(classes), cp)),
            ROOT / "src/test/java/b23/mmp/client/PreviewRotationTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", str(classes),
            ROOT / "src/test/java/b23/mmp/client/CatalogLayoutTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", str(classes),
            ROOT / "src/test/java/b23/mmp/client/CatalogGroupsTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", str(classes),
            ROOT / "src/test/java/b23/mmp/client/CatalogLabelTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", str(classes),
            ROOT / "src/test/java/b23/mmp/client/PreviewOutfitTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", os.pathsep.join((str(classes), str(RES), cp)),
            ROOT / "src/test/java/b23/mmp/client/PreviewEquipmentTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", os.pathsep.join((str(classes), str(RES), cp)),
            ROOT / "src/test/java/b23/mmp/mixin/ItemModelResolverTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", str(classes),
            ROOT / "src/test/java/b23/mmp/client/CatalogSearchTest.java")
        if args.test_only:
            return
        for owner, method, desc in (
            ("client.Options", "load", "()V"),
            ("client.Minecraft", "handleKeybinds", "()V"),
            ("client.renderer.item.ItemModelResolver", "appendItemLayers", "(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/ItemOwner;I)V"),
            ("client.renderer.entity.player.AvatarRenderer", "extractRenderState", "(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V"),
            ("client.renderer.entity.layers.HumanoidArmorLayer", "renderArmorPiece", "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"),
            ("server.packs.resources.ReloadableResourceManager", "createReload", "(Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;Ljava/util/concurrent/CompletableFuture;Ljava/util/List;)Lnet/minecraft/server/packs/resources/ReloadInstance;"),
        ):
            sig = run("javap", "-p", "-s", "-classpath", game, "net.minecraft." + owner,
                      capture_output=True, text=True, encoding="utf-8").stdout
            assert re.search(r"\b" + method + r"\([^\n]*\);\s+descriptor: " + re.escape(desc), sig), (owner, method)
        owner = "net.minecraft.client.renderer.item.ItemStackRenderState"
        sig = run("javap", "-p", "-s", "-classpath", game, owner,
                  capture_output=True, text=True, encoding="utf-8").stdout
        for field, desc in (("activeLayerCount", "I"), ("animated", "Z"),
                            ("displayContext", "Lnet/minecraft/world/item/ItemDisplayContext;")):
            assert re.search(r"\b" + field + r";\s+descriptor: " + re.escape(desc) + r"\s", sig), (owner, field)
        mod = json.loads((RES / "fabric.mod.json").read_text(encoding="utf-8"))
        mixin_file, = mod["mixins"]
        mixins = json.loads((RES / mixin_file).read_text(encoding="utf-8"))
        assert mod["id"] == "b23_mmp" and mod["environment"] == "client"
        assert mod["depends"] == {"minecraft": "26.3", "fabricloader": ">=0.20.1", "java": ">=25"}
        assert re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", mod["version"])
        mod["depends"]["minecraft"] = args.minecraft
        name = "b23-mtp-" + mod["version"] + ("+mc" + args.minecraft) + ".jar"
        jar = work / name
        import shutil
        resources = work / "resources"
        shutil.copytree(RES, resources)
        (resources / "fabric.mod.json").write_text(json.dumps(mod, indent=2) + "\n", encoding="utf-8")
        run("jar", "--create", "--file", jar, "-C", classes, ".", "-C", resources, ".")
        with ZipFile(jar) as archive:
            names = set(archive.namelist())
            assert json.loads(archive.read("fabric.mod.json")) == mod
            required = {mixins["package"].replace(".", "/") + "/" + x + ".class" for x in mixins["client"]}
            required |= {"META-INF/licenses/Trickster-MIT.txt", "META-INF/licenses/FarmersDelight-MIT.txt", "pack.mcmeta",
                         "b23/mmp/client/MaterialCatalogScreen.class", "b23/mmp/client/CatalogKey.class"}
            for locale in ("en_us", "zh_cn"):
                lang = json.loads(archive.read("assets/b23_mmp/lang/" + locale + ".json"))
                assert {"key.b23_mmp.open_catalog", "screen.b23_mmp.catalog", "screen.b23_mmp.drag_hint", "screen.b23_mmp.zoom_hint",
                        "button.b23_mmp.copy_name", "button.b23_mmp.name_copied", "button.b23_mmp.reset_view",
                        "button.b23_mmp.copy_short", "button.b23_mmp.reset_short",
                        "screen.b23_mmp.search", "screen.b23_mmp.no_matches",
                        "screen.b23_mmp.expanded", "screen.b23_mmp.collapsed", "screen.b23_mmp.color_group",
                        "screen.b23_mmp.base_item", "screen.b23_mmp.either_carrier", "screen.b23_mmp.anvil_name", "screen.b23_mmp.empty_slot",
                        "slot.b23_mmp.head", "slot.b23_mmp.chest", "slot.b23_mmp.legs", "slot.b23_mmp.feet",
                        "slot.b23_mmp.hand", "button.b23_mmp.random_outfit"} == lang.keys()
            for key in ("bunny_hoppers", "snorkel", "night_vision_goggles", "plastic_drinking_hat",
                        "novelty_drinking_hat", "villager_hat", "superstitious_hat", "anglers_hat", "cowboy_hat"):
                namespace = "assets/b23_mmp/"
                item = "item/artifacts/" + key
                icon = json.loads(archive.read(namespace + "items/artifacts/" + key + ".json"))
                assert icon["model"]["model"] == "b23_mmp:" + item
                model = json.loads(archive.read(namespace + "models/" + item + ".json"))
                assert model["textures"]["layer0"] == "b23_mmp:" + item
                texture = "night_vision_goggles/" + key if key == "night_vision_goggles" else key
                for path in ("textures/" + item, "textures/entity/artifacts/" + texture):
                    assert archive.read(namespace + path + ".png").startswith(b"\x89PNG\r\n\x1a\n")
            required |= {"META-INF/licenses/Artifacts-MIT.txt", "META-INF/licenses/Artifacts-NOTICE.txt",
                         "assets/b23_mmp/textures/entity/artifacts/night_vision_goggles/night_vision_goggles_overlay.png"}
            for asset in ("witch_hat", "iron_knife"):
                prefix = "assets/b23_mmp/"
                required |= {prefix + "items/" + asset + ".json", prefix + "models/item/" + asset + ".json", prefix + "textures/item/" + asset + ".png"}
                model_id = json.loads(archive.read(prefix + "items/" + asset + ".json"))["model"]["model"]
                assert model_id == "b23_mmp:item/" + asset
                assert archive.read(prefix + "textures/item/" + asset + ".png").startswith(b"\x89PNG\r\n\x1a\n")
            required |= {"META-INF/licenses/More-Hats-NOTICE.txt", "META-INF/licenses/CC-BY-4.0.txt"}
            base = "assets/b23_mmp/"
            definitions = {name.removeprefix(base + "items/more_hats/").removesuffix(".json")
                           for name in names if name.startswith(base + "items/more_hats/") and name.endswith(".json")}
            registry = (ROOT / "src/main/java/b23/mmp/Appearance.java").read_text(encoding="utf-8")
            mapped = set(re.findall(r'new Material\("more_hats/([a-z0-9_]+)"', registry))
            assert len(definitions) == 76 and definitions == mapped
            pngs = set()
            for model_id in definitions:
                definition_path = f"{base}items/more_hats/{model_id}.json"
                model_path = f"item/more_hats/{model_id}"
                assert json.loads(archive.read(definition_path))["model"]["model"] == "b23_mmp:" + model_path
                model = json.loads(archive.read(base + "models/" + model_path + ".json"))
                assert model["elements"] and model["display"]["head"]
                for texture in model["textures"].values():
                    assert texture.startswith("b23_mmp:item/more_hats/"), texture
                    png = base + "textures/" + texture.removeprefix("b23_mmp:") + ".png"
                    assert archive.read(png).startswith(b"\x89PNG\r\n\x1a\n"), png
                    pngs.add(png)
            actual_pngs = {name for name in names if name.startswith(base + "textures/item/more_hats/")
                           and name.endswith(".png")}
            assert len(pngs) == 66 and pngs == actual_pngs
            assert {name.removesuffix(".mcmeta") for name in names if name.startswith(base + "textures/item/more_hats/")
                    and name.endswith(".png.mcmeta")} == {f"{base}textures/item/more_hats/{n}.png"
                    for n in ("cigarette", "trashlid", "maniacmask", "tv")}
            manifest = "b23_mmp/moredeco.jsonl"
            required |= {manifest, "META-INF/licenses/MoreDeco-NOTICE.txt", "META-INF/licenses/CC-BY-4.0.txt"}
            deco = [json.loads(line) for line in archive.read(manifest).splitlines()]
            assert len(deco) == 143 and sum(len(row["names"]) for row in deco) == 288
            assert all(set(row) == {"id", "carrier", "names"} and row["carrier"] == "diamond_helmet"
                       and re.fullmatch(r"moredeco/carved_pumpkin_[a-z0-9_-]+", row["id"]) for row in deco)
            reachable = {f"{base}items/{row['id']}.json" for row in deco}
            assert len(reachable) == len(deco)

            def collect_model(ref):
                assert ref.startswith("b23_mmp:item/moredeco/"), ref
                path = base + "models/" + ref.removeprefix("b23_mmp:") + ".json"
                if path in reachable:
                    return
                reachable.add(path)
                model = json.loads(archive.read(path))
                textures = model.get("textures", {})
                for slot in {"particle", *(face["texture"].removeprefix("#")
                        for element in model.get("elements", []) for face in element["faces"].values()
                        if face["texture"].startswith("#"))}:
                    ref = "#" + slot
                    seen = set()
                    while ref.startswith("#"):
                        key = ref[1:]
                        assert key in textures and key not in seen, (path, slot, key)
                        seen.add(key)
                        ref = textures[key]
                if model.get("parent", "").startswith("b23_mmp:"):
                    collect_model(model["parent"])
                for texture in model.get("textures", {}).values():
                    if texture.startswith("b23_mmp:"):
                        png = base + "textures/" + texture.removeprefix("b23_mmp:") + ".png"
                        assert archive.read(png).startswith(b"\x89PNG\r\n\x1a\n"), png
                        reachable.add(png)
                        if png + ".mcmeta" in names:
                            reachable.add(png + ".mcmeta")

            for row in deco:
                item = json.loads(archive.read(f"{base}items/{row['id']}.json"))["model"]
                if item["type"] == "minecraft:model":
                    head = item
                    collect_model(item["model"])
                else:
                    assert item["type"] == "minecraft:select" and item["property"] == "minecraft:display_context"
                    head = next(c["model"] for c in item["cases"] if "head" in c["when"])
                    for branch in [item["fallback"], *(c["model"] for c in item["cases"])]:
                        collect_model(branch["model"])
                model = json.loads(archive.read(base + "models/" + head["model"].removeprefix("b23_mmp:") + ".json"))
                assert model.get("display", {}).get("head"), row["id"]
            actual_deco = {name for name in names if not name.endswith("/") and any(
                name.startswith(base + prefix + "/moredeco/") for prefix in ("items", "models/item", "textures/item"))}
            assert actual_deco == reachable, (actual_deco - reachable, reachable - actual_deco)
            assert required <= names and archive.testzip() is None, required - names
            assert not any(n.endswith(("Test.class", ".jar")) or n.startswith("assets/minecraft/") for n in names)
        dest = out / "libs" / jar.name
        dest.parent.mkdir(exist_ok=True)
        jar.replace(dest)
        print("Built and verified:", dest, flush=True)


if __name__ == "__main__":
    main()
