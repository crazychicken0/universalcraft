package net.neoforged.fml.loading;

public record VersionInfo(String neoForgeVersion, String mcVersion, String neoFormVersion) {
    public String mcAndNeoFormVersion() {
        return mcVersion + "-" + neoFormVersion;
    }
}
