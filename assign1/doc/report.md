## Results and Analysis

All experiments were run on a machine equipped with an Intel Core i7-13620H (13th Gen),
featuring 10 physical cores and 16 logical threads, clocked up to 4.9 GHz. The cache
hierarchy consists of 41.6 KB L1d per core, 9.5 MB L2, and 24 MB shared L3.

## Part 1: Performance evaluation of a single core

### Simple vs Line Matrix Multiplication (C++ and Java)

The Line algorithm turns out to be much faster than the Simple algorithm in both languages.
For a 3072×3072 matrix, the Simple algorithm in C++ takes around 167 seconds while the Line
algorithm takes only ~16 seconds, roughly a **10x speedup**.

![Execution Time Simple vs Line](../src/graphs/graph1_execution_time.png) 

This difference comes down to how each algorithm accesses memory. The Simple algorithm (i-j-k order)
accesses matrix B column by column, which is non-sequential in memory since matrices are stored
row-major. This causes a very high number of L1 and L2 cache misses (nearly every access to B
results in a cache miss). The Line algorithm (i-k-j order) instead accesses both B and C
sequentially row by row, dramatically improving **cache locality** and reducing misses by
roughly 18x at the L1 level.

![Cache Misses Simple vs Line](../src/graphs/graph2_cache_misses_simple_line.png)

Both C++ and Java show very similar execution times, which is expected since both are compiled
and share the same memory access paradigm. The GFLOPS comparison confirms this:

![GFLOPS Simple vs Line C++](../src/graphs/graph5_gflops_simple_line_cpp.png)

![GFLOPS Simple vs Line Java](../src/graphs/graph6_gflops_simple_line_java.png)


### Block vs Line Matrix Multiplication (C++)

The Block algorithm further improves on the Line algorithm by dividing the matrices into smaller
submatrices (blocks) that fit better into cache. For large matrices (4096+), it achieves around
**4.5–4.7 GFLOPS** compared to ~3.3 GFLOPS for the Line algorithm, roughly a **35–40% improvement**.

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

Looking at the overview graph, the difference between algorithms is pretty clear: Simple is by far the slowest, Line offers a major improvement through better cache usage, and Block pushes performance further by maximizing
data reuse within the cache hierarchy.

## Part 2.1: Performance evaluation of a multi-core implementation

### Version 1: Parallel Simple Matrix Multiplication

Two parallel implementations of the Simple matrix multiplication were analyzed, both using
4 threads and matrix sizes from 1024×1024 to 3072×3072.

**Incomplete Solution 1** parallelizes the outermost loop (i) using `#pragma omp parallel for`.
This means each thread is responsible for a distinct set of rows of the result matrix C,
with no shared mutable state between threads. This approach is **correct and efficient**:
the work is evenly distributed, cache locality is preserved per thread, and no
synchronization overhead is introduced. The speedup achieved is close to 4x with 4 threads, and 
efficiency stays above 1.0 in some cases. This is consistent with super-linear speedup: when the
matrix is divided among threads, each thread's working set fits better in cache, reducing cache
misses compared to the sequential execution and yielding proportionally higher performance gains.

**Incomplete Solution 2** uses `#pragma omp parallel` to create a team of threads, but then
applies `#pragma omp for` only to the innermost loop (k). This introduces a critical
**race condition**: the variable `temp` is declared outside the parallel region and is
shared between all threads. Multiple threads simultaneously read and write to `temp` for
the same (i, j) pair, producing **incorrect results**, as confirmed by the result matrix
values, which differ from the expected output. Additionally, the parallelization of the
innermost loop introduces significant synchronization overhead at each iteration of the
outer loops, resulting in much lower GFLOPS and poor speedup compared to Solution 1.
This implementation shows that where one puts the OpenMP directives really matters, since
parallelizing the wrong loop level can not only degrade performance but also compromise
correctness.

The same analysis was applied to **Version 2 (Line algorithm)**. Since the Line algorithm
uses an i-k-j loop order and accumulates directly into the result matrix C, parallelizing
the outermost loop (i) with `#pragma omp parallel for` is straightforward and correct, 
each thread operates on independent rows of C. The parallel Line implementation achieves
higher GFLOPS than the parallel Simple implementation, which is consistent with the
single-core results: the Line algorithm has better cache locality to begin with, and
parallelism makes this even more noticeable.

#### GFLOPS
![GFLOPS Version 1](../src/graphs/graph_part2_gflops_v1_simple.png)

#### Speedup
![Speedup Version 1](../src/graphs/graph_part2_speedup_v1_simple.png)

#### Efficiency
![Efficiency Version 1](../src/graphs/graph_part2_efficiency_v1_simple.png)


### Version 2: Parallel Line Matrix Multiplication

Three variants of the parallel Line algorithm were compared, all using 4 threads:

**omp parallel for on i** is the straightforward parallelization of the outermost loop.
Each thread handles a subset of rows independently, with no shared state and excellent
cache locality. This is the best-performing variant, achieving around 12–17 GFLOPS and
a speedup of approximately 3.5–4x with 4 threads.

**omp for simd** attempts to combine thread-level parallelism with SIMD (Single Instruction,
Multiple Data) vectorization. However, in this implementation the two mechanisms interfere
with each other: the SIMD directive applies to the innermost loop (j), while thread
parallelism is applied at a higher level. The result is significantly worse performance
than even the sequential version, with speedup values well below 1.0. This shows that
combining OpenMP threading and SIMD vectorization requires careful consideration, when
applied incorrectly, the overhead introduced outweighs any potential benefit.

**omp parallel for collapse(2) + atomic** flattens the two outermost loops (i and k) into
a single parallel loop using `collapse(2)`, and uses `atomic` to protect the accumulation
into C. While the results are correct and the speedup is close to 4x, the GFLOPS are
significantly lower (~1.57) than the simple parallel for variant. This is because the
`atomic` directive serializes the accumulation step, introducing substantial overhead
that negates the benefit of parallelizing across more iterations.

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

To test how well each variant scales, we ran all three with a fixed 8192x8192 matrix and varied 
the number of threads from 4 to 24.

**omp parallel for on i** scales well up to 16 threads, achieving a peak of approximately
23 GFLOPS and a speedup of ~7x. Beyond 16 threads, performance degrades, at 20 and 24
threads, GFLOPS drop to ~20 and ~19 respectively. This is expected: the test machine has
16 physical cores, so threads beyond 16 must share cores, introducing context-switching
overhead and reducing the benefit of additional parallelism. The efficiency drops
consistently with more threads, which is consistent with Amdahl's Law, the sequential
fraction of the workload becomes the bottleneck as more threads are added.

**omp parallel for + simd** performs well with 4 threads (~4.8 GFLOPS) but degrades
dramatically from 8 threads onwards, reaching near-zero GFLOPS at 16+ threads. This
anomalous behaviour is caused by the conflict between thread-level parallelism and SIMD
vectorization: as more threads compete for SIMD execution units, contention increases
and performance collapses. Speedup values well below 1.0 make it clear this combination 
just doesn't work well here. This variant is clearly not suitable for
multi-threaded scaling.

**omp parallel for + collapse(2) + atomic** shows a different scaling pattern: GFLOPS
increase steadily from ~1.58 at 4 threads to ~3.08 at 16 threads, then plateau at
~3.06–3.08 for 20 and 24 threads. The speedup reaches approximately 7.8x at 16 threads
and remains stable beyond that. While this variant scales in terms of speedup, its
absolute GFLOPS are much lower than the simple parallel for variant due to the serialization
overhead of `atomic`. The plateau beyond 16 threads further confirms the hardware limit
of the test machine.

### GFLOPS
![GFLOPS Scalability](../src/graphs/graph_part2_gflops_scalability.png)

### Speedup
![Speedup Scalability](../src/graphs/graph_part2_speedup_scalability.png)

## Conclusions

Overall, both parts of the project show the importance of memory access patterns and 
parallelization strategy in achieving high performance.

In Part 1, the transition from the Simple to the Line algorithm yielded a ~10x speedup
on a single core, just by accessing memory in a smarter way. The Block algorithm pushed
performance further by maximizing data reuse within the L1/L2 cache hierarchy, with block
size 512 offering the best balance for the target hardware.

In Part 2, parallelization with OpenMP provided significant additional speedups, but the
results also highlight the pitfalls of incorrect parallel implementations. Incomplete
Solution 2 illustrates how a race condition can silently corrupt results while still
appearing to run. The SIMD experiments show that combining vectorization with thread
parallelism requires careful design, as the two can actually get in each other's way.
The scalability tests also show that adding more threads stops helping once you go
past the number of physical cores, which lines up with what Amdahl's Law predicts.

Overall, the best performance was achieved by combining the Line algorithm's cache-friendly
access pattern with straightforward outer-loop parallelization (`#pragma omp parallel for`
on the i loop), which is correct, fast, and scales well until it hits the hardware limit.