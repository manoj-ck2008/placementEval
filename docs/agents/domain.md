# Domain Modeling Rules

1. **Single Source of Truth**: `CONTEXT.md` is the canonical ubiquitous language for Meridian Placement Eval. Every public class, method, table, column, and UI label must match `CONTEXT.md` terminology and avoid the listed `_Avoid_` synonyms.
2. **Pure Domain Layer**: Classes under `com.agrelius.placementeval.domain` and `com.agrelius.placementeval.scoring` must have zero JavaFX (`javafx.*`) and zero JDBC (`java.sql.*`) imports. They run purely in memory for fast unit testing.
3. **Immutable Value Outputs**: Reports and computed summaries (such as `PlacementReadinessReport`, `TopicMetric`, and `CompanyMatch`) should be immutable or `final` domain objects so UI and IO layers cannot mutate graded results.
4. **No Em-Dashes**: Never use em-dashes in domain labels, exception messages, or documentation.
