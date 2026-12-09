package edu.persianlearningapp.presentationlayer;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * The real confirmation dialogs of the exercise screen (UC-11), with clear Urdu + English buttons
 * instead of a plain Yes/No, so the learner knows exactly what each choice does (NFR-US-05, -06).
 */
class DialogSubmissionPrompt implements SubmissionPrompt {

    @Override
    public boolean confirmSubmission(Component parent, List<Integer> unansweredNumbers) {
        String submit = unansweredNumbers.isEmpty() ? "جمع کرائیں — Submit" : "پھر بھی جمع کرائیں — Submit anyway";
        String back = "مشق پر واپس جائیں — Return to exercise";
        String message;
        if (unansweredNumbers.isEmpty()) {
            message = "کیا آپ اپنے جوابات جمع کرانا چاہتے ہیں؟ جمع کرانے کے بعد جوابات تبدیل نہیں ہو سکیں گے۔\n"
                    + "Submit your answers now? You cannot change them after submitting.";
        } else {
            List<String> numbers = new ArrayList<String>();
            for (Integer number : unansweredNumbers) {
                numbers.add(String.valueOf(number));
            }
            message = "ان سوالات کا جواب نہیں دیا گیا: " + String.join("، ", numbers) + "\n"
                    + "These questions are not answered: " + String.join(", ", numbers) + "\n\n"
                    + "جواب نہ دیے گئے سوال کو صفر نمبر ملیں گے۔ — Unanswered questions score zero.";
        }
        int choice = JOptionPane.showOptionDialog(parent, message, "جوابات جمع کرائیں — Submit answers",
                JOptionPane.DEFAULT_OPTION, unansweredNumbers.isEmpty() ? JOptionPane.QUESTION_MESSAGE
                        : JOptionPane.WARNING_MESSAGE, null, new Object[] {submit, back}, back);
        return choice == 0;
    }

    @Override
    public boolean confirmLeave(Component parent) {
        String leave = "مشق چھوڑیں — Leave exercise";
        String stay = "مشق جاری رکھیں — Keep answering";
        int choice = JOptionPane.showOptionDialog(parent,
                "کیا آپ مشق چھوڑنا چاہتے ہیں؟ آپ کے جوابات محفوظ نہیں ہوں گے۔\n"
                + "Leave the exercise? Your answers will not be kept.",
                "مشق چھوڑیں — Leave exercise", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, new Object[] {leave, stay}, stay);
        return choice == 0;
    }
}
