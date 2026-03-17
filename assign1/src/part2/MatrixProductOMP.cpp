#include <stdio.h>
#include <stdlib.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <omp.h>
#include <algorithm>

using namespace std;

static void matrices_initialization(double *pha, double *phb, double *phc, int m_ar) {
    for (int i = 0; i < m_ar; i++) {
        for (int j = 0; j < m_ar; j++) {
            int k = i * m_ar + j;
            pha[k] = 1.0;
            phb[k] = (double)(i + 1);
            phc[k] = 0.0;
        }
    }
}

static void print_result(double *phc, int m_ar) {
    cout << "Result matrix: ";
    for (int j = 0; j < min(10, m_ar); j++) {
        cout << phc[j] << " ";
    }
    cout << endl;
}

static double gflops(int m_ar, double time_par) {
    return (2.0 * m_ar * m_ar * m_ar) / (time_par * 1e9);
}

//1ª implementação paralela do Simple
//paraleliza o loop exterior (i): cada thread trata linhas diferentes
double OnMultParallel1(int m_ar, int num_threads, bool print = true) {
    double *pha, *phb, *phc;
    double time_seq_start = omp_get_wtime(); 
    
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    matrices_initialization(pha, phb, phc, m_ar);

    double time_seq_end = omp_get_wtime();
    double time_seq = time_seq_end - time_seq_start;

    omp_set_num_threads(num_threads);
    double time_par_start = omp_get_wtime();

    #pragma omp parallel for
    for (int i = 0; i < m_ar; i++){
        for (int j = 0; j < m_ar; j++){
            double temp = 0.0;
            for (int k = 0; k < m_ar; k++){
                temp += pha[i * m_ar + k] * phb[k * m_ar + j];
            }
            phc[i * m_ar + j] = temp;
        }
    }

    double time_par_end = omp_get_wtime();
    double time_par = time_par_end - time_par_start;

    if (print) {
        print_result(phc, m_ar);
        cout << "Sequential time: " << time_seq << " segundos" << endl;
        cout << "Parallel time: " << time_par << " segundos" << endl;
        cout << "GFLOPS: " << gflops(m_ar, time_par) << endl;
    }

    free(pha); 
    free(phb); 
    free(phc);
    return time_par;
}

// 2ª implementação paralela do Simple
// paraleliza o loop interior (k) - tem race condition na variável temp
double OnMultParallel2(int m_ar, int num_threads, bool print = true) {
    double *pha, *phb, *phc;

    double time_seq_start = omp_get_wtime();
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    matrices_initialization(pha, phb, phc, m_ar);
    
    double time_seq_end = omp_get_wtime();
    double time_seq = time_seq_end - time_seq_start;

    omp_set_num_threads(num_threads);
    double time_par_start = omp_get_wtime();

    #pragma omp parallel
    {
        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_ar; j++) {
                double temp = 0.0;
                #pragma omp for
                for (int k = 0; k < m_ar; k++) {
                    temp += pha[i * m_ar + k] * phb[k * m_ar + j];
                }

                phc[i * m_ar + j] = temp;
            }
        }
    }

    double time_par_end = omp_get_wtime();
    double time_par = time_par_end - time_par_start;

    if (print) {
        print_result(phc, m_ar);
        cout << "Sequential time: " << time_seq << " segundos" << endl;
        cout << "Parallel time: " << time_par << " segundos" << endl;
        cout << "GFLOPS: " << gflops(m_ar, time_par) << endl;
    }

    free(pha); 
    free(phb); 
    free(phc);
    return time_par;
}

// 3ª Implementação paralela do Line
// paraleliza o loop exterior (i) - cada thread trata linhas diferentes
double OnMultLineParallel(int m_ar, int num_threads, bool print = true) {
    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    matrices_initialization(pha, phb, phc, m_ar);

    omp_set_num_threads(num_threads);
    double time_par_start = omp_get_wtime();

    #pragma omp parallel for
    for (int i = 0; i < m_ar; i++) {
        int iRowA = i * m_ar;
        int iRowC = i * m_ar;
        for (int k = 0; k < m_ar; k++) {
            double a = pha[iRowA + k];
            int kRowB = k * m_ar;
            for (int j = 0; j < m_ar; j++) {
                phc[iRowC + j] += a * phb[kRowB + j];
            }
        }
    }

    double time_par_end = omp_get_wtime();
    double time_par = time_par_end - time_par_start;

    if (print) {
        print_result(phc, m_ar);
        cout << "Parallel time: " << time_par << " segundos" << endl;
        cout << "GFLOPS: " << gflops(m_ar, time_par) << endl;
    }

    free(pha); 
    free(phb); 
    free(phc);
    return time_par;
}
// 4ª Implementação paralela do Line com for simd
double OnMultLineParallelSimd(int m_ar, int num_threads, bool print = true) {
    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    matrices_initialization(pha, phb, phc, m_ar);

    omp_set_num_threads(num_threads);
    double time_par_start = omp_get_wtime();

    #pragma omp parallel
    {
        for (int i = 0; i < m_ar; i++) {
            int iRowA = i * m_ar;
            int iRowC = i * m_ar;

            for (int k = 0; k < m_ar; k++) {
                double a = pha[iRowA + k];
                int kRowB = k * m_ar;

                #pragma omp for simd
                for (int j = 0; j < m_ar; j++) {
                    phc[iRowC + j] += a * phb[kRowB + j];
                }
            }
        }
    }

    double time_par_end = omp_get_wtime();
    double time_par = time_par_end - time_par_start;

    if (print) {
        print_result(phc, m_ar);
        cout << "Parallel time: " << time_par << " segundos" << endl;
        cout << "GFLOPS: " << gflops(m_ar, time_par) << endl;
    }

    free(pha);
    free(phb);
    free(phc);
    return time_par;
}

// 5ª Implementação paralela do Line com collapse(2)
double OnMultLineParallelCollapse2(int m_ar, int num_threads, bool print = true) {
    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    matrices_initialization(pha, phb, phc, m_ar);

    omp_set_num_threads(num_threads);
    double time_par_start = omp_get_wtime();

    #pragma omp parallel for collapse(2)
    for (int i = 0; i < m_ar; i++) {
        for (int k = 0; k < m_ar; k++) {
            double a = pha[i * m_ar + k];
            int kRowB = k * m_ar;
            int iRowC = i * m_ar;
            for (int j = 0; j < m_ar; j++) {
                #pragma omp atomic
                phc[iRowC + j] += a * phb[kRowB + j];
            }
        }
    }

    double time_par_end = omp_get_wtime();
    double time_par = time_par_end - time_par_start;

    if (print) {
        print_result(phc, m_ar);
        cout << "Parallel time: " << time_par << " segundos" << endl;
        cout << "GFLOPS: " << gflops(m_ar, time_par) << endl;
    }

    free(pha); 
    free(phb); 
    free(phc);
    return time_par;
}

static double options(int op, int n, int threads, bool print = true) {
    switch (op) {
        case 1: 
            return OnMultParallel1(n, threads, print);
        case 2: 
            return OnMultParallel2(n, threads, print);
        case 3: 
            return OnMultLineParallel(n, threads, print);
        case 4: 
            return OnMultLineParallelSimd(n, threads, print);
        case 5: 
            return OnMultLineParallelCollapse2(n, threads, print);
        default:
            cerr << "Invalid op." << endl;
            exit(1);
    }
}

int main(int argc, char *argv[]) {
    if (argc < 4) {
        cout << "Usage: ./MatrixProductOMP <op> <size> <threads>\n";
        cout << "op:\n";
        cout << "  1 = Version1 incomplete solution 1\n";
        cout << "  2 = Version1 incomplete solution 2\n";
        cout << "  3 = Version2 parallel\n";
        cout << "  4 = Version2 parallel + simd\n";
        cout << "  5 = Version2 parallel + collapse(2)\n";
        return 1;
    }

    int op = atoi(argv[1]);
    int n = atoi(argv[2]);
    int threads = atoi(argv[3]);

    cout << fixed << setprecision(6);
    cout << "Dimensions: " << n << endl;
    cout << "Threads: " << threads << endl;
    cout << "Operation: " << op << endl;

    double tp = options(op, n, threads, true);
    double t1 = options(op, n, 1, false);

    double speedup_value = t1 / tp;
    double efficiency = speedup_value / threads;
    double gflops_value = gflops(n, tp);

    cout << "GFLOPS: " << gflops_value << endl;
    cout << "Speedup: " << speedup_value << endl;
    cout << "Efficiency: " << efficiency << endl;

    return 0;
}