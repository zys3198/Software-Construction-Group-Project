package com.campus.lowcarbon.ui;

import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.util.LogUtil;

import javax.swing.JComponent;
import java.awt.event.HierarchyEvent;
import java.util.function.Consumer;

/**
 * 面板订阅跟随组件显示状态：进入窗口树时订阅，窗口释放或组件移除时退订。
 */
public final class DataChangeBinder {

    private DataChangeBinder() {
    }

    public static void bind(JComponent component, Consumer<DataChangeBus.Topic> listener) {
        AutoCloseable[] subscription = new AutoCloseable[1];
        component.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.DISPLAYABILITY_CHANGED) == 0) {
                return;
            }
            if (component.isDisplayable()) {
                if (subscription[0] == null) {
                    subscription[0] = DataChangeBus.getInstance().subscribe(listener);
                }
            } else {
                close(subscription);
            }
        });
    }

    private static void close(AutoCloseable[] holder) {
        AutoCloseable subscription = holder[0];
        if (subscription == null) {
            return;
        }
        holder[0] = null;
        try {
            subscription.close();
        } catch (Exception e) {
            LogUtil.error("关闭数据变更订阅失败", e);
        }
    }
}
