package game.s4mc.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Mod {
    private String name;
    private String description;
    private String modUrl;
    private String localPath;
    private String version;
    private String newVersion;
    private boolean upToDate;
    private String imagePath;
    private String versionRuleUUID;

    public Mod(String name, String description, String modUrl, String localPath, String version, String imagePath, String versionRuleUUID) {
        this(name, description, modUrl, localPath, version, imagePath);
        this.versionRuleUUID = versionRuleUUID;
    }

    public Mod(String name, String description, String modUrl, String localPath, String version, String imagePath) {
        this.name = name;
        this.description = description;
        this.modUrl = modUrl;
        this.localPath = localPath;
        this.version = version;
        this.imagePath = imagePath;
        this.upToDate = true;
    }
}