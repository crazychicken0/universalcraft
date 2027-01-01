import glob, os, zipfile

for path in glob.glob(r"C:\MCInstances\UniversalCraft-26.4-prism-9mods\minecraft\.universalcraft\cache\*anyway.jar"):
    hits = []
    with zipfile.ZipFile(path) as z:
        for info in z.infolist():
            if info.filename.endswith(".class"):
                data = z.read(info)
                if b"DimensionArgument" in data:
                    hits.append(info.filename)
    if hits:
        print(os.path.basename(path), len(hits))
        for h in hits[:20]:
            print("  ", h)
