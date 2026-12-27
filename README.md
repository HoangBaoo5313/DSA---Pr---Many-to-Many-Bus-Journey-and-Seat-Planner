<p align="center">
  <img src="docs/img/iu-logo.png" alt="International University logo" width="160">
</p>

<p align="center">
  <b>VIETNAM NATIONAL UNIVERSITY – HO CHI MINH CITY</b><br>
  <b>INTERNATIONAL UNIVERSITY</b>
</p>

<p align="center">Data Structures and Algorithms (IT013IU)</p>

<h1 align="center">Many-to-Many Bus Journey and Seat Planner</h1>

<p align="center">Instructor: MSc. Thai Trung Tin</p>

## Overview

Many passengers travel between different pairs of stops on a timetabled bus network. The system finds a valid
journey for each passenger (with transfers and walking), reserves seats segment by segment under a limited
capacity, handles events such as trip delays, stop closures and new requests, and replans only the affected bookings.

![Journey of one passenger shown on the map and timeline](docs/img/gui.png)

## Features

- **City generator:** grid network with horizontal, vertical, diagonal and ring lines; connectivity checked with BFS and Union-Find.
- **Journey search:** Connection Scan Algorithm (earliest arrival) and alternative journeys.
- **Seat reservation:** per-segment capacity (array or segment tree), all-or-nothing reservation.
- **Planners:** First-In-First-Out, Hardest-first and Branch and Bound.
- **Simulation:** delays, stop closures and reopenings, new requests, local replanning.
- **Checker:** verifies bookings independently of the search and the seat ledger.
- **GUI:** Java Swing map, request list, timeline and seat occupancy.

## Getting started

Requires JDK 11 or newer. No external libraries.

macOS / Linux:

```bash
./scripts/build.sh
java -cp out com.busplanner.gui.App   # start the GUI
./scripts/run-tests.sh                # run the tests
```

Windows:

```bat
scripts\build.bat
java -cp out com.busplanner.gui.App
scripts\run-tests.bat
```

## Project structure

```
src/main/java/com/busplanner/
  model/      shared data classes
  ds/         our own data structures (queue, stack, heap, union-find, segment tree)
  generator/  city and request generation
  io/         scenario files
  check/      independent checker
  routing/    journey search
  seats/      seat ledgers and reservation
  coord/      planners
  sim/        events and simulator
  gui/        Swing interface
src/test/java/   tests
scenarios/       demo scenario files
docs/            conventions and images
```

See [docs/CONVENTIONS.md](docs/CONVENTIONS.md) for coding and git conventions.
