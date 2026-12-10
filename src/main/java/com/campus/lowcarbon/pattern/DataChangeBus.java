package com.campus.lowcarbon.pattern;

import com.campus.lowcarbon.util.LogUtil;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 观察者：业务数据变化后通知各界面刷新，界面与业务层解耦。
 */
public final class DataChangeBus {

    public enum Topic {
        USER, ITEM, VIEW, FLOW, REVIEW, CATEGORY, LOG
    }

    private static final DataChangeBus INSTANCE = new DataChangeBus();

    private final List<Consumer<Topic>> listeners = new CopyOnWriteArrayList<>();

    private DataChangeBus() {
    }

    public static DataChangeBus getInstance() {
        return INSTANCE;
    }

    public void publish(Topic topic) {
        for (Consumer<Topic> listener : listeners) {
            try {
                listener.accept(topic);
            } catch (RuntimeException e) {
                LogUtil.error("界面刷新监听器执行失败", e);
            }
        }
    }

    public AutoCloseable subscribe(Consumer<Topic> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }
}
