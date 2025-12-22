package game.s4mc.service.model;

public record ScanResult(String ruleUUID, String serviceName, String ruleName, String versionFound) {
    @Override
    public String toString() {
        return String.format("[%s] (%s) %s", serviceName, ruleName, versionFound);
    }
}