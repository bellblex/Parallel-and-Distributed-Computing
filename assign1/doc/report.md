## Results and Analysis

## Part 1: Performance evaluation of a single core

### Simple vs Line Matrix Multiplication (C++ and Java)

The Line algorithm is significantly faster than the Simple algortithm across both languages.
For a 3072×3072 matrix, the Simple algorithm in C++ takes around 167 seconds while the Line
algorithm takes only ~16 seconds, roughly a **10x speedup**.

![Execution Time Simple vs Line](../src/graphs/graph1_execution_time.png) 

This difference is explained by **memory access patterns**. The Simple algorithm (i-j-k order)
accesses matrix B column by column, which is non-sequential in memory since matrices are stored
row-major. This causes a very high number of L1 and L2 cache misses (nearly every access to B
results in a cache miss). The Line algorithm (i-k-j order) instead accesses both B and C
sequentially row by row, dramatically improving **cache locality** and reducing misses by
roughly 18x at the L1 level.

![Cache Misses Simple vs Line](../src/graphs/graph2_cache_misses_simple_line.png)

Both C++ and Java show very similar execution times, which is expected since both are compiled
and share the same memory access paradigm. The GFLOPS comparison confirms this:

![GFLOPS Simple vs Line C++](../src/graphs/graph5_gflops_simple_line_cpp.png)

![GFLOPS Line vs Block](../src/graphs/graph7_gflops_line_block.png)


### Block vs Line Matrix Multiplication (C++)

The Block algorithm further improves on the Line algorithm by dividing the matrices into smaller
submatrices (blocks) that fit better into cache. For large matrices (4096+), it achieves around
**4.5–4.7 GFLOPS** compared to ~3.3 GFLOPS for the Line algorithm — roughly a **35–40% improvement**.

![GFLOPS Line vs Block](../src/graphs/graph7_gflops_line_block.png)

The key insight is that by working on blocks, more data stays in L1/L2 cache during computation,
reducing the need to fetch data from slower memory levels. This is visible in the cache miss counts:

![L1 Misses Line vs Block](../src/graphs/graph3_l1_misses_line_block.png)

![L2 Misses Line vs Block](../src/graphs/graph4_l2_misses_line_block.png)

Regarding block size, the results show that **block size 512 performs best** overall. This is because:
- Block 128 (128×128 × 8 bytes = 128KB) fills most of the L1 cache but doesn't fully exploit the L2 cache;
- Block 256 (512KB) and Block 512 (2MB) make better use of the L2 cache, reducing misses at that level;
- Block 512 achieves the best balance, keeping the most data reusable in cache per computation cycle.

Going beyond 512 (e.g. 1024) would start spilling into L3 cache, which is shared and slower,
so it would likely hurt performance.

### Overall Performance Overview

![GFLOPS All](../src/graphs/graph8_gflops_all.png)

The overview graph summarizes the progression clearly: Simple is by far the slowest, Line offers
a major improvement through better cache usage, and Block pushes performance further by maximizing
data reuse within the cache hierarchy.

## Part 2.1: Performance evaluation of a multi-core implementation

### Version 1: Parallel Simple Matrix Multiplication

TER EM ATENCAO: Version 1 - Incomplete Solution 2 (omp parallel + omp for on k)  -- as matrizes sao diferentes: preciso explicar 

#### GFLOPS
![GFLOPS Version 1](../src/graphs/graph_part2_gflops_v1_simple.png)

#### Speedup
![Speedup Version 1](../src/graphs/graph_part2_speedup_v1_simple.png)

#### Efficiency
![Efficiency Version 1](../src/graphs/graph_part2_efficiency_v1_simple.png)


### Version 2: Parallel Line Matrix Multiplication

#### GFLOPS
![GFLOPS Version 2](../src/graphs/graph_part2_gflops_v2_line.png)

#### Speedup
![Speedup Version 2](../src/graphs/graph_part2_speedup_v2_line.png)

#### Efficiency
![Efficiency Version 2](../src/graphs/graph_part2_efficiency_v2_line.png)

## Part 2.2: Version 2 Scalability with Thread Count (8192×8192)

> **Note:** Due to excessive execution times (2h+ per run), 24-thread measurements 
> were only collected for Runs 1 and 2. All graphs use the average of available 
> runs for each data point.

### GFLOPS
![GFLOPS Scalability](../src/graphs/graph_part2_gflops_scalability.png)

### Speedup
![Speedup Scalability](../src/graphs/graph_part2_speedup_scalability.png)