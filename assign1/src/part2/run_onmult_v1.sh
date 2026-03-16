#!/bin/bash

g++ -O2 -fopenmp -o MatrixProductParallel MatrixProductParallel.cpp
g++ -O2 -fopenmp -o MatrixProductOMP MatrixProductOMP.cpp

for run in 1 2 3 4 5 6; do

{
echo "RUN $run"
echo

echo "Part 2.1 - Parallel Matrix Multiplication-our implementation"
echo "Parallel Implementation of OnMult"
echo

for size in 1024 1536 2048 2560 3072; do
    ./MatrixProductParallel 1 $size 4
    echo
done


echo "Part 2.1 - Parallel Matrix Multiplication-V1"
echo "1st Parallel Implementation of V1 (omp parallel for on i)"
echo

for size in 1024 1536 2048 2560 3072; do
    ./MatrixProductOMP 1 $size 4
    echo
done

echo "2nd Parallel Implementation of V1 (omp parallel + omp for on k)"
echo

for size in 1024 1536 2048 2560 3072; do
    ./MatrixProductOMP 2 $size 4
    echo
done

} 2>&1 | tee results_onmult_v1_run_${run}.txt

done