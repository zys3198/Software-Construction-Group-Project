package com.campus.lowcarbon.ui.dialog;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.enums.CategoryStatus;
import com.campus.lowcarbon.model.enums.TradeMode;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.util.FileUtil;
import com.campus.lowcarbon.util.Validator;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.util.List;

public class ItemEditDialog extends JDialog {

    private final AppContext context;
    private final Item existing;
    private final JComboBox<Category> categoryCombo = new JComboBox<>();
    private final JTextField titleField = new JTextField(24);
    private final JTextArea descriptionArea = new JTextArea(6, 34);
    private final JTextField priceField = new JTextField(10);
    private final JComboBox<TradeMode> tradeModeCombo = new JComboBox<>(TradeMode.values());
    private final JTextField tagsField = new JTextField(24);
    private final JLabel imageLabel = new JLabel("未选择");
    private final JButton saveButton = UiSupport.primaryButton("保存");
    private String imagePath;
    private boolean categoriesReady;
    private boolean imageBusy;

    public ItemEditDialog(Window owner, AppContext context, Item existing) {
        super(owner, existing == null ? "发布闲置物品" : "修改闲置物品",
                ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.existing = existing;
        buildUi();
        loadCategories();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addRow(form, gbc, row++, "分类：*", categoryCombo);
        addRow(form, gbc, row++, "名称：*", titleField);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setPreferredSize(new Dimension(0, 110));
        addRow(form, gbc, row++, "描述：", descriptionScroll);
        addRow(form, gbc, row++, "期望价格：", priceField);
        addRow(form, gbc, row++, "流转方式：*", tradeModeCombo);
        addRow(form, gbc, row++, "标签：", tagsField);

        JPanel imagePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton chooseButton = UiSupport.secondaryButton("选择图片");
        JButton clearButton = UiSupport.secondaryButton("清除");
        chooseButton.addActionListener(event -> chooseImage());
        clearButton.addActionListener(event -> {
            imagePath = null;
            imageLabel.setText("未选择");
        });
        imagePanel.add(chooseButton);
        imagePanel.add(clearButton);
        imagePanel.add(imageLabel);
        addRow(form, gbc, row++, "图片：", imagePanel);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        form.add(new JLabel("名称不超过 50 字，描述不超过 500 字，标签最多 5 个；交换物品价格可为 0。"), gbc);

        JButton cancelButton = UiSupport.secondaryButton("取消");
        saveButton.addActionListener(event -> save());
        saveButton.setEnabled(false);
        cancelButton.addActionListener(event -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(saveButton);
        buttons.add(cancelButton);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(saveButton);
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row, String label,
                        java.awt.Component component) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        form.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(component, gbc);
    }

    private void loadCategories() {
        UiTask.run(this, "正在加载分类…",
                () -> context.getSearchService().listCategories(false),
                categories -> {
                    for (Category category : categories) {
                        if (category.getStatus() == CategoryStatus.ACTIVE
                                || (existing != null && category.getId() == existing.getCategoryId())) {
                            categoryCombo.addItem(category);
                        }
                    }
                    tradeModeCombo.setSelectedItem(TradeMode.BOTH);
                    if (existing == null) {
                        priceField.setText("0");
                    } else {
                        applyExisting();
                    }
                    categoriesReady = true;
                    updateSaveButton();
                    if (isVisible()) {
                        pack();
                        setLocationRelativeTo(getOwner());
                    }
                });
    }

    private void applyExisting() {
        for (int i = 0; i < categoryCombo.getItemCount(); i++) {
            if (categoryCombo.getItemAt(i).getId() == existing.getCategoryId()) {
                categoryCombo.setSelectedIndex(i);
                break;
            }
        }
        titleField.setText(existing.getTitle());
        descriptionArea.setText(existing.getDescription() == null ? "" : existing.getDescription());
        priceField.setText(UiSupport.money(existing.getPrice()));
        tradeModeCombo.setSelectedItem(existing.getTradeMode());
        tagsField.setText(existing.getTags() == null ? "" : existing.getTags());
        imagePath = existing.getImagePath();
        imageLabel.setText(imagePath == null ? "未选择" : imagePath);
    }

    private void updateSaveButton() {
        saveButton.setEnabled(categoriesReady && !imageBusy);
    }

    private void chooseImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择物品图片");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "图片文件 (*.jpg, *.jpeg, *.png, *.gif, *.bmp)",
                "jpg", "jpeg", "png", "gif", "bmp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        imageBusy = true;
        updateSaveButton();
        UiTask.run(this, "正在复制图片…",
                () -> FileUtil.copyImage(file.toPath(), context.getConfigManager().imageDir()),
                path -> {
                    imagePath = path;
                    imageLabel.setText(path);
                },
                null,
                () -> {
                    imageBusy = false;
                    updateSaveButton();
                });
    }

    private void save() {
        Category category = (Category) categoryCombo.getSelectedItem();
        if (category == null) {
            UiSupport.error(this, "请选择物品分类");
            return;
        }
        Item item = new Item();
        try {
            if (existing != null) {
                item.setId(existing.getId());
            }
            item.setCategoryId(category.getId());
            item.setTitle(titleField.getText().trim());
            item.setDescription(descriptionArea.getText().trim());
            item.setPrice(Validator.parsePrice(priceField.getText()));
            item.setTradeMode((TradeMode) tradeModeCombo.getSelectedItem());
            item.setTags(tagsField.getText());
            item.setImagePath(imagePath);
        } catch (AppException e) {
            UiSupport.error(this, e.getMessage());
            return;
        }
        boolean creating = existing == null;
        saveButton.setEnabled(false);
        UiTask.runVoid(this, creating ? "正在发布物品…" : "正在保存物品…",
                () -> {
                    if (creating) {
                        context.getItemService().publish(item, context.currentUserId());
                    } else {
                        context.getItemService().update(item, context.currentUserId());
                    }
                },
                () -> {
                    UiSupport.info(this, creating ? "物品发布成功。" : "物品修改成功。");
                    dispose();
                },
                null,
                this::updateSaveButton);
    }
}
