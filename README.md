# Sudoku CSP Lab

Java 25 and Maven backend project for the Sudoku CSP assignment. The GUI is
intentionally postponed until the backend is implemented.

`Box` defines the 3x3 box operations. Implementations include `ArrayBox`,
`LongNibbleBox`, and `PairPackedIntBox`. Empty cells are represented by `0`.

## Test

Run the unit tests with Java 25 and Maven:

```sh
mvn test
```

Production code belongs in `src/main/java`; tests belong in `src/test/java`.
`AbstractBoxTest` contains the shared contract tests; each implementation's test
class supplies empty and initial-value factories so the same behavior and
constructor validation are checked for every `Box` implementation.
