package edu.persianlearningapp.presentationlayer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

/**
 * Start screen (Iteration 3): the two actors of the SRS choose where to go.
 *   Administrator -> prepares chapters and exercises (UC-01 to UC-09);
 *   Learner       -> reads chapters, practises and sees results (UC-10 to UC-12).
 * Authentication is out of scope (SRS 3), so choosing a role is the entry precondition.
 */
public class HomeUI extends JPanel {

    private static final long serialVersionUID = 1L;

    public HomeUI(Runnable openAdministrator, Runnable openLearner) {
        super(new GridBagLayout());
        setBackground(UiStyle.BACKGROUND);

        JPanel content = UiStyle.clear(new BorderLayout(0, 28));
        JPanel titles = UiStyle.clear(null);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(centred(UiStyle.label("فارسی زبان سیکھیں", UiStyle.SCORE_FONT.deriveFont(44f), UiStyle.ACCENT_TEXT)));
        titles.add(centred(UiStyle.label("Persian Language Learning", UiStyle.HEADING_FONT, UiStyle.TEXT)));
        titles.add(Box.createVerticalStrut(8));
        titles.add(centred(UiStyle.label("اردو بولنے والوں کے لیے فارسی  ·  آپ کون ہیں؟", UiStyle.TEXT_FONT, UiStyle.MUTED_TEXT)));
        titles.add(centred(UiStyle.label("Persian for Urdu speakers  ·  Who are you?", UiStyle.SMALL_FONT, UiStyle.MUTED_TEXT)));
        content.add(titles, BorderLayout.NORTH);

        JPanel roles = UiStyle.clear(new GridLayout(1, 2, 24, 0));
        roles.add(roleCard("طالب علم", "Learner",
                "ابواب پڑھیں، مشق کریں اور نتیجہ دیکھیں", "Read chapters, practise and see your results",
                "سیکھنا شروع کریں — Start learning", true, openLearner));
        roles.add(roleCard("منتظم", "Administrator",
                "ابواب، مواد، لغت اور مشقیں تیار کریں", "Prepare chapters, content, glossaries and exercises",
                "انتظامیہ کھولیں — Open administration", false, openAdministrator));
        content.add(roles, BorderLayout.CENTER);
        add(content);
    }

    private static JPanel roleCard(String urduTitle, String englishTitle, String urduText, String englishText,
                                   String buttonText, boolean primary, final Runnable action) {
        JPanel card = UiStyle.card();
        card.setBorder(UiStyle.cardBorder(26));
        JPanel text = UiStyle.clear(null);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(centred(UiStyle.label(urduTitle, UiStyle.HEADING_FONT, UiStyle.ACCENT_TEXT)));
        text.add(centred(UiStyle.label(englishTitle, UiStyle.SUBHEADING_FONT, UiStyle.TEXT)));
        text.add(Box.createVerticalStrut(10));
        text.add(centred(UiStyle.label(urduText, UiStyle.TEXT_FONT, UiStyle.MUTED_TEXT)));
        text.add(centred(UiStyle.label(englishText, UiStyle.SMALL_FONT, UiStyle.MUTED_TEXT)));
        card.add(text, BorderLayout.CENTER);
        JButton button = primary ? UiStyle.primaryButton(buttonText) : UiStyle.secondaryButton(buttonText);
        button.addActionListener(e -> action.run());
        card.add(button, BorderLayout.SOUTH);
        return card;
    }

    private static Component centred(JLabel label) {
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }
}
