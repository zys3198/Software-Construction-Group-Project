package com.campus.lowcarbon.app;

import com.campus.lowcarbon.config.ConfigManager;
import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.db.SchemaInitializer;
import com.campus.lowcarbon.ui.LoginFrame;
import com.campus.lowcarbon.ui.UiTheme;
import com.campus.lowcarbon.util.LogUtil;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * 应用入口。双击 Jar、java -jar 或 IDE 运行都从这里启动。
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        try {
            ConfigManager config = ConfigManager.getInstance();
            LogUtil.configure(config.logDir(), config.get("log.level", "INFO"));
            Thread.setDefaultUncaughtExceptionHandler((thread, error) ->
                    LogUtil.error("未捕获异常（" + thread.getName() + "）", error));
            LogUtil.info("应用启动，数据目录：" + config.appHome());

            UiTheme.install();
            DatabaseManager databaseManager = DatabaseManager.getInstance();
            new SchemaInitializer(databaseManager, config).initialize();
            AppContext context = AppContext.create();

            SwingUtilities.invokeLater(() -> new LoginFrame(context).setVisible(true));
        } catch (Throwable throwable) {
            LogUtil.error("应用启动失败", throwable);
            JOptionPane.showMessageDialog(null,
                    "应用启动失败：\n" + throwable.getMessage()
                            + "\n\n详细日志见 logs 目录。",
                    "启动失败", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
