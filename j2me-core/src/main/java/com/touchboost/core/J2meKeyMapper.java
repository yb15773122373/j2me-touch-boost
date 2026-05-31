package com.touchboost.core;

public class J2meKeyMapper {
    public int toRuntimeCode(J2meKey key) {
        switch (key) {
            case UP:
                return -1;
            case DOWN:
                return -2;
            case LEFT:
                return -3;
            case RIGHT:
                return -4;
            case FIRE:
                return -5;
            case LEFT_SOFT:
                return -6;
            case RIGHT_SOFT:
                return -7;
            case GAME_A:
                return 53;
            case GAME_B:
                return 48;
            case NUM_0:
                return 48;
            case NUM_1:
                return 49;
            case NUM_2:
                return 50;
            case NUM_3:
                return 51;
            case NUM_4:
                return 52;
            case NUM_5:
                return 53;
            case NUM_6:
                return 54;
            case NUM_7:
                return 55;
            case NUM_8:
                return 56;
            case NUM_9:
                return 57;
            case STAR:
                return 42;
            case POUND:
                return 35;
            default:
                throw new IllegalArgumentException("Unsupported key: " + key);
        }
    }
}
