# Ticket 01: Core Domain Model, Polymorphic Question Hierarchy & Custom Exceptions

- **Status**: `ready-for-agent`
- **Triage Label**: `domain-core`
- **Blocked by**: `Phase 0`

## Allowed Files
- `src/main/java/com/agrelius/placementeval/domain/**`
- `src/test/java/com/agrelius/placementeval/domain/**`

## Java Rubric Coverage
- **Unit 1**: Primitives, type casting, 1D arrays, classes/objects, constructors, `this`, explicit `QuestionNavigationStack` (array/list-backed Stack), overloaded constructors & `score()` methods, `final` invariants.
- **Unit 2**: Single/multilevel/hierarchical inheritance (`AssessmentQuestion` -> `ObjectiveQuestion` -> 3 subclasses; `RubricQuestion` -> 4 subclasses), `super`, overriding, dynamic method dispatch, abstract classes, `WeightedGradable` interface with `default`, `static`, and `private` methods.
- **Unit 3**: Custom checked & unchecked exceptions (`AssessmentTimeExpiredException`, `DatabaseConnectionException`, `InvalidRubricWeightException`, `PortfolioValidationException`, `DuplicateAttemptException`) and `StringNormalizer` (`charAt`, `getChars`, `compareTo`, `equalsIgnoreCase`, `substring`, `StringBuilder`).
- **Unit 4**: Rich enums (`QuestionType`, `TopicDomain`, `DifficultyTier`, `ReadinessBand`, `TimerUrgencyState`, `ProjectType`, `UserRole`) with fields, constructors, and methods.
- **Unit 5**: Generic `Result<T, E>`, `Pair<K, V>`, `RankedBucket<T extends Comparable<T>>`.

## Acceptance Criteria
1. Implement `AssessmentQuestion` abstract base class and all 7 concrete subclasses: `MultipleChoiceQuestion`, `TrueFalseQuestion`, `FillInBlankQuestion`, `LikertAgreementQuestion`, `PersonalityTraitQuestion`, `BehavioralScenarioQuestion`, and `TechStackCaseQuestion`.
2. Implement `WeightedGradable` interface containing `default`, `static`, and `private` methods, plus `final` guard methods preventing invalid negative/zero weights (`InvalidRubricWeightException`).
3. Implement `QuestionNavigationStack` supporting `push`, `pop`, `peek`, `isEmpty`, `size`, and safe underflow handling.
4. Implement `StringNormalizer` and `ProofUrlValidator` using character-level String APIs (`charAt`, `getChars`, `compareTo`, `equalsIgnoreCase`, `substring`, `StringBuilder`) for Fill-in-the-Blank fuzzy grading and repository/demo URL validation.
5. Implement all 5 custom exception classes and core domain records/entities (`UserProfile`, `QuestionOption`, `AssessmentBlueprint`, `Attempt`, `AttemptResponse`, `TopicMetric`, `PortfolioArtifact`, `Company`, `CompanyRole`, `RoleTopicCutoff`).
6. Zero imports from `javafx.*` or `java.sql.*` in `domain`.

## Verification Command
```powershell
.\gradlew.bat test --tests "com.agrelius.placementeval.domain.*"
```
