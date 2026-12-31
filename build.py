"""Offline build against the Modrinth 26.3 / Fabric 0.20.1 cache."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
from tempfile import TemporaryDirectory
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parent
VERSION = "26.3-0.20.1"
RES = ROOT / "src/main/resources"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jdk", type=Path, required=True)
    parser.add_argument("--meta", type=Path, required=True)
    parser.add_argument("--test-only", action="store_true")
    args = parser.parse_args()
    suffix = ".exe" if os.name == "nt" else ""
    tools = {name: args.jdk.resolve() / "bin" / (name + suffix) for name in ("java", "javac", "javap", "jar")}
    meta = args.meta.resolve()
    manifest = meta / "versions" / VERSION / (VERSION + ".json")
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
        if sources:
            # Use a javac argfile to avoid Windows command-line limits.
            argfile = work / "javac.args"
            argv = [*flags, "-cp", cp, "-d", classes, *sources]
            argfile.write_text("\n".join('"' + str(a).replace('\\', '/') + '"' for a in argv), encoding="utf-8")
            run("javac", "@" + str(argfile))
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", os.pathsep.join((str(classes), cp)),
            ROOT / "src/test/java/b23/mmp/AppearanceTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", os.pathsep.join((str(classes), cp)),
            ROOT / "src/test/java/b23/mmp/client/PreviewRotationTest.java")
        run("java", "-Djava.io.tmpdir=" + temp, "-cp", str(classes),
            ROOT / "src/test/java/b23/mmp/client/CatalogLayoutTest.java")
        if args.test_only:
            return
        for owner, method, desc in (
            ("client.Options", "load", "()V"),
            ("client.Minecraft", "handleKeybinds", "()V"),
            ("client.renderer.item.ItemModelResolver", "appendItemLayers", "(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/ItemOwner;I)V"),
            ("client.renderer.entity.LivingEntityRenderer", "extractRenderState", "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V"),
            ("client.renderer.entity.layers.HumanoidArmorLayer", "renderArmorPiece", "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"),
            ("server.packs.resources.ReloadableResourceManager", "createReload", "(Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;Ljava/util/concurrent/CompletableFuture;Ljava/util/List;)Lnet/minecraft/server/packs/resources/ReloadInstance;"),
        ):
            sig = run("javap", "-p", "-s", "-classpath", game, "net.minecraft." + owner,
                      capture_output=True, text=True, encoding="utf-8").stdout
            assert re.search(r"\b" + method + r"\([^\n]*\);\s+descriptor: " + re.escape(desc), sig), (owner, method)
        mod = json.loads((RES / "fabric.mod.json").read_text(encoding="utf-8"))
        mixin_file, = mod["mixins"]
        mixins = json.loads((RES / mixin_file).read_text(encoding="utf-8"))
        assert mod["id"] == "b23_mmp" and mod["environment"] == "client"
        assert mod["depends"] == {"minecraft": "26.3", "fabricloader": ">=0.20.1", "java": ">=25"}
        assert re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", mod["version"])
        jar = work / ("b23-mmp-" + mod["version"] + ".jar")
        run("jar", "--create", "--file", jar, "-C", classes, ".", "-C", RES, ".")
        with ZipFile(jar) as archive:
            names = set(archive.namelist())
            required = {mixins["package"].replace(".", "/") + "/" + x + ".class" for x in mixins["client"]}
            required |= {"META-INF/licenses/Trickster-MIT.txt", "META-INF/licenses/FarmersDelight-MIT.txt", "pack.mcmeta",
                         "b23/mmp/client/MaterialCatalogScreen.class", "b23/mmp/client/CatalogKey.class"}
            for locale in ("en_us", "zh_cn"):
                lang = json.loads(archive.read("assets/b23_mmp/lang/" + locale + ".json"))
                assert {"key.b23_mmp.open_catalog", "screen.b23_mmp.catalog", "screen.b23_mmp.drag_hint", "screen.b23_mmp.zoom_hint",
                        "button.b23_mmp.copy_name", "button.b23_mmp.name_copied", "button.b23_mmp.reset_view",
                        "button.b23_mmp.copy_short", "button.b23_mmp.reset_short"} == lang.keys()
            for asset in ("witch_hat", "iron_knife"):
                prefix = "assets/b23_mmp/"
                required |= {prefix + "items/" + asset + ".json", prefix + "models/item/" + asset + ".json", prefix + "textures/item/" + asset + ".png"}
                model_id = json.loads(archive.read(prefix + "items/" + asset + ".json"))["model"]["model"]
                assert model_id == "b23_mmp:item/" + asset
                assert archive.read(prefix + "textures/item/" + asset + ".png").startswith(b"\x89PNG\r\n\x1a\n")
            assert required <= names and archive.testzip() is None, required - names
            assert not any(n.endswith(("Test.class", ".jar")) or n.startswith("assets/minecraft/") for n in names)
        dest = out / "libs" / jar.name
        dest.parent.mkdir(exist_ok=True)
        jar.replace(dest)
        print("Built and verified:", dest, flush=True)


if __name__ == "__main__":
    main()
