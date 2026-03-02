#!/bin/bash
EVENTS="mem_load_retired.l1_miss,mem_load_retired.l2_miss"

g++ -O2 -g -o matrixproduct matrixproduct.cpp

# javac MatrixProduct.java

{
echo "1-OnMult" 
for size in 1024 1536 2048 2560 3072; do
    perf stat -e $EVENTS ./matrixproduct 1 $size
done

echo "2-OnMultLine"
for size in 1024 1536 2048 2560 3072 4096 6144 8192 10240; do
    perf stat -e $EVENTS ./matrixproduct 2 $size
done

echo "3-OnMultBlock"
for bkSize in 128 256 512; do
    for size in 4096 6144 8192 10240; do
        perf stat -e $EVENTS ./matrixproduct 3 $size $bkSize
    done
done

# echo "Java"

# echo "1-OnMult"
# for size in 1024 1536 2048 2560 3072; do
#     perf stat -e $EVENTS java MatrixProduct 1 $size
# done

# echo "2-OnMultLine"
# for size in 1024 1536 2048 2560 3072; do
#     perf stat -e $EVENTS java MatrixProduct 2 $size
# done

} 

2>&1 | tee results1.txt