# STYLE.md: how I write Java

This guide is for Claude (and anyone else) writing Java code for me. It describes how I actually
write code, so new code looks like mine. The examples come from my Isolation bot
(`eq504-lab2-log200`), but the rules are meant for any Java project.

**How this was gathered (2026-11-27):** from the code I wrote myself in `app/src/main/java`
(about 1 260 lines) and its 49 commits. Some code was left out because I didn't write it: the
course starter code (`GameConnection`, the protocol half of `Client`), code written by assistants
(`Perf`, `MoveGenerator.getDestroyCoordinates`) and the tests, most of which assistants wrote.
Section 11 lists habits found in my code that should **not** be copied.

**Design patterns added (2026-12-01):** section 5 follows the catalog at
<https://refactoring.guru/design-patterns> (22 patterns, with the pattern names it uses). Its
examples come from my team project `log121-labo5`, a JavaFX image viewer. That project uses Command,
Memento, Observer, Strategy and Singleton. It was written by three people, so section 5 keeps only
the structure, not every detail.

**How to reuse it:**

- One project: copy this file to the project root and add the line `@STYLE.md` to its `CLAUDE.md`.
- Every project: save it as `~/.claude/STYLE.md` and add `@~/.claude/STYLE.md` to
  `~/.claude/CLAUDE.md`.

If this file and a project's own rules disagree, the project wins.

---

## 1. Formatting

- 4 spaces, no tabs.
- The opening brace goes at the end of the line. That's 186 of the 194 opening braces in my code.
- A one-statement guard (`return`, `break` or `throw`) may skip the braces. The statement goes on
  the next line. If there's more than one statement, use braces.

  ```java
  if (beta <= alpha)
      break;
  ```

- A long argument list puts one argument per line, with an extra indent:

  ```java
  int score = alphaBeta(
                  nextBoard,
                  player,
                  Board.opponent(player),
                  alpha,
                  beta);
  ```

- A long boolean expression breaks **before** the operator, so the operators line up on the left:

  ```java
  return x < board.getColumn()
          && y < board.getRow()
          && x >= 0
          && y >= 0;
  ```

- Blank lines split a method into its steps. `Board.play` has one block each for start, end and
  destroy, then one for the bookkeeping.
- Imports name one class each. Project imports come first, then a blank line, then `java.*`.
- Lines stay under about 120 columns.

## 2. Naming

| What | Style | Examples |
|---|---|---|
| Packages | PascalCase, one per area of the program | `org.example.Game`, `org.example.Bot`, `org.example.Evaluation` |
| Classes | nouns from the problem | `Board`, `Move`, `Coordinate`, `Engine`, `MoveGenerator` |
| Yes/no questions | `isX`, or `checkX` when it computes a result | `isEmpty`, `isInside`, `isLandLocked`, `checkWin` |
| Parsing | `static fromX` | `Move.fromString`, `GameCodes.fromInteger` |
| Accessors | `getX` / `setX` | `getCurrent`, `setEvaluator` |
| Constants | `UPPER_SNAKE`, `public static final` | `MAX_DEPTH`, `DIRECTIONS`, `WIN`, `LOST` |
| Locals | full words, camelCase | `startX`, `opponentY`, `legalMoves`, `bestScore`, `cachedDepth` |

- On a grid, `x` is the column and `y` is the row. Paired values are named `startX` / `startY`.
- About packages: the Java convention is lowercase (`org.example.game`). PascalCase works, but a
  package can then share its name with a class, like `org.example.Evaluation.Evaluation`. Whichever
  you pick, use it everywhere in the project.

## 3. Class layout

In this order:

1. **A class Javadoc whose first line says what the class is responsible for.** If it doesn't
   fit on one line, the class probably does too much.

   ```java
   /**
    * Responsibility: evaluate and return the next best move.
    */
   public class Engine {
   ```

2. **Fields**, `private`. A trivial getter or setter goes on one line, right next to its field:

   ```java
   private GameCodes current = GameCodes.RED_PAWN;
   public GameCodes getCurrent() { return current; }
   public void setCurrent(GameCodes current) { this.current = current; }
   ```

3. **Constructors.** One overload calls another with `this(...)`, as in
   `ByteBoard(int[][])` → `this(col, row)`.
4. **Methods** that do the work.
5. **Overrides** at the bottom: `clone`, `toString`, `equals`.

Use `this.` for fields in constructors and setters (`this.player = player;`).

## 4. Design habits

- **Small classes that model the problem:** a value class for a square (`Coordinate`, all fields
  `final`), a class for an action (`Move`) and a class for the state (`Board`). `Board` changes
  through `play(move)` and changes back with `undo(move)`.
- **Rules that need no state of their own go in a static class.** Every method is
  `public static`, and the state comes in as the first parameter:
  `MoveGenerator.getLegalMoves(Board board, GameCodes player)`.
- **Small static helpers live on the class they're about:** `Board.opponent(player)`.
- **Convenience overloads call the real method:** `isEmpty(Coordinate c)` returns
  `isEmpty(c.getX(), c.getY())`.
- **Copying uses a copy constructor plus `clone()`**, not `super.clone()`:

  ```java
  private Board(Board instance) { ... copy every field ... }

  @Override
  public Board clone() {
      return new Board(this);
  }
  ```

- **Variations come from a base class with subclasses** (the strategy pattern). The base class
  does the shared part. A subclass calls `super` first and returns early if that settles it:

  ```java
  int eval = super.calculate(board, player);
  if (eval != 0) {
      return eval;   // the game is already won or lost
  }
  ```

  The strategy is swapped with a setter: `board.setEvaluator(new MoveCountEvaluation())`.
- **An enum that maps to a number on the wire** gets a `code` field, `getCode()`, and a
  `static fromInteger` that reads a lookup table (see section 7).
- **Fixed data is written out as a constant table**, not computed: `DIRECTIONS`, `LETTERS`.
- **Exit early** with guard clauses instead of nesting `if`s:
  `if (ends.isEmpty()) return new ArrayList<Move>();`.
- **Types are written out.** No `var`. Write the type arguments on `new`:
  `new ArrayList<Move>()` (6 of the 7 times in my code). Signatures use the concrete class:
  `ArrayList<Move>`, not `List<Move>`.
- **`toString` builds its text with a `StringBuilder`.**
- **Plain Java 21:** loops, not streams; classes with getters, not records. The one modern feature
  I use is the `instanceof` pattern in `equals` (`if (!(o instanceof Board b)) return false;`).

## 5. Design patterns

I use the patterns from the catalog at <https://refactoring.guru/design-patterns>. A pattern is a
known shape for a known problem, so its name tells the next reader what the code does before
they read it.

### 5.1 Rules

1. **Start from the problem, not the pattern.** Add a pattern only when the code has the problem
   that pattern solves *now*. The site's own criticism page warns against using patterns "even in
   situations where simpler code would do just fine." One variant is an `if`. Once a second
   variant appears, refactor to the pattern, in its own commit.
2. **Use the catalog's role names** in class and interface names, so the pattern is visible:
   `Command`, `ZoomCommand`, `CopyStrategy`, `ZoomCopyStrategy`, `Memento`, `Originator`,
   `Subject`, `Observer`. The class that runs commands is a `XManager` (`CommandManager`).
3. **Name the pattern in the responsibility comment** (section 3):

   ```java
   /**
    * Responsibility: invoker of the Command pattern. Keeps the undo and redo stacks.
    */
   public class CommandManager {
   ```

4. **Each role is an interface** with as few methods as possible (`Command` has `execute` and
   `undo`; `CopyStrategy` has one `apply`). Interfaces go in the `interfaces` package. Their
   implementations go in the package of the feature they belong to.
5. **One class per variant.** A strategy or command is a named class, not a lambda, because the
   name says what it does (`TranslationCopyStrategy`) and it can grow fields later.
6. **Combine patterns the way the catalog does.** Command + Memento gives undo/redo; Observer
   connects the model to the views (MVC); Singleton holds the one invoker.
7. **Adapt the pattern to the project; don't copy the diagram.** Leave out the parts this project
   doesn't need: if no one has to swap the product at runtime, there's no need for the
   abstract `Creator` class.

### 5.2 Choosing a pattern

Find the problem in the second column. The third column says how to write the pattern in my
style.

**Creational** (how objects are created)

| Pattern | Use it when | Write it like this |
|---|---|---|
| Factory Method | Code must create an object, but which class depends on the caller or subclass | A `createX()` method that subclasses override. Parsing stays `static fromX` (section 2). |
| Abstract Factory | Several related objects must come from the same family (all dark-theme widgets) | An `XFactory` interface with one `createY()` per product, one factory class per family. |
| Builder | An object has many optional parts, or a test needs to set up a complex state | Methods that each set one part and `return this`, ending with `build()`: `board().red("F9").build()`. |
| Prototype | You must copy an object without knowing its concrete class | Copy constructor + `clone()` (section 4). Never `super.clone()`. |
| Singleton | Exactly one shared instance that many unrelated classes need (undo history, clipboard) | See 5.3. If only one or two classes need it, pass it in their constructor instead. |

**Structural** (how classes fit together)

| Pattern | Use it when | Write it like this |
|---|---|---|
| Adapter | A class you can't change (a library, the course starter code) has the wrong interface | `XAdapter implements MyInterface`, holds the foreign object in a `private final` field and converts each call. |
| Bridge | Two things vary independently (shape × renderer) and the subclasses multiply | Make one of them a field (an interface) of the other instead of a subclass. |
| Composite | A tree where a group must be treated like a single item (layers, folders) | A shared interface; the group holds an `ArrayList<Component>` and loops over it. |
| Decorator | Behaviour must be added to an object at runtime, and several can be stacked (logging, caching) | Implements the same interface, wraps a field of it, and does extra work before or after the call. |
| Facade | Using a subsystem always takes the same sequence of calls on many classes | One class with a few methods that make those calls in order. The subsystem stays usable directly. |
| Flyweight | Millions of similar objects use too much memory, **measured** (section 7) | Share the immutable part from a table, as `GameCodes.fromInteger` does; keep the changing part outside. |
| Proxy | Access to an object must be controlled: loaded late, cached or checked | Same interface as the real object; it creates or calls the real object only when needed. |

**Behavioral** (how objects share the work)

| Pattern | Use it when | Write it like this |
|---|---|---|
| Chain of Responsibility | One of several handlers deals with a request, in order (input events, validation) | Each handler holds `next`; it handles the request or passes it on. |
| Command | Actions must be undone/redone, queued or logged | See 5.3. |
| Iterator | Callers must walk a custom collection without seeing its insides | Implement `Iterable<T>` so a for-each loop works. |
| Mediator | Many objects call each other directly and it has become a tangle (UI widgets) | One class receives the events and tells the others what to do. In JavaFX, that is the controller. |
| Memento | State must be saved and restored without exposing the object's insides | See 5.3. |
| Observer | Several views must refresh when the model changes | See 5.3. |
| State | The same `switch (mode)` appears in many methods | One class per state behind a `State` interface; the object delegates to its current state. |
| Strategy | Several interchangeable algorithms for one job, picked at runtime | See 5.3. |
| Template Method | Several algorithms share the same steps, but some steps differ | The base class runs the steps in a `final` method; subclasses override only the steps that differ. |
| Visitor | New operations must run over a fixed class hierarchy without editing it (export, render) | An `accept(visitor)` method in each class. Rarely worth it: try a method on the interface first. |

### 5.3 The patterns I already use, and how

**Command + Memento: undo/redo.** A command stores the state before and after, as two mementos.
`execute` and `undo` only restore one of them, so running a command twice does no harm. The
invoker keeps two stacks, and a new command empties the redo stack:

```java
public void executeCommand(Command command) {
    commandRedoStack.clear();      // a new action makes the old redo history invalid
    commandHistory.push(command);
    command.execute();
}

public void undo() {
    if (commandHistory.isEmpty())
        return;

    Command lastCommand = commandHistory.pop();
    lastCommand.undo();
    commandRedoStack.push(lastCommand);
}
```

**Memento.** The model is the `Originator`: `createMemento()` takes a snapshot and
`setMemento(m)` restores it, then notifies the observers. The memento copies what it receives
(`new Properties(...)` or `clone()`), so later changes to the model can't change the saved state.
Only the originator reads what's inside a memento; the commands and the `CommandManager` just
pass it along.

**Observer: model → views.** An abstract `Model implements Subject` holds the
`ArrayList<Observer>` and the `add`/`remove`/`notifyObservers` methods. Each concrete model
`extends Model`, and every setter that changes what the views show ends with `notifyObservers()`.

**Strategy.** An interface with one method (`CopyStrategy.apply(source, destination)`) and one
class per variant. The strategy is chosen by the caller and passed in as a parameter
(`clipboard.copy(props, new ZoomCopyStrategy())`) or with a setter
(`board.setEvaluator(new MoveCountEvaluation())`). A strategy returns a new object and doesn't
change its arguments.

**Singleton.** Lazy, with a `private` constructor:

```java
private static CommandManager instance;

private CommandManager() { ... }

public static CommandManager getInstance() {
    if (instance == null) {
        instance = new CommandManager();
    }
    return instance;
}
```

This version isn't thread-safe. That's fine in JavaFX, which runs the UI on one thread. If other
threads use it, create the instance in the field declaration instead
(`private static final X instance = new X();`).

## 6. Comments

- **Javadoc (`/** ... */`) on every class and on every public constructor and method** that isn't
  a one-line getter or setter or an `@Override`. Use `//` comments inside method bodies.
- Javadoc style, as in `log121-labo5`:
  - The first sentence says what the method does, starting with a verb: "Sets…", "Gets…",
    "Creates…", "Notifies…".
  - One `@param` per parameter: `@param name Description.`, with a capital letter and a final period.
  - `@return` for every non-`void` method; add `@throws` when the method throws on purpose.
  - A wrapped line lines up with the text above it:

    ```java
    /**
     * Sets the image properties of workspace 1 for the given
     * properties.
     * @param workspace1Properties The new properties for workspace 1.
     */
    public void setWorkspace1Properties(Properties workspace1Properties) {
    ```

  - On a class, the Javadoc starts with the responsibility sentence (section 3), followed by
    the `@author` tags the project asks for.
  - Interface methods get Javadoc too (`Originator.createMemento`): that's where the contract
    lives.
- Keep the Javadoc true: when a parameter is renamed, rename it in the `@param` too.
  (`ImageModel.setImagePath` still says `@param imageUrl`.)
- Inside a method, short, lowercase and conversational is fine. Say what you're thinking, what's still wrong, or
  why the code looks the way it does:

  ```java
  // vitality needs to be more important.
  // TODO: change evaluation as the game progresses.
  ```

- `TODO:` marks a known gap and says what to do about it:
  `// TODO: Remove board.clone(). Do play and undo!`
- An arrow at the end means "continued below": `// improved class logic ->`.
- Explain **why**, not what. `count++` doesn't need a comment, but a magic `0.7` does.

## 7. Performance habits (for code that runs millions of times)

- **Measure first, then make it faster, one step per commit.** My history goes:
  `performance test: board.directions() and board.getDestroyCoordinates() too slow` →
  `performance optimization 1` → `performance optimization 2`. The benchmarks are separate
  programs with a `main` (`Perf`, `SearchBench`), not part of the app.
- **Use a flat primitive array for large state:** `byte[]` indexed `x * row + y` (`ByteBoard`),
  not `Object[][]`.
- **Use a lookup table, not a `switch`, to turn a number into an enum:**

  ```java
  private static final GameCodes[] table = { EMPTY, DESTROYED, EMPTY, BLACK_PAWN, EMPTY, RED_PAWN, EMPTY };
  public static GameCodes fromInteger(int value) { return table[value]; }
  ```

- **Give collections their size up front:**
  `new ArrayList<Coordinate>(DIRECTIONS.length * MAX_DEPTH)`.
- **Read values once, outside the inner loop**, into `final` locals:
  `final int startX = coords.getX();`.
- **Change and undo instead of copying:** `board.play(m); ... board.undo(m);` replaced
  `board.clone()` in the search.

## 8. Errors and edge cases

- Bad input throws `IllegalArgumentException`, and the message includes the bad value:
  `throw new IllegalArgumentException("Invalid move format: " + text);`
- A checked exception that can't be handled here is wrapped: `throw new RuntimeException(e);`
- A bounds check lives in **one** method (`isInside`), and every lookup goes through it. For
  example, `isEmpty` returns `false` for an off-board square, so callers never index outside the
  array.

## 9. Tests

The tests in this repo were mostly written with Claude. These conventions are the ones I kept:

- JUnit 5. Use `@ParameterizedTest` with `@ValueSource` when the same check runs on a list of
  inputs, for example every malformed move string.
- A test name says what should happen:
  `fromString_shouldRejectInvalidNumberOfCoordinates`, `theSquareYouJustLeftCanBeDestroyed`.
- When fixing a bug, write a **failing test that shows it** first, then fix the code.
- Check tricky logic against a second, independent version of it. Here, `PdfRules` rewrites the
  game rules from the PDF, and the tests compare it with `MoveGenerator` on thousands of random
  positions.
- Small positions are built with a builder and drawn in the test comment:
  `board().red("F9").black("F12").build()`.

## 10. Git

- Commit messages: `feat:` for something new, `fix:` for a correction (refactors and cleanups also
  go under `fix:`). Lowercase and short: `fix: faster GameCodes.fromInteger()`,
  `feat: added undo move`. 27 of my 49 commits use one of these two prefixes.
- One branch per topic: `alphaBeta-optimizations`, `game-correctness`.

## 11. Habits in my code that Claude should NOT copy

These show up in my code, but each one caused a bug, hid one or makes one easy to write. Follow
the rest of this guide, not these. The last four come from `log121-labo5` (section 5).

| Habit | Where | Do this instead |
|---|---|---|
| `equals` casts without checking the type, and there's no `hashCode` | `Move`, `Coordinate`, `ByteBoard` | Use the `instanceof` pattern like `Board.equals`, and always write `hashCode` together with `equals`. Measured: two equal `Coordinate`s make a `HashSet` of size **2**, `contains` returns `false`, and `equals("G7")` throws `ClassCastException`. |
| `equals` compares a field that isn't part of the identity | `Coordinate.equals` also compares `type`, so the same square with two different types isn't equal, and `list.remove(square)` silently removes nothing | Compare only the fields that make two values the same thing. |
| Old versions kept as commented-out blocks | `MoveGenerator` (2 blocks), all of `MinMaxTree` | Delete them; git keeps the history. If the slow version is the readable reference for a fast one, keep it as a **test** that compares the two, not as a comment. |
| Magic numbers | `100` as "not found" in `ByteBoard.find`; `90000` in `Engine` next to `WIN = 100000`; the start squares `6, 0` and `5, 11` | Give the number a name: `Evaluation.WIN - 1000`, `RED_START`. |
| A comment that disagrees with the code | `// Make sure you have a 20% margin` above `maxTime * 0.7`, which is a 30 % margin | Change the comment and the code in the same edit, or keep the number only in a named constant. |
| Several ways to say "nothing" | `getCoordinate` returns `null`; `new Move()` means "invalid move"; `find` returns a `Coordinate` at (100, 100) | Pick one per project, for example `null`, stated in the method's comment, and use it everywhere. |
| Copy-pasted pattern classes | `ZoomCommand`, `TranslateCommand` and `PasteCommand` have the same body; only the name changes | When the variants have identical code, write one class (`SnapshotCommand(model, before, after)`). Write a separate class only when its code is actually different. |
| A memento that leaks its insides | `Memento.getState()` returns its live `HashMap`, keyed by the strings `"workspace 1"` / `"workspace 2"` | A memento is immutable: `private final` fields set in the constructor, no setters, and getters only for the originator. Use named fields or constants, not string keys. |
| An observer that has to guess its subject | `Observer.update(Subject)` makes `HomeView` test `instanceof ImageModel` and then cast again: `((PerspectiveModel) subject)` | Use the `instanceof` pattern (`if (subject instanceof PerspectiveModel model)`), or give each model its own observer interface so no cast is needed. |
| Legacy collection for a stack | `java.util.Stack` in `CommandManager` | `ArrayDeque<Command>` with `push`/`pop`. Its Javadoc recommends `Deque` over `Stack`. |

## 12. How I like to work with Claude

- I'm learning. Explain the **why**, define new terms the first time they appear, and use a
  worked example with real numbers.
- Don't write my main code unless I name the file. Show a snippet labelled "for you to apply"
  and I'll type it myself. Test code and docs are fine to write.
- Back every claim about speed or strength with a measurement.
- I work on Windows (PowerShell) and macOS. Give commands for both.
