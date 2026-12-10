package com.campus.lowcarbon.ui.panel;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.ItemSearchCriteria;
import com.campus.lowcarbon.model.enums.ItemSort;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.ui.DataChangeBinder;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.table.ItemTableModel;
import com.campus.lowcarbon.util.Validator;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

public class ItemListPanel extends JPanel {

    private final AppContext context;
    private final ItemTableModel model = new ItemTableModel();
    private final JTable table = new JTable(model);
    private final JComboBox<Object> categoryCombo = new JComboBox<>();
    private final JTextField keywordField = new JTextField(14);
    private final JTextField minPriceField = new JTextField(6);
    private final JTextField maxPriceField = new JTextField(6);
    private final JComboBox<ItemSort> sortCombo = new JComboBox<>(ItemSort.values());
    private int categoryVersion;
    private int reloadVersion;

    public ItemListPanel(AppContext context) {
        this.context = context;
        buildUi();
        loadCategories();
        reload();
        DataChangeBinder.bind(this, topic -> {
            if (topic == DataChangeBus.Topic.CATEGORY) {
                SwingUtilities.invokeLater(() -> {
                    loadCategories();
                    reload();
                });
            } else if (topic == DataChangeBus.Topic.ITEM || topic == DataChangeBus.Topic.USER) {
                SwingUtilities.invokeLater(this::reload);
            }
        });
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 8));
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        filter.add(new JLabel("分类："));
        filter.add(categoryCombo);
        filter.add(new JLabel("关键词："));
        filter.add(keywordField);
        filter.add(new JLabel("价格："));
        filter.add(minPriceField);
        filter.add(new JLabel("—"));
        filter.add(maxPriceField);
        filter.add(new JLabel("排序："));
        filter.add(sortCombo);
        JButton searchButton = UiSupport.primaryButton("检索");
        searchButton.addActionListener(event -> reload());
        filter.add(searchButton);
        add(filter, BorderLayout.NORTH);

        table.setAutoCreateRowSorter(true);
        UiSupport.widths(table, 50, 210, 95, 75, 95, 110, 125, 55, 130, 150);
        UiSupport.onDoubleClick(table, this::showDetail);
        add(UiSupport.scroll(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton detailButton = UiSupport.secondaryButton("查看详情");
        JButton favoriteButton = UiSupport.secondaryButton("收藏");
        JButton flowButton = UiSupport.primaryButton("发起意向");
        JButton refreshButton = UiSupport.secondaryButton("刷新");
        detailButton.addActionListener(event -> showDetail());
        favoriteButton.addActionListener(event -> favorite());
        flowButton.addActionListener(event -> initiateFlow());
        refreshButton.addActionListener(event -> reload());
        actions.add(refreshButton);
        actions.add(detailButton);
        actions.add(favoriteButton);
        actions.add(flowButton);
        add(actions, BorderLayout.SOUTH);
    }

    public void refresh() {
        loadCategories();
        reload();
    }

    private void loadCategories() {
        Long selectedId = selectedCategoryId();
        int version = ++categoryVersion;
        UiTask.run(this, "正在加载分类…",
                () -> context.getSearchService().listCategories(true),
                categories -> {
                    if (version != categoryVersion) {
                        return;
                    }
                    categoryCombo.removeAllItems();
                    categoryCombo.addItem("全部分类");
                    for (Category category : categories) {
                        categoryCombo.addItem(category);
                    }
                    selectCategory(selectedId);
                });
    }

    private Long selectedCategoryId() {
        Object selected = categoryCombo.getSelectedItem();
        return selected instanceof Category category ? category.getId() : null;
    }

    private void selectCategory(Long categoryId) {
        if (categoryId == null) {
            categoryCombo.setSelectedIndex(0);
            return;
        }
        for (int i = 0; i < categoryCombo.getItemCount(); i++) {
            Object candidate = categoryCombo.getItemAt(i);
            if (candidate instanceof Category category && category.getId() == categoryId) {
                categoryCombo.setSelectedIndex(i);
                return;
            }
        }
        categoryCombo.setSelectedIndex(0);
    }

    private void reload() {
        ItemSearchCriteria criteria;
        try {
            criteria = buildCriteria();
        } catch (AppException e) {
            UiSupport.error(this, e.getMessage());
            return;
        }
        int version = ++reloadVersion;
        UiTask.run(this, "正在检索物品…",
                () -> context.getSearchService().search(criteria),
                rows -> {
                    if (version == reloadVersion) {
                        model.setRows(rows);
                    }
                });
    }

    private ItemSearchCriteria buildCriteria() {
        ItemSearchCriteria criteria = new ItemSearchCriteria();
        criteria.setKeyword(keywordField.getText());
        criteria.setMinPrice(Validator.parseOptionalMoney(minPriceField.getText()));
        criteria.setMaxPrice(Validator.parseOptionalMoney(maxPriceField.getText()));
        Object category = categoryCombo.getSelectedItem();
        if (category instanceof Category selected) {
            criteria.setCategoryId(selected.getId());
        }
        criteria.setSort((ItemSort) sortCombo.getSelectedItem());
        return criteria;
    }

    private Item selectedItem() {
        Item item = UiSupport.selected(table, model);
        if (item == null) {
            UiSupport.info(this, "请先在表格中选择一个物品。");
        }
        return item;
    }

    private void showDetail() {
        Item item = selectedItem();
        if (item != null) {
            ItemActions.showDetail(this, context, item);
        }
    }

    private void favorite() {
        Item item = selectedItem();
        if (item != null) {
            ItemActions.favorite(this, context, item);
        }
    }

    private void initiateFlow() {
        Item item = selectedItem();
        if (item != null) {
            ItemActions.initiateFlow(this, context, item);
        }
    }
}
