#!/bin/bash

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

echo "Part 2.2 - Version 2 - Scalability with thread count (size=8192)"
echo

for op in 3 4 5; do
    case $op in
        3) echo "Op 3: omp parallel for on i" ;;
        4) echo "Op 4: omp parallel for + simd" ;;
        5) echo "Op 5: omp parallel for + collapse(2) + atomic" ;;
    esac
    echo

    echo "Threads: 1"
    t1_output=$(./MatrixProductOMP $op 8192 1)
    t1=$(echo "$t1_output" | get_time)
    echo "$t1_output"
    echo "T1: $t1 s"
    echo

    for threads in 4 8 12 16 20 24; do
        echo "Threads: $threads"
        tp_output=$(./MatrixProductOMP $op 8192 $threads)
        tp=$(echo "$tp_output" | get_time)
        echo "$tp_output"
        calc_metrics $t1 $tp $threads
        echo
    done
done

} 2>&1 | tee results_part2.2_run_${run}.txt
done