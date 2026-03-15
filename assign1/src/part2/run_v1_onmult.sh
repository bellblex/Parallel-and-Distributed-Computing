#!/bin/bash

g++ -O2 -fopenmp -o MatrixProductOMP MatrixProductOMP.cpp

{
echo "Part 2.1 - Parallel Matrix Multiplication"

echo "1st Parallel Implementation of Simple (omp parallel for on i)"
for size in 1024 1536 2048 2560 3072; do
    ./MatrixProductOMP 1 $size 4
done

echo "2nd Parallel Implementation of Simple (omp parallel + omp for on k)"
for size in 1024 1536 2048 2560 3072; do
    ./MatrixProductOMP 2 $size 4
done

} 2>&1 | tee results_v1_onmult3.txt