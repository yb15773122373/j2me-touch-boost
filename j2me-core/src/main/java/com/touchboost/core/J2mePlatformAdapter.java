package com.touchboost.core;

public interface J2mePlatformAdapter {
    void install(J2mePackage j2mePackage);

    void launch(String packageId);

    void pause();

    void resume();

    void stop();
}
