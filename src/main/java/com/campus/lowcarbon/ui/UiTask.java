package com.campus.lowcarbon.ui;

import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.util.LogUtil;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 界面后台任务：在 EDT 外执行数据库与文件操作，期间显示等待光标与状态栏提示。
 */
public final class UiTask {

    private static final String IDLE_TEXT = "就绪";
    private static final Set<JLabel> STATUS_LABELS = new LinkedHashSet<>();
    private static final Map<Window, Integer> BUSY_WINDOWS = new HashMap<>();
    private static final Map<Window, Cursor> ORIGINAL_CURSORS = new HashMap<>();
    private static int busyCount;
    private static String currentStatus = IDLE_TEXT;

    private UiTask() {
    }

    /**
     * 把状态栏注册为后台任务的提示位，窗口关闭时自动注销。
     */
    public static void bindStatus(Window window, JLabel label) {
        registerStatus(label);
        // WHY: 已 dispose 的窗口再次显示时 AWT 不会重复发送 WINDOW_OPENED，
        // 用 componentShown 才能在每次显示时重新注册状态标签。
        window.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                registerStatus(label);
            }
        });
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                STATUS_LABELS.remove(label);
            }
        });
    }

    private static void registerStatus(JLabel label) {
        STATUS_LABELS.add(label);
        label.setText(currentStatus);
    }

    public static <T> void run(Component owner, String busyText, Supplier<T> work,
                               Consumer<T> onSuccess) {
        run(owner, busyText, work, onSuccess, null, null);
    }

    public static <T> void run(Component owner, String busyText, Supplier<T> work,
                               Consumer<T> onSuccess, Consumer<Throwable> onFailure,
                               Runnable onFinally) {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("后台任务必须从 EDT 启动");
        }
        Window window = windowOf(owner);
        beginBusy(window, busyText);
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() {
                return work.get();
            }

            @Override
            protected void done() {
                try {
                    T value = get();
                    if (onSuccess != null) {
                        onSuccess.accept(value);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    UiSupport.error(owner, "操作被中断");
                } catch (ExecutionException e) {
                    if (onFailure != null) {
                        onFailure.accept(e.getCause());
                    } else {
                        showFailure(owner, e.getCause());
                    }
                } finally {
                    endBusy(window);
                    if (onFinally != null) {
                        onFinally.run();
                    }
                }
            }
        };
        worker.execute();
    }

    public static void runVoid(Component owner, String busyText, Runnable work, Runnable onSuccess) {
        runVoid(owner, busyText, work, onSuccess, null, null);
    }

    public static void runVoid(Component owner, String busyText, Runnable work, Runnable onSuccess,
                               Consumer<Throwable> onFailure, Runnable onFinally) {
        run(owner, busyText, () -> {
            work.run();
            return null;
        }, ignored -> {
            if (onSuccess != null) {
                onSuccess.run();
            }
        }, onFailure, onFinally);
    }

    private static Window windowOf(Component owner) {
        if (owner instanceof Window window) {
            return window;
        }
        return owner == null ? null : SwingUtilities.getWindowAncestor(owner);
    }

    private static void beginBusy(Window window, String text) {
        busyCount++;
        setStatus(text);
        if (window == null) {
            return;
        }
        int count = BUSY_WINDOWS.merge(window, 1, Integer::sum);
        if (count == 1) {
            ORIGINAL_CURSORS.put(window, window.getCursor());
            window.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
    }

    private static void endBusy(Window window) {
        busyCount = Math.max(0, busyCount - 1);
        if (busyCount == 0) {
            setStatus(IDLE_TEXT);
        }
        if (window == null) {
            return;
        }
        int count = BUSY_WINDOWS.getOrDefault(window, 1) - 1;
        if (count <= 0) {
            BUSY_WINDOWS.remove(window);
            window.setCursor(ORIGINAL_CURSORS.remove(window));
        } else {
            BUSY_WINDOWS.put(window, count);
        }
    }

    private static void setStatus(String text) {
        currentStatus = text;
        for (JLabel label : STATUS_LABELS) {
            label.setText(text);
        }
    }

    private static void showFailure(Component owner, Throwable cause) {
        if (cause instanceof AppException) {
            LogUtil.warn("界面业务操作失败：" + cause.getMessage());
            UiSupport.error(owner, cause.getMessage());
            return;
        }
        LogUtil.error("界面后台任务失败", cause);
        String detail = cause == null || cause.getMessage() == null
                ? "未知错误" : cause.getMessage();
        UiSupport.error(owner, "操作失败：" + detail);
    }
}
