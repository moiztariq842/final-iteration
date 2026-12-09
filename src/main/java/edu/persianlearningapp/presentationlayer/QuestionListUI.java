package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.businesslayer.BusinessException;
import edu.persianlearningapp.businesslayer.IExerciseConfigurationBO;
import edu.persianlearningapp.businesslayer.LearningEvent;
import edu.persianlearningapp.businesslayer.LearningEventSource;
import edu.persianlearningapp.businesslayer.Observer;
import edu.persianlearningapp.dataaccesslayer.ExerciseType;
import edu.persianlearningapp.dto.QuestionDTO;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * Abstract screen for one Iteration 2 use case (UC-05, UC-06, UC-07 or UC-08). Each use case
 * has its own tab in the main window.
 *
 * Top: the use-case title, the selected chapter, and a tick box "use this exercise type in this
 * chapter" (FR-EX-02 / FR-EX-03 - each chapter chooses its own subset of exercise types).
 * Middle: the questions of this type in their saved order (UC main flow step 1).
 * Bottom: Add, View/Edit, Delete (confirmation names the dependent data, BR-11, BR-13),
 * Up/Down (FR-EX-11) and Refresh.
 *
 * Each subclass fills in only what differs per exercise type: how questions are loaded and
 * described, and the editor dialog (Template Method idea - Open/Closed Principle).
 *
 * It is an OBSERVER of the business layer: when questions of its type or the chapter's exercise
 * types change, the facade publishes an event and this screen refreshes itself.
 */
public abstract class QuestionListUI<Q extends QuestionDTO> extends JPanel implements Observer {

    private static final long serialVersionUID = 1L;

    /** Saving inside an editor dialog; throws BusinessException when the input is invalid. */
    protected interface EditorSave {
        void save() throws BusinessException;
    }

    protected String chapterId;

    private final ExerciseType exerciseType;
    private final IExerciseConfigurationBO exerciseTypes;
    private final String useCaseLabel;
    private String chapterTitle = "";
    private final DefaultListModel<Q> listModel = new DefaultListModel<Q>();
    private final JList<Q> questionList = new JList<Q>(listModel);
    private final JLabel chapterLabel = new JLabel(" ");
    private final JLabel statusLabel = new JLabel(" ");
    private final JCheckBox useTypeBox = new JCheckBox();
    private final List<JButton> questionButtons = new ArrayList<JButton>();

    /**
     * @param useCaseLabel  e.g. "UC-05", shown in the screen title
     * @param exerciseTypes only the exercise-type operations (Interface Segregation)
     */
    protected QuestionListUI(String useCaseLabel, ExerciseType exerciseType, IExerciseConfigurationBO exerciseTypes) {
        this.useCaseLabel = useCaseLabel;
        this.exerciseType = exerciseType;
        this.exerciseTypes = exerciseTypes;
        buildLayout();
        loadChapter(null, null);
    }

    public ExerciseType getExerciseType() {
        return exerciseType;
    }

    /** OBSERVER: pull the event and refresh when it concerns this type in the shown chapter. */
    @Override
    public void update(LearningEventSource source) {
        LearningEvent event = source.getLastEvent();
        if (chapterId == null || !event.concernsChapter(chapterId)) {
            return;
        }
        if (event.getKind() == LearningEvent.Kind.QUESTIONS_CHANGED && event.getExerciseType() == exerciseType) {
            String selectedId = questionList.getSelectedValue() == null ? null : questionList.getSelectedValue().getId();
            refresh();
            if (selectedId != null) {
                selectById(selectedId);
            }
        } else if (event.getKind() == LearningEvent.Kind.EXERCISE_TYPES_CHANGED) {
            refreshTypeState();
        }
    }

    // ---------------------------------------------------------------- per-type parts

    protected abstract List<Q> loadQuestions(String chapterId) throws BusinessException;

    /** One line shown in the question list. */
    protected abstract String describe(Q question);

    /** BR-13: the dependent data that is deleted together with the question. */
    protected abstract String dependentData(Q question);

    /** Shows the add (existing == null) or edit dialog. @return true when the question was saved */
    protected abstract boolean showEditor(Q existingOrNull);

    protected abstract boolean deleteQuestion(String questionId, boolean confirmed) throws BusinessException;

    protected abstract void moveQuestion(String chapterId, String questionId, boolean up) throws BusinessException;

    // ---------------------------------------------------------------- shared behaviour

    /** Shows the questions of a chapter (null clears the screen). */
    public void loadChapter(String newChapterId, String newChapterTitle) {
        this.chapterId = newChapterId;
        this.chapterTitle = newChapterTitle == null ? "" : newChapterTitle;
        chapterLabel.setText(newChapterId == null
                ? "کوئی باب منتخب نہیں — No chapter selected"
                : "باب — Chapter: " + chapterTitle);
        refreshTypeState();
        refresh();
    }

    public void refresh() {
        listModel.clear();
        if (chapterId == null) {
            setStatus(" ", UiStyle.MUTED_TEXT);
            return;
        }
        try {
            List<Q> questions = loadQuestions(chapterId);
            for (Q question : questions) {
                listModel.addElement(question);
            }
            if (useTypeBox.isSelected()) {
                setStatus("کل سوالات: " + questions.size() + "  |  Total questions: " + questions.size(),
                        UiStyle.MUTED_TEXT);
            }
        } catch (BusinessException e) {
            setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
        }
    }

    /** FR-EX-02: shows whether this chapter uses this exercise type; questions can be added only if it does. */
    private void refreshTypeState() {
        boolean used = false;
        if (chapterId != null) {
            try {
                used = exerciseTypes.getChapterExerciseTypes(chapterId).contains(exerciseType);
            } catch (BusinessException e) {
                setStatus(e.getMessage(), UiStyle.ERROR_COLOR);
            }
        }
        useTypeBox.setEnabled(chapterId != null);
        useTypeBox.setSelected(used);
        for (JButton button : questionButtons) {
            button.setEnabled(used);
        }
        if (chapterId != null && !used) {
            setStatus("یہ مشق اس باب میں استعمال نہیں ہو رہی۔ سوال شامل کرنے کے لیے اوپر والا خانہ منتخب کریں۔"
                    + " — Tick the box above to use this exercise type in this chapter.", UiStyle.INFO_COLOR);
        }
    }

    /** FR-EX-02, FR-EX-03: adds or removes this exercise type for the chapter. */
    private void useTypeToggled() {
        if (chapterId == null) {
            return;
        }
        boolean wanted = useTypeBox.isSelected();
        try {
            List<ExerciseType> types = new ArrayList<ExerciseType>(exerciseTypes.getChapterExerciseTypes(chapterId));
            if (wanted && !types.contains(exerciseType)) {
                types.add(exerciseType);
            } else if (!wanted) {
                types.remove(exerciseType);
            }
            exerciseTypes.saveChapterExerciseTypes(chapterId, types);  // observers (this screen too) are told
            refreshTypeState();
            refresh();
        } catch (BusinessException e) {
            useTypeBox.setSelected(!wanted);   // keep the last saved state (BR-15)
            showError(e.getMessage());
        }
    }

    private void buildLayout() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel(exerciseType.getUrduLabel() + " — " + exerciseType.getEnglishLabel()
                + " — " + useCaseLabel);
        title.setFont(UiStyle.TITLE_FONT);
        chapterLabel.setFont(UiStyle.SMALL_FONT.deriveFont(java.awt.Font.BOLD));
        useTypeBox.setText("اس باب میں یہ مشق استعمال کریں — Use " + exerciseType.getEnglishLabel()
                + " in this chapter");
        useTypeBox.setFont(UiStyle.SMALL_FONT);
        useTypeBox.addActionListener(e -> useTypeToggled());
        JPanel north = new JPanel(new GridLayout(3, 1));
        north.add(title);
        north.add(chapterLabel);
        north.add(useTypeBox);
        add(north, BorderLayout.NORTH);

        questionList.setFont(UiStyle.TEXT_FONT);
        questionList.setFixedCellHeight(32);
        questionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        questionList.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        questionList.setCellRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            @SuppressWarnings("unchecked")
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setText((index + 1) + ". " + describe((Q) value));
                return this;
            }
        });
        questionList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    editSelected();
                }
            }
        });
        add(new JScrollPane(questionList), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        buttons.add(questionButton("نیا سوال — Add", e -> addQuestion()));
        buttons.add(questionButton("دیکھیں / ترمیم — View / Edit", e -> editSelected()));
        buttons.add(questionButton("حذف — Delete", e -> deleteSelected()));
        buttons.add(questionButton("اوپر ↑ Up", e -> moveSelected(true)));
        buttons.add(questionButton("نیچے ↓ Down", e -> moveSelected(false)));
        buttons.add(button("تازہ کریں — Refresh", e -> refresh()));
        statusLabel.setFont(UiStyle.SMALL_FONT);
        JPanel south = new JPanel(new BorderLayout());
        south.add(buttons, BorderLayout.NORTH);
        south.add(statusLabel, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);
    }

    private void addQuestion() {
        if (chapterId == null) {
            showError("براہ کرم پہلے ایک باب منتخب کریں۔ — Please select a chapter first.");
            return;
        }
        if (showEditor(null)) {
            // the list was already refreshed by update() - the facade notified this observer
            questionList.setSelectedIndex(listModel.size() - 1);
            setStatus("سوال محفوظ ہو گیا — Question saved.", UiStyle.SUCCESS_COLOR);
        }
    }

    private void editSelected() {
        Q selected = questionList.getSelectedValue();
        if (selected == null) {
            showError("براہ کرم ایک سوال منتخب کریں۔ — Please select a question.");
            return;
        }
        if (showEditor(selected)) {
            selectById(selected.getId());
            setStatus("سوال اپ ڈیٹ ہو گیا — Question updated.", UiStyle.SUCCESS_COLOR);
        }
    }

    /** FR-EX-08, BR-11, BR-13: confirmation names the data that is deleted with the question. */
    private void deleteSelected() {
        Q selected = questionList.getSelectedValue();
        if (selected == null) {
            showError("براہ کرم ایک سوال منتخب کریں۔ — Please select a question.");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "کیا آپ یہ سوال حذف کرنا چاہتے ہیں؟ — Delete this question?\n\n" + selected.getPrompt()
                + "\n\nاس کے ساتھ یہ بھی حذف ہو جائے گا — This will also be deleted:\n" + dependentData(selected),
                "حذف کی تصدیق — Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        try {
            if (deleteQuestion(selected.getId(), answer == JOptionPane.YES_OPTION)) {
                setStatus("سوال حذف ہو گیا — Question deleted.", UiStyle.SUCCESS_COLOR);
            } else {
                setStatus("حذف منسوخ — Delete cancelled. Nothing was changed.", UiStyle.INFO_COLOR);
            }
        } catch (BusinessException e) {
            showError(e.getMessage());
        }
    }

    private void moveSelected(boolean up) {
        Q selected = questionList.getSelectedValue();
        if (selected == null) {
            showError("براہ کرم ایک سوال منتخب کریں۔ — Please select a question.");
            return;
        }
        try {
            moveQuestion(chapterId, selected.getId(), up);
            selectById(selected.getId());
            setStatus("ترتیب محفوظ ہو گئی — Order saved.", UiStyle.SUCCESS_COLOR);
        } catch (BusinessException e) {
            showError(e.getMessage());
        }
    }

    private void selectById(String questionId) {
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).getId().equals(questionId)) {
                questionList.setSelectedIndex(i);
                return;
            }
        }
    }

    // ---------------------------------------------------------------- helpers for subclasses

    /**
     * Shows the editor until it is saved or cancelled. If saving fails, the message is shown
     * and the dialog opens again with everything the administrator typed (BR-16).
     */
    protected boolean runEditor(boolean isNew, JComponent panel, EditorSave save) {
        String title = useCaseLabel + " " + exerciseType.getEnglishLabel() + "  |  " + chapterTitle + "  —  "
                + (isNew ? "نیا سوال — New question" : "سوال میں ترمیم — Edit question");
        while (true) {
            int result = JOptionPane.showConfirmDialog(this, panel, title,
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (result != JOptionPane.OK_OPTION) {
                return false;
            }
            try {
                save.save();
                return true;
            } catch (BusinessException e) {
                showError(e.getMessage());
            }
        }
    }

    /** A one-column form: alternating label texts (String) and input components. */
    protected static JPanel form(Object... labelsAndFields) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(3, 3, 3, 3);
        int row = 0;
        for (Object part : labelsAndFields) {
            c.gridy = row++;
            if (part instanceof String) {
                JLabel label = new JLabel((String) part);
                label.setFont(UiStyle.SMALL_FONT);
                panel.add(label, c);
            } else if (part instanceof JTextArea) {
                panel.add(new JScrollPane((JTextArea) part), c);
            } else {
                panel.add((Component) part, c);
            }
        }
        return panel;
    }

    protected static JTextArea rtlArea(String text, int rows) {
        JTextArea area = new JTextArea(text, rows, 40);
        area.setFont(UiStyle.TEXT_FONT);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        return area;
    }

    protected static JTextField rtlField(String text) {
        JTextField field = new JTextField(text, 40);
        field.setFont(UiStyle.TEXT_FONT);
        field.setComponentOrientation(ComponentOrientation.RIGHT_TO_LEFT);
        return field;
    }

    protected static String textOf(String value) {
        return value == null ? "" : value;
    }

    protected void showError(String message) {
        setStatus(message, UiStyle.ERROR_COLOR);
        JOptionPane.showMessageDialog(this, message, "خرابی — Error", JOptionPane.ERROR_MESSAGE);
    }

    private void setStatus(String message, Color color) {
        statusLabel.setText(message.split("\n")[0]);
        statusLabel.setForeground(color);
    }

    private JButton questionButton(String text, ActionListener action) {
        JButton button = button(text, action);
        questionButtons.add(button);
        return button;
    }

    private static JButton button(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.setFont(UiStyle.SMALL_FONT);
        button.addActionListener(action);
        return button;
    }
}
