package edu.persianlearningapp.presentationlayer;

import edu.persianlearningapp.dto.ResponseDTO;

import javax.swing.JComponent;

/**
 * The input area for answering one question (UC-11, FR-EA-03 to FR-EA-05): option buttons,
 * matching drop-downs or a text box. The exercise screen works only with this interface, so it
 * does not need to know which kind of question it is showing (Polymorphism, Open/Closed).
 */
interface ResponseEditor {

    /** The component that is placed on the screen. */
    JComponent getComponent();

    /** The learner's current answer (an unanswered response when nothing was given). */
    ResponseDTO getResponse();

    /** Shows a previously saved answer again (FR-EA-06, NFR-RL-04). Null clears the editor. */
    void showResponse(ResponseDTO response);
}
