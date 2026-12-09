package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.ExerciseResultDTO;
import edu.persianlearningapp.dto.ResultFeedbackDTO;

/**
 * Business operations of UC-12: view results and corrective feedback (learner).
 * Small interface (Interface Segregation Principle): the result screen depends only on this.
 */
public interface IResultFeedbackBO {

    /** FR-RF-01 to FR-RF-06: the evaluated attempt turned into display-ready feedback. */
    ResultFeedbackDTO buildFeedback(ExerciseResultDTO result) throws BusinessException;
}
