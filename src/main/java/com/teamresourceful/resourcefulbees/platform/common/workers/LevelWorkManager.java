package com.teamresourceful.resourcefulbees.platform.common.workers;

import com.teamresourceful.resourcefullib.common.exceptions.NotImplementedException;
import com.teamresourceful.resourcefullib.common.exceptions.UtilityClassException;
import com.teamresourceful.resourcefulbees.forge.LevelWorkManagerImpl;

public final class LevelWorkManager {

    private LevelWorkManager() throws UtilityClassException {
        throw new UtilityClassException();
    }

    public static synchronized void addWork(LevelWorker worker) {
        LevelWorkManagerImpl.addWork(worker);
    }
}
