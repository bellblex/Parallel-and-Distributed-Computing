#!/bin/bash

g++ -O2 -fopenmp -o MatrixProductParallel MatrixProductParallel.cpp

{
echo "Part 2.1 - Parallel Matrix Multiplication-our code"

echo "Parallel Implementation of Simple Mult"
for size in 1024 1536 2048 2560 3072; do
    ./MatrixProductParallel 1 $size 4
done

echo "Parallel Implementation of Line Mult"
for size in 1024 1536 2048 2560 3072; do
    ./MatrixProductParallel 2 $size 4
done

} 2>&1 | tee results_MPparallel1.txt