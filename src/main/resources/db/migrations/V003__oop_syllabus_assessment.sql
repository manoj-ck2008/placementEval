-- Meridian Placement Eval - Object-Oriented Programming (26CS3PCOOP) Syllabus Assessment (V003)
-- Aligned with BMSCE Semester 3 OOP Java Theory (26CS3PCOOP) & Lab (26CS3PLOPL) Units 1 to 5
-- Compatible with Supabase PostgreSQL 15+ and H2 MODE=PostgreSQL

-- 1. QUESTIONS (25 OOP syllabus-aligned items: 5 per Unit across Units 1 to 5)

-- Unit 1: Java Basics, Primitive Types, Casting, Classes, Objects, Constructors, this, static, final, Overloading
INSERT INTO questions (id, question_type, topic_domain, tech_stack, difficulty_tier, base_weight, negative_penalty, prompt, accepted_answer, explanation, active) VALUES
('20000000-0000-4000-8000-000000000101', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'EASY', 3.00, 0.75, 'Why does Java achieve platform independence ("Write Once, Run Anywhere") across operating systems?', NULL, 'javac compiles Java source into intermediate bytecode (.class), which each target platform executes via its own JVM.', TRUE),
('20000000-0000-4000-8000-000000000102', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'MEDIUM', 4.00, 1.00, 'In the Book class lab (members bookId, title, author, price), which member tracks the total number of Book objects created across all instances?', NULL, 'A static field belongs to the class rather than individual objects and is shared across every Book instance.', TRUE),
('20000000-0000-4000-8000-000000000103', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'EASY', 2.00, 0.50, 'Two methods in the same class with the same name and parameter types can be overloaded solely by changing their return types.', NULL, 'False. Method overloading requires a distinct parameter list (number, type, or order of parameters); return type alone is a compile-time error.', TRUE),
('20000000-0000-4000-8000-000000000104', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'EASY', 3.00, 0.00, 'Which Java keyword inside a constructor or instance method refers to the current invoking object and resolves parameter-field shadowing?', 'this', 'The this keyword disambiguates instance fields from local parameters and supports constructor chaining via this(...).', TRUE),
('20000000-0000-4000-8000-000000000105', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 1: Classes & Java Basics', 'MEDIUM', 4.00, 0.00, 'OOP Case: A method void updateBalance(Account acc) modifies acc.balance inside its body, and then reassigns acc = new Account(...). What happens to the caller''s Account reference?', NULL, 'Java passes object references by value: mutating fields on the passed reference updates the caller''s object, while reassigning the local parameter does not rebind the caller''s variable.', TRUE),

-- Unit 2: Inheritance, super, Method Overriding, Dynamic Method Dispatch, Abstract Classes, final, Packages & Interfaces
('20000000-0000-4000-8000-000000000106', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'MEDIUM', 4.00, 1.00, 'Given an abstract class EnergySource with abstract double calculateEfficiency(), when an EnergySource ref holds a new SolarEnergy(...) instance and calls ref.calculateEfficiency(), which mechanism selects SolarEnergy''s implementation?', NULL, 'Dynamic method dispatch resolves overridden instance methods at runtime based on the actual object type rather than the reference type.', TRUE),
('20000000-0000-4000-8000-000000000107', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'MEDIUM', 4.00, 1.00, 'Which statement about Java interface method types (Java 8 and Java 9+) is accurate?', NULL, 'Interfaces support abstract, default, static, and private helper methods; private methods share reusable logic between default/static methods without exposing them to implementers.', TRUE),
('20000000-0000-4000-8000-000000000108', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'EASY', 2.00, 0.50, 'Declaring a class as final prevents other classes from inheriting from it, whereas declaring a method as final prevents subclasses from overriding it.', NULL, 'True. final on a class blocks inheritance (like String), and final on a method prevents subclass overriding.', TRUE),
('20000000-0000-4000-8000-000000000109', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'EASY', 3.00, 0.00, 'Which keyword must appear as the first statement of a subclass constructor when explicitly invoking a parameterized superclass constructor?', 'super', 'super(...) invokes the immediate parent class constructor and must be the first statement in the subclass constructor.', TRUE),
('20000000-0000-4000-8000-000000000110', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 2: Inheritance & Interfaces', 'HARD', 4.50, 0.00, 'Package Design Case: Package transaction defines class Account and package reports needs to read Account''s balance and call deposit() across packages without exposing internal audit fields to arbitrary classes. Which access design fits best?', NULL, 'Make class Account and its deposit/getBalance methods public, keep internal fields private, and import transaction.Account in package reports.', TRUE),

-- Unit 3: Exception Handling & String Handling
('20000000-0000-4000-8000-000000000111', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'MEDIUM', 4.00, 1.00, 'In a Railway Reservation try-catch-finally block, when ordering multiple catch clauses for SeatAlreadyBookedException (a custom Exception) and Exception, what rule does the Java compiler enforce?', NULL, 'More specific exception subclasses (SeatAlreadyBookedException) must precede general superclasses (Exception); otherwise the compiler rejects unreachable catch blocks.', TRUE),
('20000000-0000-4000-8000-000000000112', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'MEDIUM', 4.00, 1.00, 'In the institution email verification lab, a student enters "  AARAV@BMSCE.AC.IN  ". Which String method sequence normalizes whitespace and verifies the domain ignoring case?', NULL, 'trim() strips leading/trailing spaces, toLowerCase() normalizes case, and endsWith("bmsce.ac.in") or equalsIgnoreCase() validates the domain.', TRUE),
('20000000-0000-4000-8000-000000000113', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'MEDIUM', 3.00, 0.75, 'Calling s.replace("bmsce.ac.in", "cse.bmsce.ac.in") mutates the existing String object in place without creating a new String instance.', NULL, 'False. java.lang.String is immutable; replace(), toLowerCase(), and trim() always return a new String without modifying the original reference.', TRUE),
('20000000-0000-4000-8000-000000000114', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'EASY', 3.00, 0.00, 'Which exception handling block executes reliably whether an exception is thrown or caught (except on JVM exit), making it ideal for closing resources or printing transaction completion status?', 'finally', 'The finally block runs after try and any matching catch clause completes, guaranteeing cleanup or status logging.', TRUE),
('20000000-0000-4000-8000-000000000115', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 3: Exceptions & Strings', 'MEDIUM', 4.00, 0.00, 'Exception Design Case: You are writing a checked custom exception SeatAlreadyBookedException thrown by reserveSeat(int seatNo). Which declaration pair is required?', NULL, 'Extend Exception (not RuntimeException) for checked enforcement, declare throws SeatAlreadyBookedException on reserveSeat(), and throw new SeatAlreadyBookedException(...) on conflict.', TRUE),

-- Unit 4: Multithreaded Programming, Input/Output Streams, Enumerations, Type Wrappers & Autoboxing
('20000000-0000-4000-8000-000000000116', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'MEDIUM', 4.00, 1.00, 'In the BusReservation multithreading lab, two customer threads read availableSeats == 1 simultaneously and both book the last seat. How does adding synchronized to bookSeat() resolve this race condition?', NULL, 'synchronized acquires the object''s intrinsic monitor lock so only one thread executes the check-then-act critical section at a time.', TRUE),
('20000000-0000-4000-8000-000000000117', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'MEDIUM', 4.00, 1.00, 'Why is wrapping a FileInputStream inside a BufferedInputStream significantly faster for reading large binary files?', NULL, 'BufferedInputStream reads large chunks into an internal byte buffer in memory, reducing expensive OS native read system calls per byte.', TRUE),
('20000000-0000-4000-8000-000000000118', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'MEDIUM', 3.00, 0.75, 'For two Integer wrapper objects Integer a = 200; Integer b = 200; created via autoboxing, (a == b) is guaranteed to evaluate to true in Java.', NULL, 'False. The Integer cache only guarantees cached identity for values in [-128, 127]; outside that range == compares object references, so equals() must be used.', TRUE),
('20000000-0000-4000-8000-000000000119', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'EASY', 3.00, 0.00, 'Which Thread instance method returns true while a spawned thread has been started and has not yet terminated?', 'isAlive', 'Thread.isAlive() checks whether a thread is currently active before termination, complementing join().', TRUE),
('20000000-0000-4000-8000-000000000120', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 4: Threads, I/O & Enums', 'EASY', 3.50, 0.00, 'Result System Case: Given enum Result { PASS, FAIL, ABSENT } and Integer marks stored via autoboxing, what happens if marks is null when evaluating if (marks >= 40)?', NULL, 'Unboxing a null Integer inside a relational expression throws NullPointerException at runtime, so a null check must guard unboxing.', TRUE),

-- Unit 5: Generics & Collections Framework
('20000000-0000-4000-8000-000000000121', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'MEDIUM', 4.00, 1.00, 'In the Hospital Patient Record lab class PatientRecord<T1, T2>, what is the primary advantage of parameterized types over storing raw Object fields?', NULL, 'Generics enforce compile-time type safety and eliminate error-prone explicit downcasts when retrieving patientID and doctorAssigned.', TRUE),
('20000000-0000-4000-8000-000000000122', 'MULTIPLE_CHOICE', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'MEDIUM', 4.00, 1.00, 'When building a College Placement Registration System storing Student objects, how do ArrayList, HashSet, TreeSet, and HashMap compare?', NULL, 'ArrayList preserves insertion order and duplicates; HashSet enforces uniqueness without ordering; TreeSet sorts unique elements; HashMap maps unique USN keys to Student values in O(1) expected time.', TRUE),
('20000000-0000-4000-8000-000000000123', 'TRUE_FALSE', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'MEDIUM', 3.00, 0.75, 'Calling list.remove(element) directly inside a for-each loop over an ArrayList is safe and never throws ConcurrentModificationException.', NULL, 'False. Mutating an ArrayList structurally during for-each iteration triggers ConcurrentModificationException; use Iterator.remove() instead.', TRUE),
('20000000-0000-4000-8000-000000000124', 'FILL_IN_BLANK', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'EASY', 3.00, 0.00, 'Which Java collection class implements both List and Deque using a doubly-linked structure, making addFirst/addLast and positional bus-stop insertions efficient without array shifting?', 'LinkedList', 'LinkedList implements List and Deque with doubly-linked nodes, supporting O(1) head/tail operations and safe positional updates.', TRUE),
('20000000-0000-4000-8000-000000000125', 'TECH_STACK_CASE', 'CORE_JAVA', 'Unit 5: Generics & Collections', 'HARD', 4.50, 0.00, 'Collections Case: In the College Placement Registration System, you need O(1) lookup of Student by USN plus sorted alphabetical iteration by USN for printed reports. Which combination satisfies both cleanly?', NULL, 'Maintain a HashMap<String, Student> for O(1) USN lookups or a TreeMap<String, Student> when sorted USN key traversal via Iterator is required without extra sorting.', TRUE)
ON CONFLICT DO NOTHING;

-- 2. QUESTION OPTIONS (for MULTIPLE_CHOICE, TRUE_FALSE, and TECH_STACK_CASE items)
INSERT INTO question_options (id, question_id, option_label, option_text, option_weight, trait_axis, is_optimal, display_order) VALUES
-- Q101
('30000000-0000-4000-8000-000000000201', '20000000-0000-4000-8000-000000000101', 'A', 'javac compiles source directly into native OS machine code', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000202', '20000000-0000-4000-8000-000000000101', 'B', 'javac produces platform-neutral bytecode executed by each OS''s JVM', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000203', '20000000-0000-4000-8000-000000000101', 'C', 'Java embeds a C compiler inside every .java file', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000204', '20000000-0000-4000-8000-000000000101', 'D', 'The JVM skips verification and executes raw text lines', 0.0000, NULL, FALSE, 4),
-- Q102
('30000000-0000-4000-8000-000000000205', '20000000-0000-4000-8000-000000000102', 'A', 'A local variable inside the constructor', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000206', '20000000-0000-4000-8000-000000000102', 'B', 'A static class variable incremented inside constructors', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000207', '20000000-0000-4000-8000-000000000102', 'C', 'A final instance variable without initialization', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000208', '20000000-0000-4000-8000-000000000102', 'D', 'A transient parameter passed to main(String[] args)', 0.0000, NULL, FALSE, 4),
-- Q103
('30000000-0000-4000-8000-000000000209', '20000000-0000-4000-8000-000000000103', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000210', '20000000-0000-4000-8000-000000000103', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
-- Q105
('30000000-0000-4000-8000-000000000211', '20000000-0000-4000-8000-000000000105', 'A', 'The caller sees the updated balance AND the newly reassigned Account object', 0.2500, 'ANALYTICAL_RIGOR', FALSE, 1),
('30000000-0000-4000-8000-000000000212', '20000000-0000-4000-8000-000000000105', 'B', 'The caller sees the mutated balance on the original object, while the parameter reassignment stays local', 1.0000, 'ANALYTICAL_RIGOR', TRUE, 2),
('30000000-0000-4000-8000-000000000213', '20000000-0000-4000-8000-000000000105', 'C', 'Neither mutation nor reassignment affects the caller', 0.1500, 'ANALYTICAL_RIGOR', FALSE, 3),
('30000000-0000-4000-8000-000000000214', '20000000-0000-4000-8000-000000000105', 'D', 'Java throws ClassCastException when reassigning object parameters', 0.0000, 'ANALYTICAL_RIGOR', FALSE, 4),
-- Q106
('30000000-0000-4000-8000-000000000215', '20000000-0000-4000-8000-000000000106', 'A', 'Static binding at compile time based on EnergySource reference type', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000216', '20000000-0000-4000-8000-000000000106', 'B', 'Dynamic method dispatch resolving overridden methods at runtime', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000217', '20000000-0000-4000-8000-000000000106', 'C', 'Method overloading across sibling subclasses', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000218', '20000000-0000-4000-8000-000000000106', 'D', 'Implicit constructor upcasting by the garbage collector', 0.0000, NULL, FALSE, 4),
-- Q107
('30000000-0000-4000-8000-000000000219', '20000000-0000-4000-8000-000000000107', 'A', 'Interfaces cannot contain any method bodies in modern Java', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000220', '20000000-0000-4000-8000-000000000107', 'B', 'Interfaces can define abstract, default, static, and private helper methods', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000221', '20000000-0000-4000-8000-000000000107', 'C', 'Static interface methods are automatically inherited and overridden via implementing objects', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000222', '20000000-0000-4000-8000-000000000107', 'D', 'Interface fields are mutable instance variables by default', 0.0000, NULL, FALSE, 4),
-- Q108
('30000000-0000-4000-8000-000000000223', '20000000-0000-4000-8000-000000000108', 'TRUE', 'True', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000224', '20000000-0000-4000-8000-000000000108', 'FALSE', 'False', 0.0000, NULL, FALSE, 2),
-- Q110
('30000000-0000-4000-8000-000000000225', '20000000-0000-4000-8000-000000000110', 'A', 'Leave Account package-private and duplicate it inside reports', 0.1500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000226', '20000000-0000-4000-8000-000000000110', 'B', 'Make Account and its deposit/getBalance methods public while keeping internal state private, and import transaction.Account', 1.0000, 'SYSTEMS_THINKING', TRUE, 2),
('30000000-0000-4000-8000-000000000227', '20000000-0000-4000-8000-000000000110', 'C', 'Mark every field inside Account as public static', 0.1000, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000228', '20000000-0000-4000-8000-000000000110', 'D', 'Merge transaction and reports into the unnamed default package', 0.2500, 'SYSTEMS_THINKING', FALSE, 4),
-- Q111
('30000000-0000-4000-8000-000000000229', '20000000-0000-4000-8000-000000000111', 'A', 'catch (Exception e) must appear before catch (SeatAlreadyBookedException e)', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000230', '20000000-0000-4000-8000-000000000111', 'B', 'catch (SeatAlreadyBookedException e) must appear before catch (Exception e)', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000231', '20000000-0000-4000-8000-000000000111', 'C', 'Both catch blocks can appear in any order at runtime', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000232', '20000000-0000-4000-8000-000000000111', 'D', 'Custom exceptions require omitting the try block', 0.0000, NULL, FALSE, 4),
-- Q112
('30000000-0000-4000-8000-000000000233', '20000000-0000-4000-8000-000000000112', 'A', 'email.trim().toLowerCase().endsWith("bmsce.ac.in")', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000234', '20000000-0000-4000-8000-000000000112', 'B', 'email.length() == 11', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000235', '20000000-0000-4000-8000-000000000112', 'C', 'email.charAt(0) == ''@''', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000236', '20000000-0000-4000-8000-000000000112', 'D', 'email.substring(0, 5).equals("bmsce")', 0.0000, NULL, FALSE, 4),
-- Q113
('30000000-0000-4000-8000-000000000237', '20000000-0000-4000-8000-000000000113', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000238', '20000000-0000-4000-8000-000000000113', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
-- Q115
('30000000-0000-4000-8000-000000000239', '20000000-0000-4000-8000-000000000115', 'A', 'Extend Exception, declare throws SeatAlreadyBookedException on reserveSeat, and throw new SeatAlreadyBookedException(...)', 1.0000, 'SYSTEMS_THINKING', TRUE, 1),
('30000000-0000-4000-8000-000000000240', '20000000-0000-4000-8000-000000000115', 'B', 'Extend Error and suppress all exceptions inside an empty catch block', 0.0500, 'SYSTEMS_THINKING', FALSE, 2),
('30000000-0000-4000-8000-000000000241', '20000000-0000-4000-8000-000000000115', 'C', 'Extend Throwable without any constructor or throws signature', 0.2500, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000242', '20000000-0000-4000-8000-000000000115', 'D', 'Return boolean false instead of throwing an exception', 0.2000, 'SYSTEMS_THINKING', FALSE, 4),
-- Q116
('30000000-0000-4000-8000-000000000243', '20000000-0000-4000-8000-000000000116', 'A', 'It pauses the JVM garbage collector until all threads finish', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000244', '20000000-0000-4000-8000-000000000116', 'B', 'It enforces mutual exclusion via the object''s monitor lock so one thread books at a time', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000245', '20000000-0000-4000-8000-000000000116', 'C', 'It forces threads to run sequentially without start()', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000246', '20000000-0000-4000-8000-000000000116', 'D', 'It duplicates the BusReservation instance per thread automatically', 0.0000, NULL, FALSE, 4),
-- Q117
('30000000-0000-4000-8000-000000000247', '20000000-0000-4000-8000-000000000117', 'A', 'It bypasses the OS file system entirely', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000248', '20000000-0000-4000-8000-000000000117', 'B', 'It buffers chunks in memory to minimize native OS read syscalls', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000249', '20000000-0000-4000-8000-000000000117', 'C', 'It automatically compresses bytes using gzip', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000250', '20000000-0000-4000-8000-000000000117', 'D', 'It converts binary bytes into UTF-16 characters', 0.0000, NULL, FALSE, 4),
-- Q118
('30000000-0000-4000-8000-000000000251', '20000000-0000-4000-8000-000000000118', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000252', '20000000-0000-4000-8000-000000000118', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
-- Q120
('30000000-0000-4000-8000-000000000253', '20000000-0000-4000-8000-000000000120', 'A', 'It auto-converts null to 0 and assigns Result.FAIL', 0.1000, 'ANALYTICAL_RIGOR', FALSE, 1),
('30000000-0000-4000-8000-000000000254', '20000000-0000-4000-8000-000000000120', 'B', 'Unboxing null throws NullPointerException at runtime unless guarded before comparison', 1.0000, 'ANALYTICAL_RIGOR', TRUE, 2),
('30000000-0000-4000-8000-000000000255', '20000000-0000-4000-8000-000000000120', 'C', 'It evaluates to Result.ABSENT automatically', 0.1500, 'ANALYTICAL_RIGOR', FALSE, 3),
('30000000-0000-4000-8000-000000000256', '20000000-0000-4000-8000-000000000120', 'D', 'The Java compiler rejects comparing Integer with int literals', 0.0500, 'ANALYTICAL_RIGOR', FALSE, 4),
-- Q121
('30000000-0000-4000-8000-000000000257', '20000000-0000-4000-8000-000000000121', 'A', 'Compile-time type checking without unsafe explicit downcasts', 1.0000, NULL, TRUE, 1),
('30000000-0000-4000-8000-000000000258', '20000000-0000-4000-8000-000000000121', 'B', 'Automatic persistence of generic fields to SQL tables', 0.0000, NULL, FALSE, 2),
('30000000-0000-4000-8000-000000000259', '20000000-0000-4000-8000-000000000121', 'C', 'Allowing primitive int as a direct generic type argument <int>', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000260', '20000000-0000-4000-8000-000000000121', 'D', 'Skipping object allocation entirely at runtime', 0.0000, NULL, FALSE, 4),
-- Q122
('30000000-0000-4000-8000-000000000261', '20000000-0000-4000-8000-000000000122', 'A', 'HashSet maintains sorted order while ArrayList rejects duplicates', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000262', '20000000-0000-4000-8000-000000000122', 'B', 'ArrayList keeps indexed order/duplicates, TreeSet sorts unique elements, and HashMap provides O(1) key lookup', 1.0000, NULL, TRUE, 2),
('30000000-0000-4000-8000-000000000263', '20000000-0000-4000-8000-000000000122', 'C', 'HashMap allows duplicate keys and sorts values automatically', 0.0000, NULL, FALSE, 3),
('30000000-0000-4000-8000-000000000264', '20000000-0000-4000-8000-000000000122', 'D', 'TreeSet allows null keys and duplicates in insertion order', 0.0000, NULL, FALSE, 4),
-- Q123
('30000000-0000-4000-8000-000000000265', '20000000-0000-4000-8000-000000000123', 'TRUE', 'True', 0.0000, NULL, FALSE, 1),
('30000000-0000-4000-8000-000000000266', '20000000-0000-4000-8000-000000000123', 'FALSE', 'False', 1.0000, NULL, TRUE, 2),
-- Q125
('30000000-0000-4000-8000-000000000267', '20000000-0000-4000-8000-000000000125', 'A', 'Store all Students in a LinkedList and linear-scan by USN on every lookup', 0.2500, 'SYSTEMS_THINKING', FALSE, 1),
('30000000-0000-4000-8000-000000000268', '20000000-0000-4000-8000-000000000125', 'B', 'Use HashMap<String, Student> for O(1) USN lookup or TreeMap<String, Student> for sorted USN traversal via Iterator', 1.0000, 'SYSTEMS_THINKING', TRUE, 2),
('30000000-0000-4000-8000-000000000269', '20000000-0000-4000-8000-000000000125', 'C', 'Store Student objects inside a raw Object[] array resized manually', 0.1500, 'SYSTEMS_THINKING', FALSE, 3),
('30000000-0000-4000-8000-000000000270', '20000000-0000-4000-8000-000000000125', 'D', 'Use a HashSet<String> of names without Student references', 0.0500, 'SYSTEMS_THINKING', FALSE, 4)
ON CONFLICT DO NOTHING;

-- 3. ASSESSMENT BLUEPRINT (26CS3PCOOP Object-Oriented Programming Mastery)
INSERT INTO assessment_blueprints (id, title, description, duration_seconds, test_weight_pct, portfolio_weight_pct, passing_pri, published) VALUES
('40000000-0000-4000-8000-000000000003', 'Java OOP Mastery Assessment (26CS3PCOOP)', '25-item syllabus-aligned evaluation covering Units 1 to 5: Classes & Basics, Inheritance & Interfaces, Exceptions & Strings, Threads/I-O/Enums, and Generics & Collections.', 1800, 70.00, 30.00, 65.00, TRUE)
ON CONFLICT DO NOTHING;

-- 4. BLUEPRINT QUESTION MAPPINGS (25 questions in Unit 1 -> Unit 5 order)
INSERT INTO blueprint_questions (blueprint_id, question_id, display_order) VALUES
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000101', 1),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000102', 2),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000103', 3),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000104', 4),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000105', 5),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000106', 6),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000107', 7),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000108', 8),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000109', 9),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000110', 10),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000111', 11),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000112', 12),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000113', 13),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000114', 14),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000115', 15),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000116', 16),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000117', 17),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000118', 18),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000119', 19),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000120', 20),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000121', 21),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000122', 22),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000123', 23),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000124', 24),
('40000000-0000-4000-8000-000000000003', '20000000-0000-4000-8000-000000000125', 25)
ON CONFLICT DO NOTHING;
