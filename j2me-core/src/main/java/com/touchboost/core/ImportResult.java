package com.touchboost.core;

public class ImportResult {
    public final J2mePackageDraft packageDraft;
    public final ImportError error;

    private ImportResult(J2mePackageDraft packageDraft, ImportError error) {
        this.packageDraft = packageDraft;
        this.error = error;
    }

    public static ImportResult success(J2mePackageDraft packageDraft) {
        return new ImportResult(packageDraft, null);
    }

    public static ImportResult failure(ImportError error) {
        return new ImportResult(null, error);
    }

    public boolean isSuccess() {
        return packageDraft != null;
    }
}
