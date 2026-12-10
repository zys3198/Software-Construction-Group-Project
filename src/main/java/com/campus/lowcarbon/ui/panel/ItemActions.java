package com.campus.lowcarbon.ui.panel;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.dialog.FlowInitiateDialog;
import com.campus.lowcarbon.ui.dialog.ItemDetailDialog;

import javax.swing.SwingUtilities;
import java.awt.Component;

/**
 * 物品卡片共用的查看、收藏与发起意向动作。
 */
final class ItemActions {

    private ItemActions() {
    }

    static void showDetail(Component parent, AppContext context, Item item) {
        new ItemDetailDialog(SwingUtilities.getWindowAncestor(parent), context, item)
                .setVisible(true);
    }

    static void favorite(Component parent, AppContext context, Item item) {
        UiTask.runVoid(parent, "正在收藏…",
                () -> context.getSearchService().favorite(context.currentUserId(), item.getId()),
                () -> UiSupport.info(parent, "收藏成功。"));
    }

    static void initiateFlow(Component parent, AppContext context, Item item) {
        if (item.getOwnerId() == context.currentUserId()) {
            UiSupport.error(parent, "不能对自己发布的物品发起意向。");
            return;
        }
        String message = FlowInitiateDialog.show(parent, item.getTitle());
        if (message == null) {
            return;
        }
        UiTask.runVoid(parent, "正在提交意向…",
                () -> context.getFlowService().initiate(item.getId(), context.currentUserId(), message),
                () -> UiSupport.info(parent, "意向已提交，等待发布者处理。"));
    }
}
