package com.gtnewhorizon.gtnhlib.client.resourcePackUpdateChecker;

final class UpdateCheckMeta {

    final String packName;
    final String packVersion;
    final String packGameVersion;
    final String sourceType;
    final String owner;
    final String repo;

    UpdateCheckMeta(String packName, String packVersion, String packGameVersion, String sourceType, String owner,
            String repo) {
        this.packName = packName;
        this.packVersion = packVersion;
        this.packGameVersion = packGameVersion;
        this.sourceType = sourceType;
        this.owner = owner;
        this.repo = repo;
    }
}
