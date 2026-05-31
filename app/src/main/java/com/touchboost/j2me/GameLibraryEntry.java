package com.touchboost.j2me;

import com.touchboost.core.J2mePackage;

public class GameLibraryEntry {
    public final J2mePackage j2mePackage;
    public final String importedAt;
    public final String profileId;
    public final String runtimeStatus;

    public GameLibraryEntry(
            J2mePackage j2mePackage,
            String importedAt,
            String profileId,
            String runtimeStatus
    ) {
        this.j2mePackage = j2mePackage;
        this.importedAt = importedAt;
        this.profileId = profileId;
        this.runtimeStatus = runtimeStatus;
    }
}
