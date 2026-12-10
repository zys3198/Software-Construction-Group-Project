package com.campus.lowcarbon.ui.dialog;

import com.campus.lowcarbon.app.AppContext;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.ui.UiSupport;
import com.campus.lowcarbon.ui.UiTask;
import com.campus.lowcarbon.ui.UiTheme;
import com.campus.lowcarbon.util.FileUtil;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

public class ItemDetailDialog extends JDialog {

    private final AppContext context;
    private final Item item;
    private final JButton favoriteButton = UiSupport.secondaryButton("收藏");
    private final JButton flowButton = UiSupport.primaryButton("发起意向");
    private final JLabel imageLabel = new JLabel("正在加载图片…");
    private final boolean canOperate;
    private boolean favorite;

    public ItemDetailDialog(Window owner, AppContext context, Item item) {
        super(owner, "物品详情", ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.item = item;
        this.canOperate = item.getStatus() == ItemStatus.ON_SALE
                && item.getOwnerId() != context.currentUserId();
        buildUi();
        loadImage();
        loadFavoriteState();
        recordView();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel titleLabel = new JLabel(item.getTitle());
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 20f));
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(titleLabel);
        content.add(Box.createVerticalStrut(8));

        addLine(content, "分类", item.getCategoryName());
        addLine(content, "期望价格", UiSupport.money(item.getPrice()) + " 元");
        addLine(content, "流转方式", item.getTradeMode().getLabel());
        addLine(content, "当前状态", item.getStatus().getLabel());
        addLine(content, "发布者", item.getOwnerName() + "（信用分 " + item.getOwnerCredit() + "）");
        addLine(content, "标签", item.getTags() == null ? "无" : item.getTags());
        addLine(content, "发布时间",
                item.getCreatedAt() == null ? "" : item.getCreatedAt().toString().replace('T', ' '));
        if (item.getOffShelfReason() != null) {
            addLine(content, "下架原因", item.getOffShelfReason());
        }
        content.add(Box.createVerticalStrut(8));

        JLabel descLabel = new JLabel("物品描述");
        descLabel.setFont(descLabel.getFont().deriveFont(Font.BOLD));
        descLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(descLabel);
        JTextArea descriptionArea = new JTextArea(item.getDescription() == null
                ? "（无描述）" : item.getDescription());
        descriptionArea.setEditable(false);
        descriptionArea.setFocusable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBackground(UiTheme.BACKGROUND);
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        descScroll.setPreferredSize(new Dimension(420, 90));
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        descScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        descScroll.setAlignmentX(LEFT_ALIGNMENT);
        content.add(descScroll);
        content.add(Box.createVerticalStrut(8));

        imageLabel.setAlignmentX(LEFT_ALIGNMENT);
        content.add(imageLabel);

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        favoriteButton.addActionListener(event -> toggleFavorite());
        flowButton.addActionListener(event -> initiateFlow());
        favoriteButton.setEnabled(false);
        flowButton.setEnabled(canOperate);
        JButton closeButton = UiSupport.secondaryButton("关闭");
        closeButton.addActionListener(event -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        if (canOperate) {
            buttons.add(favoriteButton);
            buttons.add(flowButton);
        }
        buttons.add(closeButton);

        setLayout(new BorderLayout());
        add(scrollPane, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void addLine(JPanel content, String label, String value) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setAlignmentX(LEFT_ALIGNMENT);
        JLabel nameLabel = new JLabel(label + "：");
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD));
        nameLabel.setPreferredSize(new Dimension(90, 24));
        row.add(nameLabel, BorderLayout.WEST);
        row.add(new JLabel(value == null ? "" : value), BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        content.add(row);
    }

    private void loadImage() {
        Path imageDir = context.getConfigManager().imageDir();
        String relativePath = item.getImagePath();
        UiTask.run(this, "正在读取图片…",
                () -> readImage(imageDir, relativePath),
                result -> {
                    if (result.icon() != null) {
                        imageLabel.setText("");
                        imageLabel.setIcon(result.icon());
                    } else {
                        imageLabel.setIcon(null);
                        imageLabel.setText(result.message());
                    }
                    if (isVisible()) {
                        pack();
                        setLocationRelativeTo(getOwner());
                    }
                });
    }

    private static ImageResult readImage(Path imageDir, String relativePath) {
        Path path = FileUtil.resolveImage(imageDir, relativePath);
        if (path == null) {
            return new ImageResult(null, "（无图片）");
        }
        try {
            BufferedImage image = ImageIO.read(path.toFile());
            if (image == null) {
                return new ImageResult(null, "（图片格式不支持）");
            }
            int maxWidth = 260;
            int maxHeight = 200;
            double scale = Math.min(1.0, Math.min(
                    (double) maxWidth / image.getWidth(), (double) maxHeight / image.getHeight()));
            int width = Math.max(1, (int) (image.getWidth() * scale));
            int height = Math.max(1, (int) (image.getHeight() * scale));
            Image scaled = image.getScaledInstance(width, height, Image.SCALE_SMOOTH);
            return new ImageResult(new ImageIcon(scaled), null);
        } catch (IOException e) {
            return new ImageResult(null, "（图片读取失败）");
        }
    }

    private void loadFavoriteState() {
        long userId = context.currentUserId();
        long itemId = item.getId();
        UiTask.run(this, "正在读取收藏状态…",
                () -> context.getSearchService().isFavorite(userId, itemId),
                state -> {
                    favorite = state;
                    favoriteButton.setText(state ? "取消收藏" : "收藏");
                    favoriteButton.setEnabled(canOperate);
                });
    }

    private void recordView() {
        long userId = context.currentUserId();
        long itemId = item.getId();
        UiTask.runVoid(this, "正在记录浏览…",
                () -> context.getSearchService().recordView(userId, itemId), null);
    }

    private void toggleFavorite() {
        boolean target = !favorite;
        long userId = context.currentUserId();
        long itemId = item.getId();
        favoriteButton.setEnabled(false);
        UiTask.runVoid(this, target ? "正在收藏…" : "正在取消收藏…",
                () -> {
                    if (target) {
                        context.getSearchService().favorite(userId, itemId);
                    } else {
                        context.getSearchService().unfavorite(userId, itemId);
                    }
                },
                () -> {
                    favorite = target;
                    favoriteButton.setText(target ? "取消收藏" : "收藏");
                    UiSupport.info(this, target ? "收藏成功。" : "已取消收藏。");
                },
                null,
                () -> favoriteButton.setEnabled(canOperate));
    }

    private void initiateFlow() {
        String message = FlowInitiateDialog.show(this, item.getTitle());
        if (message == null) {
            return;
        }
        long userId = context.currentUserId();
        long itemId = item.getId();
        flowButton.setEnabled(false);
        UiTask.runVoid(this, "正在提交意向…",
                () -> context.getFlowService().initiate(itemId, userId, message),
                () -> {
                    UiSupport.info(this, "意向已提交，等待发布者处理。");
                    dispose();
                },
                null,
                () -> flowButton.setEnabled(canOperate));
    }

    private record ImageResult(ImageIcon icon, String message) {
    }
}
