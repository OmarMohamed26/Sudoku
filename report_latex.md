---
# ==============================================================================
# REPORT CONFIGURATION
# ==============================================================================
header-includes:
  - '\newcommand{\reportTitle}{Sudoku Constraint Satisfaction Problem Solver}'
  - '\newcommand{\reportSubtitle}{Backtracking, Heuristics, Arc Consistency, and Interactive GUI}'
  - '\newcommand{\courseName}{Artificial Intelligence}'
  - '\newcommand{\courseCode}{CSE 351}'
  - '\newcommand{\profName}{Prof Dr Noha A Yousri}'
  - '\newcommand{\studentOne}{Omar Mohamed Abd-El-Mohsen Moustafa (ID: 24010467)}'
  - '\newcommand{\studentTwo}{Abd-El-Rhaman Mohamed Mohamed Seif (ID: 24010397)}'
  - '\usepackage{fancyhdr}'
  - '\usepackage{fontspec}'
  - '\setmainfont{Liberation Serif}'
  - '\setmonofont{Liberation Mono}'
  - '\usepackage{graphicx}'
  - '\usepackage{listings}'
  - '\usepackage{xcolor}'
  - '\usepackage{lastpage}'
  - '\usepackage{float}'
  - '\usepackage{longtable}'
  - '\usepackage{booktabs}'
  - '\usepackage{caption}'
  - '\usepackage{array}'
  - '\pagestyle{fancy}'
  - '\fancyhf{}'
  - '\fancyhead[L]{Alexandria University \\ Faculty of Engineering}'
  - '\fancyhead[R]{Computer and Systems Engineering \\ \courseName\ (\courseCode)}'
  - '\fancyfoot[L]{\profName}'
  - '\fancyfoot[R]{\thepage}'
  - '\renewcommand{\headrulewidth}{0.4pt}'
  - '\renewcommand{\footrulewidth}{0.4pt}'
  - '\definecolor{codegreen}{rgb}{0,0.5,0}'
  - '\definecolor{codegray}{rgb}{0.45,0.45,0.45}'
  - '\definecolor{backcolour}{rgb}{0.96,0.96,0.94}'
  - '\lstdefinestyle{code}{backgroundcolor=\color{backcolour},commentstyle=\color{codegreen},keywordstyle=\color{blue},numberstyle=\tiny\color{codegray},basicstyle=\ttfamily\footnotesize,breaklines=true,keepspaces=true,showstringspaces=false,frame=single}'
  - '\lstset{style=code}'
  - '\captionsetup[figure]{font=small,labelfont=bf}'
geometry: margin=0.85in, headheight=28pt
pdf-engine: xelatex
mainfont: Liberation Serif
monofont: Liberation Mono
colorlinks: true
linkcolor: violet
urlcolor: blue
toccolor: black
fontsize: 11pt
numbersections: true
---

\begin{titlepage}
\begin{center}
\vspace*{1.1cm}
{\Large\textbf{Alexandria University}}\\[0.2cm]
{\large Faculty of Engineering}\\
{\large Computer and Systems Engineering Department}\\[1.4cm]
{\Large\textbf{\courseName\ (\courseCode)}}\\[1.4cm]
{\Huge\textbf{\reportTitle}}\\[0.5cm]
{\Large\reportSubtitle}\\[1.5cm]
{\large\textbf{Assignment 2 -- Part B: CSP to Solve Sudoku}}\\[1.4cm]
{\large\textbf{Submitted by}}\\[0.4cm]
{\large\studentOne}\\[0.2cm]
{\large\studentTwo}\\[1.2cm]
{\large\textbf{Submitted to}}\\[0.3cm]
{\large\profName}\\[1.5cm]
{\large December 2026}
\end{center}
\end{titlepage}

\tableofcontents
\clearpage

# Abstract

This project implements Sudoku as a constraint satisfaction problem (CSP) and
provides a Java desktop application for entering, solving, playing, and
generating puzzles. The solver combines depth-first backtracking with four
optional techniques: minimum remaining values (MRV), least constraining value
(LCV), forward checking, and AC-3 arc consistency. AC-3 maintains candidate
domains for all 81 cells, revises directed peer arcs until a fixed point, and
assigns singleton domains; search completes cases where propagation stalls.
The JavaFX interface exposes solver configuration, displays the completed
solution and an ordered per-arc propagation trace, and provides interactive
constraint feedback. Three interchangeable representations store each 3 x 3
box.

The accompanying benchmark evaluates all 16 combinations of the four solver
options with all three box representations on four source-rated puzzles. Ten
measured runs per configuration produce 1,920 solves in total. Every measured
run found a solution. The report presents the benchmark charts, discusses the
methodology and its limitations, and documents the design decisions needed to
interpret both the solver trace and the performance results.

# Introduction

Sudoku is a natural CSP: each cell is a variable, each cell has a finite domain,
and row, column, and box rules constrain which values can appear together. This
project models those constraints explicitly and compares systematic search
with increasingly strong domain-reduction techniques.

The work follows the requirements in the supplied *Assignment 2 -- Part B:
CSP to Solve Sudoku* manual. It supports a graphical solver mode, user-entered
boards, backtracking validation, solvable random puzzle generation, and an
explicit AC-3 implementation that can be inspected through its trace. It also
implements the manual's interactive-play bonus: illegal entries are rejected
as they are made.

## Project objectives

1. Represent the 9 x 9 puzzle while enforcing Sudoku's row, column, and 3 x 3
   box constraints.
2. Solve valid puzzles with backtracking and allow four heuristics to be
   selected independently or in combination.
3. Implement and expose arc consistency, including singleton assignment and
   continuation to a fixed point.
4. Provide a GUI for solving entered puzzles, interactive play, and puzzle
   generation.
5. Compare the solver configurations using reproducible, repeated runs and
   report time and search effort.

## Scope and terminology

Rows, columns, and cells in the GUI and trace are numbered from 1 to 9.
Internally, Java arrays and board coordinates are zero-based. The empty-cell
value is 0; valid clues are digits 1 through 9. "AI solving" here refers to the
algorithmically selected solution and its AC-3/search trace; the interface
shows the completed result after a background solve rather than animating each
assignment on the grid.

# CSP formulation

Let \(X_{r,c}\) denote the cell in row \(r\), column \(c\), for
row and column indices from 1 through 9.

## Variables and domains

There are 81 variables. For a given clue \(d\), the variable has the singleton
domain \(\{d\}\). An empty cell initially has domain
\(\{1,2,\ldots,9\}\). The solver's candidate calculation intersects those
digits with the digits not already present in the cell's row, column, and box.

## Constraints and peer graph

Every pair of distinct cells sharing a row, column, or 3 x 3 box is constrained
to have different values. The binary constraint is
\[
X_i \ne X_j.
\]
Each cell has exactly 20 distinct peers: eight in its row, eight in its
column, and four additional peers in its box. The implementation builds the
directed peer relation once and creates both directions of each constraint
when initializing the AC-3 queue.

The board constructor rejects out-of-range values and duplicate clues in any
row, column, or box. A board can be locally valid yet globally unsolvable;
backtracking is used to distinguish these cases.

# Software design and data structures

The application is written in Java 25 and uses Maven. Production code is
organized into a small domain/solver package and a JavaFX UI package. JUnit 5
tests exercise the domain model, all storage representations, generation,
search, and propagation.

## Board and box storage

`Sudoku` stores nine `Box` objects, one for each 3 x 3 region. The `Box`
interface provides cell access, validated updates, digit membership, missing
digits, and empty-cell counts. A shared abstract base class applies common
validation; each concrete class changes only its cell-storage encoding.

| Representation | Per-box encoding | Design purpose |
|---|---|---|
| Array | Nine row-major byte values | Straightforward reference implementation |
| Long nibble | Nine 4-bit values in a `long` | Compact storage and packed digit tests |
| Pair-packed int | Four base-10 cell pairs in 7-bit fields and a final 4-bit cell | Alternative compact integer encoding |

The GUI's box-storage selector applies the chosen representation to the
application's current puzzle states and newly generated boards. Backend
construction defaults to array storage unless a representation is explicitly
provided. The board constraints and solver behavior are the same for all three
representations.

## Solver state and result

The backtracking solver mutates a supplied board while searching. A successful
`solve` leaves the completed solution on that board. When search fails, it
restores the original board. `isSolvable` performs the check on a copy and
leaves its input unchanged. The solver records recursive search-node count for
the most recent operation. With AC-3 selected, it also records every directed
arc examination, including examinations that do not change a domain, and tags
each event with its one-based search-node number.

AC-3 domains are represented internally as nine-bit integer masks: bit \(d\)
indicates that digit \(d\) belongs to the domain. The 81 masks are stored in a
row-major array during a propagation call. Immutable result records contain
the final domain snapshots, actual reductions, and complete ordered arc trace.

# Algorithms

## Candidate calculation

For an empty cell, the model gathers the digits already used in its row and
column and intersects the remaining digits with those missing from its box.
The candidates are returned in ascending order. Filled cells have no
candidates. This calculation is shared by the search heuristics and the
interactive-play validation.

## Backtracking search

The solver visits one recursive search node, applies AC-3 when enabled, and
checks for completion. If cells remain, it selects a cell and tries each
candidate. An unsuccessful branch undoes its assignment and tries the next
candidate. If no candidate succeeds, the branch fails and the caller restores
its choice. If all branches fail, AC-3-derived assignments at that node are
also restored to the snapshot captured before propagation.

```text
SOLVE(board):
    SEARCH(board, firstCell = 0)

SEARCH(board, firstCell):
    increment search-node count
    if AC-3 enabled:
        snapshot board
        propagate domains to a fixed point
        if contradiction:
            restore snapshot
            return failure
    cell <- select next empty cell
    if no empty cell:
        return success
    candidates <- legal candidates for cell
    optionally order candidates with LCV
    for each candidate:
        assign candidate
        if forward checking is disabled or all empty peers retain candidates:
            if SEARCH(board, next row-major cell) succeeds:
                return success
        undo candidate
    restore pre-propagation snapshot when present
    return failure
```

### Search heuristics

The four independent options create \(2^4 = 16\) configurations, including
the unmodified baseline.

| Heuristic | Operation | Expected search effect |
|---|---|---|
| MRV | Selects the empty cell with the fewest legal candidates; ties retain row-major order | Exposes constrained/dead-end variables early |
| LCV | Tries candidate digits occurring in the fewest candidate domains of the selected cell's empty peers | Preserves options for neighboring cells |
| Forward checking | After a tentative assignment, rejects it if any empty peer has no candidate | Detects immediate local contradictions |
| AC-3 | Propagates all-different pair constraints through directed arcs and assigns singleton domains | Performs stronger repeated domain reduction |

MRV and LCV add their own candidate-counting work; forward checking checks
empty peer domains following a choice; AC-3 has queue and trace costs.
Consequently, a technique that reduces search nodes need not reduce elapsed
time on every puzzle.

## AC-3 propagation

For each directed arc \((X_i,X_j)\), the propagator removes a value \(d\) from
\(D_i\) only when \(D_j\) contains no supporting value under the inequality
constraint. For \(X_i \ne X_j\), a value \(d\) has support whenever the peer's
domain contains at least one value other than \(d\). Thus a value is removed
from the source domain only when the peer domain is the singleton \(\{d\}\).
When a domain changes, arcs from the other peers back toward that source are
queued again. An empty domain means contradiction; an empty queue means the
network reached an arc-consistent fixed point.

```text
AC3(board):
    domain[given cell] <- {given digit}
    domain[empty cell] <- {1, ..., 9}
    queue <- every directed (cell, peer) arc
    while queue is not empty:
        (Xi, Xj) <- remove first arc
        if REVISE(Di, Dj):
            if Di is empty:
                return contradiction
            for each peer Xk of Xi except Xj:
                add (Xk, Xi) to queue
    assign every singleton domain to its board cell
    return solved if board is complete, otherwise stalled
```

Sudoku's binary inequality constraints are not sufficient to guarantee that
AC-3 alone will solve every puzzle. The `STALLED` result is therefore expected:
the fixed point preserves the remaining candidates, and backtracking resumes
with those values. Propagation that finds a contradiction does not leave
partial assignments on the board.

## Random puzzle generation and difficulty

To generate a puzzle by blank count, randomized backtracking first fills an
empty board with a complete valid solution. It then shuffles the 81 cell
positions and removes the requested number of distinct clues. Removing clues
from a known solution guarantees at least one completion; it does not prove
uniqueness.

The difficulty-based generator samples clue-removal counts and rates each
candidate with naive row-major backtracking. The implemented tiers are Easy
(1--100 visited search nodes), Medium (101--1,000), and Hard (more than 1,000).
The generator makes at most 1,000 attempts and returns the closest candidate
if it does not find an exact tier match. These tiers measure this program's
solver effort, not a standardized human-solving grade. The benchmark's
"Insane" puzzle is a separate externally sourced test case; it is not a
generator tier.

# Graphical application

The JavaFX application has three tabs:

| Tab | User actions | Feedback |
|---|---|---|
| Solve | Enter a puzzle, select any combination of the four heuristics, solve, reset, or clear | Displays the solution or no-solution result, recursive node count, elapsed milliseconds, and the AC-3 trace when enabled |
| Play | Enter clues or load a generated puzzle; mark entered values as the starting puzzle; reset or clear | Checks each entry against current row, column, and box candidates, rejects conflicts, and reports completion |
| Generate | Generate by Easy/Medium/Hard effort tier or exact blank count; load the result into Solve or Play | Reports requested and measured tier, blank count, and rating nodes; warns that uniqueness is not guaranteed |

The solve and generation computations run off the JavaFX application thread so
the interface remains responsive. Invalid boards and worker failures are
reported in the corresponding status area. Reset returns to the saved puzzle
state, while Clear removes all entries.

# Sample run and AC-3 trace

The following sample uses the externally sourced Hard puzzle (record
`00005f662e09`) with AC-3 enabled and other heuristics disabled. The run
completed successfully with 65 recursive search nodes and 267,127 directed
arc examinations, including trace recording. The row/column coordinates below
are one-based; each arrow \(X(r,c) \leftarrow X(r',c')\) means revise the source
cell's domain using the peer's domain and the inequality constraint.

| Search node | Directed arc | Peer domain | Source domain before | Source domain after |
|---:|---|---|---|---|
| 1 | \(X(1,1) \leftarrow X(1,2)\) | \(\{8\}\) | \(\{1,2,3,4,5,6,7,8,9\}\) | \(\{1,2,3,4,5,6,7,9\}\) |
| 1 | \(X(1,1) \leftarrow X(1,4)\) | \(\{2\}\) | \(\{1,2,3,4,5,6,7,9\}\) | \(\{1,3,4,5,6,7,9\}\) |
| 1 | \(X(1,1) \leftarrow X(1,7)\) | \(\{4\}\) | \(\{1,3,4,5,6,7,9\}\) | \(\{1,3,5,6,7,9\}\) |
| 2 | \(X(1,3) \leftarrow X(1,1)\) | \(\{1\}\) | \(\{1,2,3,4,5,6,7,8,9\}\) | \(\{2,3,4,5,6,7,8,9\}\) |
| 3 | \(X(1,5) \leftarrow X(1,1)\) | \(\{1\}\) | \(\{1,2,3,4,5,6,7,8,9\}\) | \(\{2,3,4,5,6,7,8,9\}\) |
| 4 | \(X(1,9) \leftarrow X(1,1)\) | \(\{1\}\) | \(\{1,2,3,4,5,6,7,8,9\}\) | \(\{2,3,4,5,6,7,8,9\}\) |

These are selected changed arcs from the beginning of the ordered trace, not
the complete 267,127-event log. Unchanged arcs are also recorded by the
application. Each displayed reduction is a local consequence of a peer
singleton; reductions can trigger additional queued arcs. Search-node
increases mark the solver's recursive branching as it resumes after
propagation. The GUI makes the complete trace available for inspection.

The first three revisions for \(X(1,1)\) can be read as a propagation-trace
tree. Each child is the next recorded revision of the same source domain; the
arrows show execution order, not a claim that one peer clue logically caused
the next peer clue.

```text
Search node 1: initial D(X(1,1)) = {1,2,3,4,5,6,7,8,9}
|-- revise using X(1,2) = {8}
|   D(X(1,1)) = {1,2,3,4,5,6,7,9}
|   |-- revise using X(1,4) = {2}
|   |   D(X(1,1)) = {1,3,4,5,6,7,9}
|   |   |-- revise using X(1,7) = {4}
|   |       D(X(1,1)) = {1,3,5,6,7,9}
```

The final solved board returned for this sample is:

```text
3 8 9 | 2 5 1 | 4 6 7
5 7 6 | 9 4 8 | 1 3 2
1 4 2 | 3 6 7 | 5 8 9
------+-------+------
8 2 1 | 6 9 4 | 3 7 5
9 3 4 | 7 1 5 | 8 2 6
7 6 5 | 8 2 3 | 9 4 1
------+-------+------
2 5 8 | 1 3 6 | 7 9 4
4 9 3 | 5 7 2 | 6 1 8
6 1 7 | 4 8 9 | 2 5 3
```

# Benchmark methodology

## Puzzle set and source

Four public-domain puzzles were selected from the Sudoku Exchange Puzzle Bank.
The dataset describes its puzzles as generated by QQWing and rated with Sukaku
Explainer. The source's top category is **Diabolical** (rating at least 5.0);
that bucket is used for the requested **Insane** level. The source's rating is
not the search-node difficulty assigned by this implementation.

| Requested level | Source file/bucket | Rating | Source record ID | Clues |
|---|---|---:|---|---:|
| Easy | `easy.txt` | 1.2 | `0000183b305c` | 30 |
| Medium | `medium.txt` | 2.3 | `0000847b216e` | 29 |
| Hard | `hard.txt` | 3.4 | `00005f662e09` | 27 |
| Insane | `diabolical.txt` | 5.0 | `009d727fcb10` | 25 |

The workbook's **Puzzles** sheet contains the exact 81-cell strings, dataset
URLs, source README, and license note. Dataset reference:
\url{https://github.com/grantm/sudoku-exchange-puzzle-bank}.

## Experimental matrix and measurements

Each puzzle was solved using all 16 subsets of MRV, LCV, forward checking, and
AC-3, for each of the Array, Long nibble, and Pair-packed int representations.
Each configuration had two warm-up solves followed by ten measured solves.
Warm-ups are excluded from reported statistics. This yields
\(4 \times 16 \times 3 \times 10 = 1{,}920\) measured solves and 192
configuration summaries.

The benchmark runs sequentially in one process. Board construction is outside
the timed interval; `System.nanoTime()` measures `BacktrackingSolver.solve`.
For AC-3-enabled configurations, queue work and full arc-trace collection are
inside that interval. Search nodes count recursive solver calls, including the
root and failed branches. Arc steps count directed arcs examined and are zero
when AC-3 is disabled. The workbook reports mean, median, standard deviation,
minimum, and maximum elapsed milliseconds, plus node and arc-step metrics.

Execution environment: OpenJDK 25.0.5, Intel Core i7-3630QM, Linux. Timings
depend on the machine, JVM, and background workload; small differences should
not be treated as universal rankings. In particular, trace collection adds
overhead to AC-3 measurements, and the same measured source set is small.

# Benchmark results

All 1,920 measured solves completed successfully. Across individual runs,
elapsed time ranged from 0.243456 ms to 306.889912 ms, and search-node counts
ranged from 1 to 14,988. Scenario means span approximately 0.319 ms to
192.292 ms. These wide ranges make logarithmic axes useful: each power of ten
is a consistent distance, keeping both sub-millisecond and high-time results
visible. Every chart below compares all 16 heuristic masks across the three
storage representations. The mask bit order is **MRV, LCV, Forward Checking,
AC-3**; for example, `0011` enables forward checking and AC-3.

## Easy puzzle

\begin{figure}[H]\centering
\includegraphics[width=0.97\textwidth,height=0.34\textheight,keepaspectratio]{report_assets/benchmark_easy_time.png}
\caption{Easy puzzle: mean solve time in milliseconds; base-10 logarithmic vertical axis.}
\end{figure}
\begin{figure}[H]\centering
\includegraphics[width=0.97\textwidth,height=0.34\textheight,keepaspectratio]{report_assets/benchmark_easy_nodes.png}
\caption{Easy puzzle: mean recursive search nodes; base-10 logarithmic vertical axis.}
\end{figure}

## Medium puzzle

\begin{figure}[H]\centering
\includegraphics[width=0.97\textwidth,height=0.34\textheight,keepaspectratio]{report_assets/benchmark_medium_time.png}
\caption{Medium puzzle: mean solve time in milliseconds; base-10 logarithmic vertical axis.}
\end{figure}
\begin{figure}[H]\centering
\includegraphics[width=0.97\textwidth,height=0.34\textheight,keepaspectratio]{report_assets/benchmark_medium_nodes.png}
\caption{Medium puzzle: mean recursive search nodes; base-10 logarithmic vertical axis.}
\end{figure}

## Hard puzzle

\begin{figure}[H]\centering
\includegraphics[width=0.97\textwidth,height=0.34\textheight,keepaspectratio]{report_assets/benchmark_hard_time.png}
\caption{Hard puzzle: mean solve time in milliseconds; base-10 logarithmic vertical axis.}
\end{figure}
\begin{figure}[H]\centering
\includegraphics[width=0.97\textwidth,height=0.34\textheight,keepaspectratio]{report_assets/benchmark_hard_nodes.png}
\caption{Hard puzzle: mean recursive search nodes; base-10 logarithmic vertical axis.}
\end{figure}

## Insane puzzle (Diabolical source bucket)

\begin{figure}[H]\centering
\includegraphics[width=0.97\textwidth,height=0.34\textheight,keepaspectratio]{report_assets/benchmark_insane_time.png}
\caption{Insane puzzle: mean solve time in milliseconds; base-10 logarithmic vertical axis.}
\end{figure}
\begin{figure}[H]\centering
\includegraphics[width=0.97\textwidth,height=0.34\textheight,keepaspectratio]{report_assets/benchmark_insane_nodes.png}
\caption{Insane puzzle: mean recursive search nodes; base-10 logarithmic vertical axis.}
\end{figure}

## Interpretation

The results show that heuristic performance depends on the puzzle, the
combination selected, and the cost of the technique. On the Easy puzzle,
`0011` (forward checking plus AC-3, without MRV or LCV) averaged about
0.319 ms for Array storage, compared with about 3.334 ms for the no-heuristic
baseline. This instance is solved largely by propagation. On the Medium
puzzle, the fastest scenario mean was about 0.396 ms for Array storage with
`0101` (LCV and AC-3), while the all-options Array configuration averaged
about 11.131 ms. More work per node can outweigh search reduction.

The hardest tested source cases reveal further variation: the quickest
scenario is not necessarily the configuration with the most enabled
heuristics. For example, the Insane puzzle's no-heuristic Array scenario
averaged about 0.487 ms, while its slowest scenario mean was about 192.292 ms
for Pair-packed int with `1010` (MRV and AC-3). These outcomes are specific to
the selected puzzle strings and implementation. They do not imply that
backtracking without heuristics is generally superior; they illustrate why
both nodes and elapsed time are reported and why a small test set cannot
establish a universal strategy ranking.

Across all difficulty groups, the unweighted mean of scenario means was
approximately 25.82 ms for Array, 26.06 ms for Long nibble, and 26.37 ms for
Pair-packed int. This aggregate mixes puzzle difficulty and heuristic masks,
and is dominated by a few expensive cases; it should not be read as a
controlled isolated comparison of storage speed. The charts and raw data
should be examined per puzzle and configuration. The workbook's **Summary**
and **Raw Runs** sheets retain the full measurements for independent analysis.

# Testing and verification

The project has 51 JUnit tests. They cover shared box behavior and input
validation for all three storage implementations; Sudoku construction and
candidate calculation; solver success, failure, in-place behavior, and board
restoration; all 16 heuristic combinations; AC-3 peer/domain behavior,
contradiction and fixed-point handling; and generated-puzzle solvability and
difficulty reporting.

The Maven verification command is:

```sh
mvn verify
```

The final verification run completed with **51 tests passed**, no failures or
errors, and no SpotBugs findings. Production compilation uses `-Xlint:all`.
The report's AC-3 sample was also run through the solver, and benchmark
consistency checks confirmed 1,920 raw runs, 192 groups of ten runs, valid
source record IDs, successful solutions, and summary means matching the raw
trials.

# Assumptions, limitations, and future work

1. **Standard rules.** Puzzles use standard 9 x 9 Sudoku constraints only;
   diagonal, killer, and other variants are out of scope.
2. **Solvability is not uniqueness.** Random generation preserves at least
   one solution but does not check whether that solution is unique.
3. **Difficulty is implementation-specific.** Generator tiers use naive
   solver search nodes; source dataset ratings use another rating system.
4. **AC-3 can stall.** Arc consistency is a propagation method, not a complete
   Sudoku solving procedure. Backtracking is required for unresolved cases.
5. **Timing is environment-sensitive.** The benchmark uses one machine, one
   JVM version, four puzzles, and sequential trials. It is an educational
   comparison, not a statistically broad performance study.
6. **Trace overhead is measured.** AC-3 solver runs record every examined arc,
   so their elapsed times include diagnostic allocation and trace collection.
7. **GUI solving is not animated.** The solve tab displays the completed board
   and detailed AC-3 trace after a background solve, rather than animating each
   assignment on the board.

Further work could add uniqueness-preserving clue removal, a larger and more
diverse puzzle corpus, repeatable random seeds, separate timing runs without
trace capture, and an optional animated playback of search/propagation events.

# Conclusion

The project models Sudoku as a CSP and implements a complete solving path:
validated board representation, candidate domains, configurable backtracking,
forward checking, and AC-3 propagation with singleton assignment and
backtracking recovery. The graphical application makes the solver and its
arc-level reasoning inspectable while also supporting interactive play and
solvable puzzle generation. The benchmark demonstrates that the best
heuristic combination varies by input and that reducing search effort is not
the same as reducing elapsed time. The raw workbook and its eight
logarithmic-scale charts accompany this report so the measured results can be
reviewed rather than reduced to a single overall ranking.

# References

1. Alexandria University, Faculty of Engineering, *Assignment 2 -- Part B:
   CSP to Solve Sudoku*, Artificial Intelligence Course, 2026.
2. G. Grant, *Sudoku Exchange Puzzle Bank*, public-domain puzzle dataset,
   \url{https://github.com/grantm/sudoku-exchange-puzzle-bank}.
3. Oracle, *Java SE 25 Documentation*,
   \url{https://docs.oracle.com/en/java/javase/25/}.
4. OpenJFX, *JavaFX Documentation*,
   \url{https://openjfx.io/}.

# Project files

- Source and tests are under `src/main/java` and `src/test/java`.
- Build and dependency configuration is in `pom.xml`.
- The benchmark workbook is `sudoku_benchmark_results.xlsx`; it includes
  Overview, Puzzles, Summary, Raw Runs, Chart Data, and Charts worksheets.
- Report chart images used above are stored in `report_assets/`.
- To launch the desktop application, run `mvn javafx:run`.
