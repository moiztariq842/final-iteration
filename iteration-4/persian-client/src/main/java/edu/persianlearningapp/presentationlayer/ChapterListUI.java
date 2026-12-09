package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.ILearnerChapterBO;
import edu.persianlearningapp.dto.ChapterDTO;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * UC-10 screen 1 (learner): the list of chapters (FR-LC-01). The learner opens one with the
 * button, a double click or Enter (FR-LC-02). When there are no chapters a friendly message is
 * shown instead of an empty list (FR-LC-07); a loading error is explained, not hidden (NFR-US-07).
 */
public class ChapterListUI extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String LIST = "list";
    private static final String EMPTY = "empty";

    private final ILearnerChapterBO chapters;
    private final LearnerNavigator navigator;
    private final DefaultListModel<ChapterDTO> model = new DefaultListModel<ChapterDTO>();
    private final JList<ChapterDTO> list = new JList<ChapterDTO>(model);
    private final CardLayout cards = new CardLayout();
    private final JPanel centre = new JPanel(cards);
    private final JLabel emptyMessage = new JLabel("", SwingConstants.CENTER);
    private final JLabel subtitle = new JLabel();
    private final JButton openButton = UiStyle.primaryButton("باب کھولیں — Open chapter");

    public ChapterListUI(ILearnerChapterBO chapters, LearnerNavigator navigator) {
        super(new BorderLayout());
        this.chapters = chapters;
        this.navigator = navigator;
        setBackground(UiStyle.BACKGROUND);
        add(UiStyle.header(new JLabel("اپنا باب منتخب کریں — Choose a chapter"), subtitle), BorderLayout.NORTH);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(58);
        list.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        list.setCellRenderer(new ChapterRenderer());
        list.addListSelectionListener(e -> openButton.setEnabled(list.getSelectedValue() != null));
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openSelected();
                }
            }
        });
        list.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    openSelected();
                }
            }
        });
        UiStyle.setAccessibleName(list, "Chapters");

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(UiStyle.BORDER));
        JPanel listCard = UiStyle.clear(new BorderLayout());
        listCard.setBorder(BorderFactory.createEmptyBorder(20, 24, 0, 24));
        listCard.add(scroll, BorderLayout.CENTER);

        JPanel emptyCard = UiStyle.clear(new GridBagLayout());
        emptyMessage.setFont(UiStyle.SUBHEADING_FONT);
        emptyMessage.setForeground(UiStyle.MUTED_TEXT);
        emptyCard.add(emptyMessage);

        centre.setOpaque(false);
        centre.add(listCard, LIST);
        centre.add(emptyCard, EMPTY);
        add(centre, BorderLayout.CENTER);

        JPanel buttons = UiStyle.clear(new FlowLayout(FlowLayout.TRAILING, UiStyle.GAP, 16));
        JButton refresh = UiStyle.secondaryButton("تازہ کریں — Refresh");
        refresh.addActionListener(e -> refresh());
        openButton.addActionListener(e -> openSelected());
        buttons.add(refresh);
        buttons.add(openButton);
        add(buttons, BorderLayout.SOUTH);
    }

    /** Loads the chapters again (called every time the learner comes back to this screen). */
    public void refresh() {
        model.clear();
        try {
            List<ChapterDTO> available = chapters.getAvailableChapters();
            for (ChapterDTO chapter : available) {
                model.addElement(chapter);
            }
            if (available.isEmpty()) {                                                    // FR-LC-07
                showMessage("<html><div style='text-align:center'>ابھی کوئی باب دستیاب نہیں ہے۔<br>"
                        + "No chapters are available yet. Please ask your teacher (the administrator) to add one."
                        + "</div></html>");
                subtitle.setText("کوئی باب نہیں — No chapters yet");
            } else {
                cards.show(centre, LIST);
                subtitle.setText(available.size() + " ابواب دستیاب  —  " + available.size()
                        + " chapters available · select one and press Open");
                list.setSelectedIndex(0);
            }
        } catch (BusinessException e) {
            showMessage("<html><div style='text-align:center'>" + e.getMessage().replace("\n", "<br>") + "</div></html>");
            subtitle.setText("ابواب لوڈ نہیں ہو سکے — The chapters could not be loaded");
        }
        openButton.setEnabled(list.getSelectedValue() != null);
    }

    /** FR-LC-07: true when the informative "no chapters" message is shown instead of the list. */
    boolean isShowingMessage() {
        return model.isEmpty();
    }

    String getMessageText() {
        return emptyMessage.getText();
    }

    List<ChapterDTO> getShownChapters() {
        return java.util.Collections.list(model.elements());
    }

    void select(int index) {
        list.setSelectedIndex(index);
    }

    void openSelected() {
        ChapterDTO selected = list.getSelectedValue();
        if (selected != null) {
            navigator.showChapter(selected.getId());                                     // FR-LC-02
        }
    }

    private void showMessage(String html) {
        emptyMessage.setText(html);
        cards.show(centre, EMPTY);
    }

    /** Shows each chapter as a numbered row with its title, right-to-left. */
    private static final class ChapterRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            label.setText("باب " + (index + 1) + "  ·  " + ((ChapterDTO) value).getTitle());
            label.setFont(UiStyle.SUBHEADING_FONT);
            label.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
            label.setHorizontalAlignment(SwingConstants.RIGHT);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiStyle.BORDER),
                    BorderFactory.createEmptyBorder(0, 18, 0, 18)));
            if (!isSelected) {
                label.setBackground(UiStyle.SURFACE);
                label.setForeground(UiStyle.TEXT);
            } else {
                label.setBackground(UiStyle.PRIMARY_LIGHT);
                label.setForeground(Color.WHITE);
            }
            return label;
        }
    }
}
