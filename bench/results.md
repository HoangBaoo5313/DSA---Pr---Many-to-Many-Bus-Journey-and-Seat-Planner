# Planner benchmark

Java 27.0.1.0.3, Windows 11, 12 processor(s). Every plan is verified by `Checker`.

## Demo scenarios

| Scenario | Planner | Served | Total travel (min) | Mean wait (min) |
|---|---|---|---|---|
| demo_spec | FIFO | 2/2 | 57.0 | 8.50 |
| demo_spec | Hardest-first | 2/2 | 57.0 | 8.50 |
| demo_spec | Branch and Bound | 2/2 | 57.0 | 8.50 |
| demo_conflict | FIFO | 1/2 | 27.0 | 10.00 |
| demo_conflict | Hardest-first | 2/2 | 57.0 | 8.50 |
| demo_conflict | Branch and Bound | 2/2 | 57.0 | 8.50 |
| demo_transfer | FIFO | 3/3 | 84.0 | 9.00 |
| demo_transfer | Hardest-first | 3/3 | 84.0 | 9.00 |
| demo_transfer | Branch and Bound | 3/3 | 72.0 | 4.00 |

## Generated city (seed 42)

20 request sets per workload. Served, travel, wait, full segments and nodes are means per set. Time is the median. Mean travel and wait count served passengers only.

| Requests | Seats | Planner | Served | Mean travel (min) | Mean wait (min) | Full segments | Time (ms) | Nodes | Node limit hit | More / fewer than FIFO |
|---|---|---|---|---|---|---|---|---|---|---|
| 10 | 1 | FIFO | 10.00 | 15.45 | 3.54 | 64.7 | 0.13 | 0 | 0/20 | 0 / 0 |
| 10 | 1 | Hardest-first | 10.00 | 15.38 | 3.59 | 64.2 | 0.57 | 0 | 0/20 | 0 / 0 |
| 10 | 1 | Branch and Bound | 10.00 | 15.32 | 3.60 | 63.3 | 1.14 | 109 | 0/20 | 0 / 0 |
| 40 | 1 | FIFO | 40.00 | 16.48 | 3.95 | 254.1 | 0.62 | 0 | 0/20 | 0 / 0 |
| 40 | 1 | Hardest-first | 40.00 | 16.60 | 4.31 | 254.6 | 2.59 | 0 | 0/20 | 0 / 0 |
| 40 | 1 | Branch and Bound | 40.00 | 16.53 | 4.27 | 253.6 | 309.99 | 2897217 | 19/20 | 0 / 0 |
| 200 | 1 | FIFO | 189.10 | 30.32 | 11.78 | 1383.6 | 4.02 | 0 | 0/20 | 0 / 0 |
| 200 | 1 | Hardest-first | 186.85 | 31.90 | 13.55 | 1368.1 | 13.32 | 0 | 0/20 | 2 / 13 |
| 200 | 1 | Branch and Bound | 186.85 | 31.90 | 13.55 | 1368.1 | 382.25 | 3000000 | 20/20 | 2 / 13 |
| 200 | 2 | FIFO | 200.00 | 20.64 | 5.66 | 481.8 | 3.14 | 0 | 0/20 | 0 / 0 |
| 200 | 2 | Hardest-first | 200.00 | 21.31 | 6.60 | 497.9 | 11.87 | 0 | 0/20 | 0 / 0 |
| 200 | 2 | Branch and Bound | 200.00 | 21.31 | 6.60 | 497.9 | 273.38 | 3000000 | 20/20 | 0 / 0 |
