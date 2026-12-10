package com.campus.lowcarbon.ui.dialog;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.enums.CategoryStatus;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.util.Validator;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

public class CategoryEditDialog extends JDialog {

    private final AppContext context;
    private final Category existing;
    private final JTextField nameField = new JTextField(20);
    private final JTextArea descriptionArea = new JTextArea(4, 26);
    private final JTextField co2Field = new JTextField(10);
    private final JComboBox<CategoryStatus> statusCombo =
            new JComboBox<>(CategoryStatus.values());
    private final JButton saveButton = UiSupport.primaryButton("保存");

    public CategoryEditDialog(Window owner, AppContext context, Category existing) {
        super(owner, existing == null ? "新增类别" : "编辑类别",
                ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.existing = existing;
        buildUi();
        fillData();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        addRow(form, gbc, row++, "名称：*", nameField);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setPreferredSize(new Dimension(0, 90));
        addRow(form, gbc, row++, "描述：", descriptionScroll);
        addRow(form, gbc, row++, "低碳系数：*", co2Field);
        addRow(form, gbc, row++, "状态：", statusCombo);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        form.add(new JLabel("低碳系数单位 kg CO2e/件，必须为非负数。"), gbc);

        JButton cancelButton = UiSupport.secondaryButton("取消");
        saveButton.addActionListener(event -> save());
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

    private void fillData() {
        statusCombo.setSelectedItem(CategoryStatus.ACTIVE);
        if (existing == null) {
            co2Field.setText("1.0");
            return;
        }
        nameField.setText(existing.getName());
        descriptionArea.setText(existing.getDescription());
        co2Field.setText(String.valueOf(existing.getCo2Factor()));
        statusCombo.setSelectedItem(existing.getStatus());
    }

    private void save() {
        Category category = new Category();
        try {
            if (existing != null) {
                category.setId(existing.getId());
            }
            category.setName(nameField.getText());
            category.setDescription(descriptionArea.getText().trim());
            double factor;
            try {
                factor = Double.parseDouble(co2Field.getText().trim());
            } catch (NumberFormatException e) {
                UiSupport.error(this, "低碳系数必须是数字");
                return;
            }
            Validator.validateCo2Factor(factor);
            category.setCo2Factor(factor);
            category.setStatus((CategoryStatus) statusCombo.getSelectedItem());
        } catch (AppException e) {
            UiSupport.error(this, e.getMessage());
            return;
        }
        boolean creating = existing == null;
        saveButton.setEnabled(false);
        UiTask.runVoid(this, creating ? "正在新增类别…" : "正在保存类别…",
                () -> {
                    if (creating) {
                        context.getAdminService().addCategory(category, context.currentUserId());
                    } else {
                        context.getAdminService().updateCategory(category, context.currentUserId());
                    }
                },
                () -> {
                    UiSupport.info(this, creating ? "类别新增成功。" : "类别修改成功。");
                    dispose();
                },
                null,
                () -> saveButton.setEnabled(true));
    }
}
