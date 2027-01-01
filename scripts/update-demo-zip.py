import shutil
import zipfile

src = r"D:\universalcraft\.work\round50b\UniversalCraft-26.4-prism-9mods.zip"
tmp = r"D:\universalcraft\.work\round50b\UniversalCraft-26.4-prism-9mods.zip.tmp"
loader = r"D:\universalcraft\.work\round50b\build\fetched-libs\libs\universalcraft-loader-mc26.4-0.5.6.jar"
loader_entry = "libraries/universalcraft-loader-mc26.4-0.5.6.jar"
drop_entry = "minecraft/.universalcraft/cache/neoforge.jar"

with zipfile.ZipFile(src) as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        if item.filename in (loader_entry, drop_entry):
            continue
        data = zin.read(item.filename)
        if item.filename == "THIRD-PARTY.md":
            text = data.decode("utf-8")
            text = text.replace(
                "The demo instance includes the NeoForge 1.21.1 library JAR at minecraft/.universalcraft/cache/neoforge.jar for conversion of NeoForge mods.",
                "The loader downloads the NeoForge 21.1.219 library JAR from NeoForged's Maven at first launch, when a NeoForge 1.21.1 mod needs it, and checks its SHA-256.",
            )
            data = text.encode("utf-8")
        zout.writestr(item, data)
    zout.write(loader, loader_entry)
shutil.move(tmp, src)
