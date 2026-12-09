# Architecture — Persian Language Learning App (Iterations 1, 2 and 3)

## Three layers, three packages (+ one DTO package)

| # | Layer | Package | Classes |
|---|---|---|---|
| 1 | **Presentation Layer** | `edu.persianlearningapp.presentationlayer` | `App` (start + wiring), `MainFrame`, `UiStyle`. Iteration 1: `ChapterUI`, `StructureUI`, `ContentUI`, `GlossaryUI`. Iteration 2 (one tab per use case): `QuestionListUI` (abstract), `MultipleChoiceUI`, `VocabularyMatchingUI`, `SentenceCompletionUI`, `TranslationUI`, `RowTableEditor` |
| 2 | **Business Logic Layer** | `edu.persianlearningapp.businesslayer` | `IBusinessFacade`, `BusinessFacade`, `BusinessException`. BO interfaces: `IChapterBO`, `IStructureBO`, `IContentBO`, `IGlossaryBO`, `IExerciseConfigurationBO`, `IMultipleChoiceQuestionBO`, `IVocabularyMatchingQuestionBO`, `ISentenceCompletionQuestionBO`, `ITranslationQuestionBO`. BOs: `ChapterBO`, `StructureBO`, `ContentBO`, `GlossaryBO`, `ExerciseConfigurationBO`, `QuestionBO` (abstract), `MultipleChoiceQuestionBO`, `VocabularyMatchingQuestionBO`, `SentenceCompletionQuestionBO`, `TranslationQuestionBO`. Observer: `Observer`, `Observable` (abstract), `LearningEventSource`, `LearningEvent` |
| 3 | **Data Access Layer** | `edu.persianlearningapp.dataaccesslayer` | `IDALFacade`, `DALFacade`, `IDAOFactory`, `AbstractDAOFactory`, `MySQLDAOFactory`, `DatabaseConnection`, `DALException`, the `I...DAO` interfaces with their `MySQL...DAO` classes, `AbstractMySQLQuestionDAO`. Enums: `ComponentType`, `ExerciseType` |
| - | **DTOs** (data passed between all three layers) | `edu.persianlearningapp.dto` | `ChapterDTO`, `ChapterComponentDTO`, `ComponentContentDTO`, `GlossaryEntryDTO`, `QuestionDTO`, `MultipleChoiceQuestionDTO`, `AnswerOptionDTO`, `VocabularyMatchingQuestionDTO`, `MatchingPairDTO`, `SentenceCompletionQuestionDTO`, `TranslationQuestionDTO` |

## The same shape in both lower layers

| | Data Access Layer (LMS course notes) | Business Logic Layer (same idea) |
|---|---|---|
| Small interface per part | `IChapterDAO`, `IGlossaryDAO`, … | `IChapterBO`, `IGlossaryBO`, … |
| Class implementing it | `MySQLChapterDAO`, … | `ChapterBO`, … |
| Facade interface | `IDALFacade extends IChapterDAO, IGlossaryDAO, …` | `IBusinessFacade extends IChapterBO, IGlossaryBO, …` |
| Facade class (delegates) | `DALFacade` | `BusinessFacade` |
| Who uses the facade | the BOs (through `IDALFacade`) | the screens (through `IBusinessFacade` or just one `I…BO`) |

**Interface Segregation:**
- Each question screen gets **only its own small interface**. `MultipleChoiceUI` receives an `IMultipleChoiceQuestionBO`, not the whole facade.
- `MainFrame`, which combines all use cases, receives `IBusinessFacade`. Each Iteration 2 screen receives only its own question BO interface plus `IExerciseConfigurationBO` (the facade implements both).

## How the application is wired (same steps as `Main` in the course notes)

`App.main()` is the only place that creates the layers:

```java
IDAOFactory factory = AbstractDAOFactory.getInstance();        // 1. factory chosen in config.properties
IDALFacade dalFacade = new DALFacade(                          // 2. DAOs injected into the DAL facade
        factory.createChapterDAO(), factory.createComponentDAO(),
        factory.createComponentContentDAO(), factory.createGlossaryDAO(),
        factory.createMultipleChoiceQuestionDAO(), factory.createVocabularyMatchingQuestionDAO(),
        factory.createSentenceCompletionQuestionDAO(), factory.createTranslationQuestionDAO(),
        factory.createExerciseConfigurationDAO(), factory.createQuestionDAO());
IBusinessFacade businessFacade = new BusinessFacade(dalFacade); // 3. DAL facade injected into the BLL
new MainFrame(businessFacade);                                  // 4. BLL facade injected into the UI
```

`config.properties`: `dal.factory=edu.persianlearningapp.dataaccesslayer.MySQLDAOFactory`

## Observer pattern (as in the course notes)

| Course notes | This project |
|---|---|
| `Observer` interface with `update(WeatherStation)` | `Observer` with `update(LearningEventSource)` (pull style) |
| abstract `Observable` (`addObserver`, `removeObserver`, `countObservers`, `clearObservers`, `notifyObservers` over a snapshot, deferred removal, abstract `dispatch`) | `Observable`, the same; a failing observer does not stop the others (the extension suggested in the notes) |
| concrete subject `WeatherStation` | `LearningEventSource` (holds the last `LearningEvent`; `getLastEvent()` is the accessor observers pull) |
| displays that observe | `ChapterUI`, `ContentUI` and every `QuestionListUI` (one per UC-05..UC-08 tab) |

**How it works:**
1. `BusinessFacade` owns one `LearningEventSource`.
2. After every **successful** change (chapter added, renamed or deleted; structure, content, glossary, exercise types or questions changed), it publishes a `LearningEvent` (kind, chapter, exercise type).
3. Every observing screen pulls the event and refreshes itself if the change concerns it.

**Why it helps:**
- The business layer never needs to know which screens exist.
- A change made in one screen shows up immediately in the others.

**When nothing is published:** if validation fails or a delete is cancelled, no event is sent.

## Class diagram

```mermaid
classDiagram
    direction TB

    class IBusinessFacade { <<interface>> +addObserver() +removeObserver() }
    class IChapterBO { <<interface>> }
    class IMultipleChoiceQuestionBO { <<interface>> }
    class QuestionBO { <<abstract>> +reorderQuestions() +moveQuestion() }
    class Observer { <<interface>> +update(LearningEventSource) }
    class Observable { <<abstract>> +addObserver() +removeObserver() #notifyObservers() #dispatch() }
    class IDALFacade { <<interface>> }
    class IChapterDAO { <<interface>> }
    class IMultipleChoiceQuestionDAO { <<interface>> }
    class IDAOFactory { <<interface>> }
    class AbstractDAOFactory { <<abstract>> +getInstance()$ IDAOFactory }
    class QuestionListUI { <<abstract>> }

    IChapterBO <|-- IBusinessFacade
    IMultipleChoiceQuestionBO <|-- IBusinessFacade
    IBusinessFacade <|.. BusinessFacade
    IChapterBO <|.. ChapterBO
    IMultipleChoiceQuestionBO <|.. MultipleChoiceQuestionBO
    QuestionBO <|-- MultipleChoiceQuestionBO
    BusinessFacade *-- ChapterBO
    BusinessFacade *-- MultipleChoiceQuestionBO
    BusinessFacade *-- LearningEventSource
    Observable <|-- LearningEventSource
    Observable o-- Observer
    Observer <|.. ChapterUI
    Observer <|.. QuestionListUI
    QuestionListUI <|-- MultipleChoiceUI
    MultipleChoiceUI --> IMultipleChoiceQuestionBO
    MainFrame --> IBusinessFacade
    MainFrame *-- QuestionListUI
    QuestionListUI --> IExerciseConfigurationBO

    ChapterBO --> IDALFacade
    QuestionBO --> IDALFacade
    IChapterDAO <|-- IDALFacade
    IMultipleChoiceQuestionDAO <|-- IDALFacade
    IDALFacade <|.. DALFacade
    DALFacade o-- IChapterDAO
    DALFacade o-- IMultipleChoiceQuestionDAO
    IChapterDAO <|.. MySQLChapterDAO
    IMultipleChoiceQuestionDAO <|.. MySQLMultipleChoiceQuestionDAO
    AbstractMySQLQuestionDAO <|-- MySQLMultipleChoiceQuestionDAO
    IDAOFactory <|.. AbstractDAOFactory
    AbstractDAOFactory <|-- MySQLDAOFactory

    QuestionDTO <|-- MultipleChoiceQuestionDTO
    MultipleChoiceQuestionDTO "1" *-- "2..*" AnswerOptionDTO
```

The diagram shows one use case of each kind; the others (glossary, structure, content; vocabulary matching,
sentence completion, translation) follow exactly the same shape.

**Relationships, following the UML-to-Java rules:**
- **Composition:**
  - `BusinessFacade *-- ChapterBO`: the facade creates and owns its BOs.
  - `MainFrame *-- QuestionListUI`: the main window creates and owns one question screen (tab) per use case UC-05..UC-08.
  - `MultipleChoiceQuestionDTO "1" *-- "2..*" AnswerOptionDTO`: a `List<AnswerOptionDTO>`, and the BO ensures it has at least two.
- **Aggregation:**
  - `DALFacade o-- IChapterDAO`: the DAOs are created outside and passed in.
  - `Observable o-- Observer`: observers exist on their own and are only registered.
- **Unidirectional association:**
  - `ChapterBO --> IDALFacade`;
  - `MultipleChoiceUI --> IMultipleChoiceQuestionBO`;
  - `QuestionListUI --> IExerciseConfigurationBO` (the "use this exercise type in this chapter" tick box).
- **Inheritance** (`extends`):
  - `QuestionBO <|-- MultipleChoiceQuestionBO`;
  - `Observable <|-- LearningEventSource`;
  - interface inheritance: `IChapterBO <|-- IBusinessFacade`.
- **Realization** (`implements`):
  - `IChapterBO <|.. ChapterBO`;
  - `Observer <|.. ChapterUI`.

## Rules the layers follow

1. **Calls go downward only:** Presentation → Business Logic → Data Access.
   - The only upward message is the Observer notification. It goes through the `Observer` interface that the
     business layer defines, so the business layer still knows no screen class (Dependency Inversion).
2. **Only through the facade (or one small interface):**
   - The UI uses `IBusinessFacade` or a single `I…BO`.
   - The BOs use only `IDALFacade`.
3. **No layer creates the layer below it.** Everything is created once in `App.main()` and injected through
   constructors.
4. **Each layer hides its technology:**
   - SQL, JDBC and `SQLException` exist only inside the `MySQL...DAO` classes, which throw `DALException`.
   - The BLL turns that into a `BusinessException` with an Urdu/English message and the name of the wrong field.
   - Swing exists only in the Presentation Layer.
5. **Business rules live only in the BLL.** Screens show and collect data. DAOs only run SQL.

## Design patterns and principles (course material → where in the code)

| Course material | Where |
|---|---|
| Facade (LMS notes) | `IDALFacade` / `DALFacade`; `IBusinessFacade` / `BusinessFacade` |
| Abstract Factory + config file (LMS notes) | `IDAOFactory`, `AbstractDAOFactory.getInstance()` reading `config.properties`, `MySQLDAOFactory`; tests: `StubDAOFactory` |
| Dependency Injection (LMS notes) | every DAO, the DAL facade and the business facade are passed in through constructors from `App.main()` |
| Observer (Observer notes) | `Observer`, `Observable`, `LearningEventSource`, `LearningEvent`; observers: `ChapterUI`, `ContentUI`, `QuestionListUI` |
| Singleton | `AbstractDAOFactory.getInstance()`, `DatabaseConnection.getInstance()` |
| DAO / DTO | `I...DAO` + `MySQL...DAO`; DTO classes named `...DTO` (e.g. `ChapterDTO`, `QuestionDTO`) in their own package `edu.persianlearningapp.dto` |
| SOLID **S** Single Responsibility | one BO per use case; DAOs only persist; screens only display; `Observable` only manages observers |
| SOLID **O** Open/Closed | a new exercise type = new subclasses of `QuestionBO`, `QuestionListUI`, `AbstractMySQLQuestionDAO` (no change to the base classes); a new database = new factory in `config.properties` |
| SOLID **L** Liskov Substitution | any `I…DAO` implementation (MySQL or stub) and any `QuestionListUI` subclass can replace another |
| SOLID **I** Interface Segregation | small `I…DAO` and `I…BO` interfaces; question screens depend on one `I…BO` only |
| SOLID **D** Dependency Inversion | BOs depend on `IDALFacade`; screens depend on `IBusinessFacade` / `I…BO`; the BLL notifies the UI only through its own `Observer` interface |
| GRASP Controller | `BusinessFacade` handles every system event from the UI |
| GRASP Creator | `BusinessFacade` creates its BOs; `MainFrame` creates the question screens (one tab per use case); each BO creates the DTO it validates |
| GRASP Information Expert | `MultipleChoiceQuestionDTO.getCorrectOption()`, `SentenceCompletionQuestionDTO.getAcceptedAnswers()`, `LearningEvent.concernsChapter()` |
| GRASP Low Coupling / High Cohesion | layers talk only through interfaces; each class has one focused job |
| GRASP Indirection / Protected Variations | facades, factory and observer interfaces shield each part from changes in the others |
| GRASP Polymorphism | `QuestionBO`, `QuestionListUI`, `I…DAO` implementations |
| GRASP Pure Fabrication | `DALFacade`, `BusinessFacade`, `LearningEventSource`, `AbstractMySQLQuestionDAO` |

## Naming rules

| Kind | Rule | Example |
|---|---|---|
| Business object / its interface | `<Name>BO` / `I<Name>BO` | `TranslationQuestionBO` / `ITranslationQuestionBO` |
| DAO interface / implementation | `I<Name>DAO` / `MySQL<Name>DAO` | `ITranslationQuestionDAO` / `MySQLTranslationQuestionDAO` |
| Facade / DAO method | verb + entity name | `addTranslationQuestion`, `getTranslationQuestionById` |
| Abstract base class | `Abstract<Name>` or the plain role name | `AbstractDAOFactory`, `QuestionBO`, `Observable` |
| Facades | `IBusinessFacade`, `BusinessFacade`, `IDALFacade`, `DALFacade` | |
| Factories | `IDAOFactory`, `AbstractDAOFactory`, `MySQLDAOFactory` | |
| Screen | `<Name>UI` | `TranslationUI` |
| Test stub | `Stub<Name>` | `StubQuestionDAO` |

## Use case → classes

| Use case | Presentation | Business | Data Access | Tests |
|---|---|---|---|---|
| UC-01 Chapters | `ChapterUI` | `IChapterBO`, `ChapterBO` | `IChapterDAO`, `MySQLChapterDAO` | `ChapterBOTest` |
| UC-02 Structure | `StructureUI` | `IStructureBO`, `StructureBO` | `IComponentDAO`, `MySQLComponentDAO` | `StructureBOTest` |
| UC-03 Content | `ContentUI` | `IContentBO`, `ContentBO` | `IComponentContentDAO`, `MySQLComponentContentDAO` | `ContentBOTest` |
| UC-04 Glossary | `GlossaryUI` | `IGlossaryBO`, `GlossaryBO` | `IGlossaryDAO`, `MySQLGlossaryDAO` | `GlossaryBOTest` |
| Exercise types (shared) | tick box in each UC-05..UC-08 tab (`QuestionListUI`) | `IExerciseConfigurationBO`, `ExerciseConfigurationBO` | `IExerciseConfigurationDAO`, `MySQLExerciseConfigurationDAO` | `ExerciseConfigurationBOTest` |
| Common question rules (shared) | `QuestionListUI` | `QuestionBO` | `IQuestionDAO`, `MySQLQuestionDAO`, `AbstractMySQLQuestionDAO` | in each UC test |
| Observer (shared) | observing screens | `Observer`, `Observable`, `LearningEventSource`, `LearningEvent` | — | `LearningEventSourceTest`, `BusinessFacadeTest` |
| UC-05 Multiple choice | `MultipleChoiceUI` | `IMultipleChoiceQuestionBO`, `MultipleChoiceQuestionBO` | `IMultipleChoiceQuestionDAO`, `MySQLMultipleChoiceQuestionDAO` | `MultipleChoiceQuestionBOTest` (business), `MultipleChoiceQuestionDALFacadeTest` + `MySQLMultipleChoiceQuestionDAOTest` (data access), `MultipleChoiceUITest` (presentation) |
| UC-06 Vocabulary matching | `VocabularyMatchingUI` | `IVocabularyMatchingQuestionBO`, `VocabularyMatchingQuestionBO` | `IVocabularyMatchingQuestionDAO`, `MySQLVocabularyMatchingQuestionDAO` | `VocabularyMatchingQuestionBOTest` (business), `VocabularyMatchingQuestionDALFacadeTest` + `MySQLVocabularyMatchingQuestionDAOTest` (data access), `VocabularyMatchingUITest` (presentation) |
| UC-07 Sentence completion | `SentenceCompletionUI` | `ISentenceCompletionQuestionBO`, `SentenceCompletionQuestionBO` | `ISentenceCompletionQuestionDAO`, `MySQLSentenceCompletionQuestionDAO` | `SentenceCompletionQuestionBOTest` (business), `SentenceCompletionQuestionDALFacadeTest` + `MySQLSentenceCompletionQuestionDAOTest` (data access), `SentenceCompletionUITest` (presentation) |
| UC-08 Translation | `TranslationUI` | `ITranslationQuestionBO`, `TranslationQuestionBO` | `ITranslationQuestionDAO`, `MySQLTranslationQuestionDAO` | `TranslationQuestionBOTest` (business), `TranslationQuestionDALFacadeTest` + `MySQLTranslationQuestionDAOTest` (data access), `TranslationUITest` (presentation) |

## Database

See `database/schema.sql`.
- **Iteration 2 tables:** `chapter_exercise_types`, `questions` (with `display_order` UNIQUE per chapter),
  `question_options`, `question_pairs` and `question_answers`.
- **Automatic creation:** the app creates any missing table on start-up (`CREATE TABLE IF NOT EXISTS`), so an
  Iteration 1 database is extended on first run and the Iteration 1 data is kept.
- **No orphaned data:** every child table uses `ON DELETE CASCADE`, and the DAOs also delete child rows inside the
  same transaction.

## Testing

`test.bat` runs the complete Iteration 1 + Iteration 2 suite with JUnit 5. There are no mocking frameworks: the
tests use hand-written stubs and observers. `StubDAOFactory` (a factory like `MySQLDAOFactory`) builds a real
`DALFacade` over in-memory stub DAOs, so the business rules are tested without a database (NFR-MT-04).

Every Iteration 2 use case (UC-05 to UC-08) is tested in **all three layers**:

| Layer | Test class (UC-05 as the example) | What it checks | Needs MySQL? |
|---|---|---|---|
| Business | `MultipleChoiceQuestionBOTest` | every business rule and validation message of the use case | no (stub DAOs) |
| Data access | `MultipleChoiceQuestionDALFacadeTest` | the Abstract Factory creates the use case's MySQL DAO; the DAL facade passes each call to its DAO | no (stub DAOs) |
| Data access | `MySQLMultipleChoiceQuestionDAOTest` | the MySQL DAO really saves, loads, updates, deletes and reorders questions with their child rows; Persian/Urdu text is kept; deleting a chapter deletes its questions | yes |
| Presentation | `MultipleChoiceUITest` | the screen: tick box saves the exercise type, buttons switch on/off, the list refreshes itself (Observer), only the chosen chapter's questions are shown, list line and delete confirmation texts | no (no window is opened) |

The MySQL DAO tests use a **separate database, `persian_app_test`** (`test.bat` passes `-DDB_NAME=persian_app_test`),
so the real `persian_app` data is never touched; each test creates its own chapter and deletes it afterwards.
When MySQL is not running these tests are **skipped, not failed** (`MySQLTestDatabase.connectOrSkip()`), so
`test.bat` still passes on any computer. Shared test helpers: `MySQLTestDatabase`, `SwingTestHelper`.

---

# Iteration 3 — learner workflow, Persian typing, evaluation

Iteration 3 keeps every class above and adds to it. No database change was needed: Persian-typing
questions use the existing `questions` and `question_answers` tables with `exercise_type = 'PERSIAN_TYPING'`.

## Use cases and owners

| Use case | Owner | Branch | Main classes |
|---|---|---|---|
| UC-09 Manage Persian-typing questions (administrator) | Muhammad Ahmed (24F-3080) | `uc-09-persian-typing` | `IPersianTypingQuestionBO`, `PersianTypingQuestionBO`, `IPersianTypingQuestionDAO`, `MySQLPersianTypingQuestionDAO`, `PersianTypingUI` |
| UC-10 Browse, select and read a chapter (learner) | Haroon Noor (24F-3084) | `uc-10-browse-read` | `ILearnerChapterBO`, `LearnerChapterBO`, `ChapterReadingDTO`, `ReadingSectionDTO`, `ChapterListUI`, `ChapterReaderUI` |
| UC-11 Attempt a chapter exercise (learner) | Wabil Rehman (24F-3117) | `uc-11-attempt-exercise` | `IExerciseAttemptBO`, `ExerciseAttemptBO`, `ExerciseAttempt` + states, `ExerciseEvaluator` + five `QuestionEvaluator`s, `BleuScorer`, `LevenshteinSimilarity`, `OverallScoreCalculator`, `ExerciseUI`, `ResponseEditorFactory` + editors |
| UC-12 View results and corrective feedback (learner) | Moiz Tariq (24F-3042) | `uc-12-results-feedback` | `IResultFeedbackBO`, `ResultFeedbackBO`, `ScoreFormatter`, `ResultFeedbackDTO`, `FeedbackRowDTO`, `ResultUI` |

**Shared contracts** (agreed first, SRS 12), in the common base: `ExerciseType.PERSIAN_TYPING`,
`PersianTypingQuestionDTO`, `ResponseDTO` (`ChoiceResponseDTO`, `MatchingResponseDTO`, `TextResponseDTO`),
`QuestionResultDTO`, `ExerciseResultDTO`, `FeedbackItemDTO`, `ResultStatus`, `SimilarityType`,
`ITextNormalizer` + `PersianTextNormalizer`, `ExerciseQuestionLoader`, and the learner shell
(`HomeUI`, `LearnerNavigator`, `LearnerUI`, `VerticalListPanel`, the new `UiStyle` theme).

## The learner's flow

```
HomeUI (choose role)
 ├── Administrator → tabs UC-01 … UC-09
 └── Learner → LearnerUI (implements LearnerNavigator)
        ChapterListUI ──open──► ChapterReaderUI ──start exercise──► ExerciseUI ──confirm──► ResultUI
            (UC-10)                 (UC-10)                          (UC-11)               (UC-12)
```

Each learner screen only calls `LearnerNavigator`; it never knows the other screens (low coupling, DIP).

## Design patterns added in Iteration 3 — and the real problem each one solves

| Pattern | Classes | Problem it solves |
|---|---|---|
| **Strategy** | `QuestionEvaluator` + `MultipleChoiceEvaluator`, `VocabularyMatchingEvaluator`, `SentenceCompletionEvaluator`, `TranslationEvaluator` (BLEU), `PersianTypingEvaluator` (Levenshtein); context `ExerciseEvaluator` | Five completely different scoring rules (SRS 6.2). Without it one class would need a growing `if/else` on the type; with it a sixth type is one new class (Open/Closed), and each rule is tested alone (NFR-MT-01). |
| **State** | `ExerciseAttempt` (context), `AttemptState`, `AnsweringState`, `ConfirmingSubmissionState`, `SubmittedState` | The SRS defines a "submission-confirmation state" (7.3): answers may change while answering, are frozen while confirming, cancel goes back (FR-EA-10), and nothing changes after submission (BR-15). Each state allows only its valid actions instead of status checks in every method. |
| **Factory** | `ResponseEditorFactory` → `ChoiceResponseEditor`, `MatchingResponseEditor`, `TextResponseEditor` | The exercise screen shows any mix of five question types; the factory builds the right answer area per type, so `ExerciseUI` never changes when a type is added. |
| Template Method (idea, reused) | `PersianTypingUI extends QuestionListUI`, `PersianTypingQuestionBO extends QuestionBO`, `MySQLPersianTypingQuestionDAO extends AbstractMySQLQuestionDAO` | UC-09 reuses every shared rule and screen of Iteration 2 and adds only its own parts. |
| Facade, Abstract Factory, Singleton, Observer, DAO/DTO, Dependency Injection (reused) | `BusinessFacade` now also implements `IPersianTypingQuestionBO`, `ILearnerChapterBO`, `IExerciseAttemptBO`, `IResultFeedbackBO`; `IDAOFactory.createPersianTypingQuestionDAO()` | Same reasons as in Iterations 1 and 2. |

## SOLID in Iteration 3

| Principle | Where |
|---|---|
| S | `BleuScorer`, `LevenshteinSimilarity`, `OverallScoreCalculator`, `ScoreFormatter`, `PersianTextNormalizer` each do one calculation; `ResultFeedbackBO` prepares display data, `ResultUI` only lays it out |
| O | new question type = new `QuestionEvaluator` + new `ResponseEditor` + one registration line; nothing else changes |
| L | every `QuestionEvaluator` and every `ResponseEditor` is used through its interface only; every `AttemptState` can replace another |
| I | each learner screen gets one small interface: `ILearnerChapterBO`, `IExerciseAttemptBO`, `IResultFeedbackBO`; `SubmissionPrompt` and `LearnerNavigator` are tiny |
| D | `ExerciseAttemptBO` receives its `ExerciseEvaluator`, the evaluators receive `ITextNormalizer`; screens receive `SubmissionPrompt` and `LearnerNavigator`, so tests inject stubs |

## Scoring (SRS 6)

* **Normalization** (`PersianTextNormalizer`): NFKC → remove diacritics and tatweel → Arabic ي/ى/ك to Persian ی/ک, Arabic-Indic digits to Persian digits → every space (also ZWNJ) becomes one space, trimmed → punctuation ignored → Latin case ignored. Never translates or corrects spelling.
* **Multiple choice:** 100 if the chosen option is the correct one, else 0.
* **Matching:** correct pairs / configured pairs × 100; a right item used twice counts nothing.
* **Sentence completion:** 100 if the normalized answer equals any normalized accepted answer, else 0.
* **Translation:** BLEU with N = min(4, words), add-one smoothed precisions, brevity penalty; best over accepted translations × 100; labelled "Textual similarity (BLEU)".
* **Persian typing:** max(0, 1 − distance / longer length); best over accepted answers × 100; labelled "Character similarity (Levenshtein)".
* **Unanswered:** always 0 and shown as "Not answered". **Overall:** plain mean of the unrounded question scores; displayed with one rule (half-up to one decimal, `ScoreFormatter`).

## UI/UX principles applied

* One **dark theme** for the whole application, administrator and learner screens alike (`UiStyle.installTheme()`, Java's built-in Nimbus look with a dark palette and a blue accent, no extra library): one colour palette, one font family that shows Persian and Urdu, the same buttons, cards and headers everywhere (consistency). Text colours were chosen for strong contrast on the dark background.
* A start screen with the two roles of the SRS; a top bar that always shows the current role and a Home button (navigation, orientation).
* Learner screens follow the real order of work (list → read → practise → result), with one primary button per screen.
* Right-to-left reading text in a large reading font; long text wraps to the window width (responsive layout, readability).
* Visible state: "Question 3 of 8 · Answered 5 of 8", a progress bar and a numbered question strip that marks answered questions (NFR-US-05).
* Errors and empty states explain what happened and what to do ("No chapters are available yet…"); confirmations name exactly what will happen ("Submit anyway" / "Return to exercise").
* Status is never colour alone: every badge also has words (accessibility); buttons and inputs have accessible names; everything is reachable with the keyboard.

## Testing in Iteration 3

All tests from Iterations 1, 2 and 3 run with `test.bat`. New test classes: `PersianTextNormalizerTest`,
`ExerciseQuestionLoaderTest` (common); `PersianTypingQuestionBOTest`, `PersianTypingQuestionDALFacadeTest`,
`MySQLPersianTypingQuestionDAOTest`, `PersianTypingUITest` (UC-09); `LearnerChapterBOTest`,
`ChapterReadingUITest` (UC-10); `BleuScorerTest`, `LevenshteinSimilarityTest`, `QuestionEvaluatorTest`,
`ExerciseEvaluatorTest`, `ExerciseAttemptBOTest`, `ExerciseUITest` (UC-11); `ResultFeedbackBOTest`,
`ScoreFormatterTest`, `ResultUITest` (UC-12). Custom stubs only (`StubDAOFactory`, `RecordingNavigator`, a stub
`SubmissionPrompt`) — no Mockito.
