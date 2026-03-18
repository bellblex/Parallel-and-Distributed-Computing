#!/bin/bash

g++ -O2 -fopenmp -o MatrixProductParallel MatrixProductParallel.cpp
g++ -O2 -fopenmp -o MatrixProductOMP MatrixProductOMP.cpp

get_time() {
    grep "^Time:" | awk '{print $2}'
}

calc_metrics() {
    local t1=$1
    local tp=$2
    local threads=$3
    awk -v t1="$t1" -v tp="$tp" -v p="$threads" 'BEGIN {
        speedup = t1 / tp
        efficiency = speedup / p
        printf "Speedup: %.6f\nEfficiency: %.6f\n", speedup, efficiency
    }'
}

for run in 1 2 3 4 5 6; do
{
echo "RUN $run"
echo

echo "Part 2.1 - Parallel OnMult - Our Implementation"
echo
for size in 1024 1536 2048 2560 3072; do
    echo "Size: $size"

    t1_output=$(./MatrixProductParallel 1 $size 1)
    t1=$(echo "$t1_output" | get_time)

    echo "Threads: 4"
    tp_output=$(./MatrixProductParallel 1 $size 4)
    tp=$(echo "$tp_output" | get_time)
    echo "$tp_output"
    calc_metrics $t1 $tp 4
    echo
done

echo "Part 2.1 - Parallel OnMultLine - Our Implementation"
echo
for size in 1024 1536 2048 2560 3072; do
    echo "Size: $size"

    t1_output=$(./MatrixProductParallel 2 $size 1)
    t1=$(echo "$t1_output" | get_time)

    echo "Threads: 4"
    tp_output=$(./MatrixProductParallel 2 $size 4)
    tp=$(echo "$tp_output" | get_time)
    echo "$tp_output"
    calc_metrics $t1 $tp 4
    echo
done

echo
echo "Part 2.1 - Version 1 - Incomplete Solution 1 (omp parallel for on i)"
echo
for size in 1024 1536 2048 2560 3072; do
    echo "Size: $size"

    t1_output=$(./MatrixProductOMP 1 $size 1)
    t1=$(echo "$t1_output" | get_time)

    echo "Threads: 4"
    tp_output=$(./MatrixProductOMP 1 $size 4)
    tp=$(echo "$tp_output" | get_time)
    echo "$tp_output"
    calc_metrics $t1 $tp 4
    echo
done

echo
echo "Part 2.1 - Version 1 - Incomplete Solution 2 (omp parallel + omp for on k)"
echo
for size in 1024 1536 2048 2560 3072; do
    echo "Size: $size"

    t1_output=$(./MatrixProductOMP 2 $size 1)
    t1=$(echo "$t1_output" | get_time)

    echo "Threads: 4"
    tp_output=$(./MatrixProductOMP 2 $size 4)
    tp=$(echo "$tp_output" | get_time)
    echo "$tp_output"
    calc_metrics $t1 $tp 4
    echo
done

echo
echo "Part 2.1 - Version 2 - Parallel (omp parallel for on i)"
echo
for size in 1024 1536 2048 2560 3072; do
    echo "Size: $size"

    t1_output=$(./MatrixProductOMP 3 $size 1)
    t1=$(echo "$t1_output" | get_time)

    echo "Threads: 4"
    tp_output=$(./MatrixProductOMP 3 $size 4)
    tp=$(echo "$tp_output" | get_time)
    echo "$tp_output"
    calc_metrics $t1 $tp 4
    echo
done

echo
echo "Part 2.1 - Version 2 - Parallel + SIMD (omp for simd on j)"
echo
for size in 1024 1536 2048 2560 3072; do
    echo "Size: $size"

    t1_output=$(./MatrixProductOMP 4 $size 1)
    t1=$(echo "$t1_output" | get_time)

    echo "Threads: 4"
    tp_output=$(./MatrixProductOMP 4 $size 4)
    tp=$(echo "$tp_output" | get_time)
    echo "$tp_output"
    calc_metrics $t1 $tp 4
    echo
done

echo
echo "Part 2.1 - Version 2 - Parallel + collapse(2) + atomic"
echo
for size in 1024 1536 2048 2560 3072; do
    echo "Size: $size"

    t1_output=$(./MatrixProductOMP 5 $size 1)
    t1=$(echo "$t1_output" | get_time)

    echo "Threads: 4"
    tp_output=$(./MatrixProductOMP 5 $size 4)
    tp=$(echo "$tp_output" | get_time)
    echo "$tp_output"
    calc_metrics $t1 $tp 4
    echo
done

} 2>&1 | tee results_run_part2.1_${run}.txt
done