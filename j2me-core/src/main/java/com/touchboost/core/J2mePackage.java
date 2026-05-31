package com.touchboost.core;

public class J2mePackage {
    public final String id;
    public final String name;
    public final String vendor;
    public final String version;
    public final String jarPath;
    public final String jadPath;
    public final String mainMidletClass;

    public J2mePackage(
            String id,
            String name,
            String vendor,
            String version,
            String jarPath,
            String jadPath,
            String mainMidletClass
    ) {
        this.id = id;
        this.name = name;
        this.vendor = vendor;
        this.version = version;
        this.jarPath = jarPath;
        this.jadPath = jadPath;
        this.mainMidletClass = mainMidletClass;
    }
}
