import hashlib
import shutil
import zipfile

src = r"D:\universalcraft\.work\round50b\UniversalCraft-26.4-prism-9mods.zip"
tmp = r"D:\universalcraft\.work\round50b\UniversalCraft-26.4-prism-9mods.zip.tmp"
neo = r"C:\MCInstances\UniversalCraft-26.4-prism\minecraft\.universalcraft\cache\neoforge.jar"
entry = "minecraft/.universalcraft/cache/neoforge.jar"
print("neo hash", hashlib.sha256(open(neo, "rb").read()).hexdigest())
with zipfile.ZipFile(src) as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        if item.filename == entry:
            continue
        data = zin.read(item.filename)
        if item.filename == "THIRD-PARTY.md":
            text = data.decode("utf-8")
            if "neoforge.jar" not in text:
                text += "\nThe demo instance includes the NeoForge 1.21.1 library JAR at minecraft/.universalcraft/cache/neoforge.jar for conversion of NeoForge mods.\n"
            data = text.encode("utf-8")
        zout.writestr(item, data)
    zout.write(neo, entry)
shutil.move(tmp, src)
