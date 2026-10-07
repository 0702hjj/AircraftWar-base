package edu.hitsz.application;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class PropEventManager {

    private static final PropEventManager INSTANCE = new PropEventManager();
    private final List<PropObserver> observers = new CopyOnWriteArrayList<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    private PropEventManager(){}

    public static PropEventManager getInstance(){
        return INSTANCE;
    }

    public void register(PropObserver observer) {
        if(observer != null && !observers.contains(observer)){
            observers.add(observer);
        }
    }

    public void unregister(PropObserver observer) {
        observers.remove(observer);
    }

    public void fireBomb() {
        for(PropObserver observer : observers) {
            observer.onBomb();
        }
    }

    public void fireFreeze() {
        for(PropObserver observer: observers) {
            observer.onFreeze();
        }
    }

    public void schedule(Runnable task, long delay, TimeUnit unit) {
        scheduler.schedule(task, delay, unit);
    }

    public void clearAll() {
        observers.clear();
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
