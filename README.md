# Sudoku CSP Lab

Java 25 and Maven backend project for the Sudoku CSP assignment. The GUI is
intentionally postponed until the backend is implemented.

`Box` defines the 3x3 box operations, and `ArrayBox` is the initial byte-array
implementation. Empty cells are represented by `0`.

## Test

Run the unit tests with Java 25 and Maven:

```sh
mvn test
```

Production code belongs in `src/main/java`; tests belong in `src/test/java`.
`AbstractBoxTest` contains the shared contract tests; each implementation's test
class supplies a factory so the same behavior is checked for every `Box`.
