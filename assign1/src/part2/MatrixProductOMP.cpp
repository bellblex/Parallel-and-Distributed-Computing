#include <stdio.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <omp.h>

using namespace std;


//funcoes auxiliares
static void print_result(double *C, int n) {
    cout << "Result matrix: ";
    for (int j = 0; j < min(10, n); j++) {
        cout << C[j] << " ";
    }
    cout << endl;
}

//op1
//implementação paralela do Simple
//paraleliza o loop exterior (i): cada thread trata linhas diferentes
void OnMultParallel1(int m_ar, int num_threads,  bool print_sample = true){
    double *pha, *phb, *phc;

    double time_seq_start = omp_get_wtime(); 
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(int i = 0; i < m_ar; i++){
        for(int j = 0; j < m_ar; j++){
            int k = i * m_ar + j;
            pha[k] = 1.0;
            phb[k] = (double)(i + 1);
            phc[k] = 0.0;
        }
    }
    double time_seq_end = omp_get_wtime(); //sequencial
    double time_seq = time_seq_end - time_seq_start;

    omp_set_num_threads(num_threads);
    double time_par_start =  omp_get_wtime(); //paralelo

    #pragma omp parallel for
    for (int i = 0; i < m_ar; i++){
        for (int j = 0; j < m_ar; j++){
            double temp = 0;
            for (int k = 0; k < m_ar; k++){
                temp += pha[i * m_ar + k] * phb[k * m_ar + j];
            }
            phc[i * m_ar + j] = temp;
        }
    }

    double time_par_end =  omp_get_wtime();//paralelo
    double time_par = time_par_end - time_par_start;

    double time_total = time_par + time_seq;
    double s = time_seq/time_total;
    double speedup = 1.0/(s+(1.0-s)/num_threads);
    double gflops = (2.0 * m_ar * m_ar * m_ar) / (time_par * 1e9);

    cout << "Result matrix: " << endl;
    for (int j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;

    if (print_sample) {
        print_result(C, n);
        cout << "Time: " << time_sec << " s" << endl;
        cout << "GFLOPS: " << calc_gflops(n, time_sec) << endl;
    }

    cout << "Sequential time: " << time_seq << " segundos" << endl;
    cout << "Parallel time: " << time_par << " segundos" << endl;
    cout << "GFlops: " << gflops   << endl;
    cout << "Speedup: " << speedup << " for p= " << num_threads << endl;

    free(pha);
    free(phb);
    free(phc);
}

//op2
// implementação paralela do Simple
// paraleliza o loop interior (k) - tem race condition na variável temp

void OnMultParallel2(int m_ar, int num_threads,bool print_sample = true){
    double *pha, *phb, *phc;

    double time_seq_start = omp_get_wtime();
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(int i = 0; i < m_ar; i++){
        for(int j = 0; j < m_ar; j++){
            int k = i * m_ar + j;
            pha[k] = 1.0;
            phb[k] = (double)(i + 1);
            phc[k] = 0.0;
        }
    }

    double time_seq_end = omp_get_wtime();
    double time_seq = time_seq_end - time_seq_start;

    omp_set_num_threads(num_threads);
    double time_par_start = omp_get_wtime();

    #pragma omp parallel
    for(int i = 0; i < m_ar; i++){
        for(int j = 0; j < m_ar; j++){
            double temp = 0;
            #pragma omp for
            for(int k = 0; k < m_ar; k++){
                temp += pha[i * m_ar + k] * phb[k * m_ar + j];
            }
            phc[i * m_ar + j] = temp;
        }
    }
    double time_par_end = omp_get_wtime();
    double time_par = time_par_end - time_par_start;

    double time_total = time_par + time_seq;
    double s = time_seq/time_total;
    double speedup = 1.0/(s+(1.0-s)/num_threads);
    double gflops = (2.0 * m_ar * m_ar * m_ar) / (time_par * 1e9);

    cout << "Result matrix: " << endl;
    for (int j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;
    

    cout << "Sequential time: " << time_seq << " segundos" << endl;
    cout << "Parallel time: " << time_par << " segundos" << endl;
    cout << "GFlops: " << gflops   << endl;
    cout << "Speedup: " << speedup << " for p= " << num_threads << endl;

    free(pha);
    free(phb);
    free(phc);
}

//op3
//Implementação paralela do Line
//paraleliza o loop exterior (i) - cada thread trata linhas diferentes
 void OnMultLineParallel(int m_ar, int num_threads, bool print_sample = true){
     double *pha, *phb, *phc;

     double time_seq_start = omp_get_wtime();
     pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
     phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
     phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

     for(int i = 0; i < m_ar; i++){
         for(int j = 0; j < m_ar; j++){
             int k = i * m_ar + j;
             pha[k] = 1.0;
             phb[k] = (double) i + 1;
             phc[k] = 0.0;
         }
     }
     double time_seq_end = omp_get_wtime();
     double time_seq = time_seq_end - time_seq_start;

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

     double time_total = time_par + time_seq;
     double s = time_seq/time_total;
     double speedup = 1.0/(s+(1.0-s)/num_threads);
     double gflops = (2.0 * m_ar * m_ar * m_ar) / (time_par * 1e9);

     cout << "Result matrix: " << endl;
     for (int j = 0; j < min(10, m_ar); j++)
         cout << phc[j] << " ";
     cout << endl;

     cout << "Sequential time: " << time_seq << " segundos" << endl;
     cout << "Parallel time: " << time_par << " segundos" << endl;
     cout << "GFlops: " << gflops   << endl;
     cout << "Speedup: " << speedup << " for p= " << num_threads << endl;

     free(pha);
     free(phb);
     free(phc);
}

//op 4
// versão 2 da implementação paralela do Line -> simd
double OnMultLineParallelSimd(int n, int num_threads, bool print_sample = true) {
    double *A = (double*) malloc((size_t)n * n * sizeof(double));
    double *B = (double*) malloc((size_t)n * n * sizeof(double));
    double *C = (double*) malloc((size_t)n * n * sizeof(double));

    init_matrices(A, B, C, n);

    omp_set_num_threads(num_threads);

    double start = omp_get_wtime();

    #pragma omp parallel for
    for (int i = 0; i < n; i++) {
        int iRowA = i * n;
        int iRowC = i * n;
        for (int k = 0; k < n; k++) {
            double a = A[iRowA + k];
            int kRowB = k * n;

            #pragma omp simd
            for (int j = 0; j < n; j++) {
                C[iRowC + j] += a * B[kRowB + j];
            }
        }
    }

    double end = omp_get_wtime();
    double time_sec = end - start;

    if (print_sample) {
        print_result(C, n);
        cout << "Time: " << time_sec << " s" << endl;
        cout << "GFLOPS: " << calc_gflops(n, time_sec) << endl;
    }

    free(A); free(B); free(C);
    return time_sec;
}

//op 5
// versão 2 da implementação paralela do Line -> collapse(2)
double OnMultLineParallelCollapse2(int n, int num_threads, bool print_sample = true) {
    double *A = (double*) malloc((size_t)n * n * sizeof(double));
    double *B = (double*) malloc((size_t)n * n * sizeof(double));
    double *C = (double*) malloc((size_t)n * n * sizeof(double));

    init_matrices(A, B, C, n);

    omp_set_num_threads(num_threads);

    double start = omp_get_wtime();

    #pragma omp parallel for collapse(2)
    for (int i = 0; i < n; i++) {
        for (int k = 0; k < n; k++) {
            double a = A[i * n + k];
            int kRowB = k * n;
            int iRowC = i * n;
            for (int j = 0; j < n; j++) {
                #pragma omp atomic
                C[iRowC + j] += a * B[kRowB + j];
            }
        }
    }

    double end = omp_get_wtime();
    double time_sec = end - start;

    if (print_sample) {
        print_result(C, n);
        cout << "Time: " << time_sec << " s" << endl;
        cout << "GFLOPS: " << calc_gflops(n, time_sec) << endl;
    }

    free(A); free(B); free(C);
    return time_sec;
}

static double run_op(int op, int n, int threads, bool print_sample = true) {
    switch (op) {
        case 1: return OnMultParallel1(n, threads, print_sample);
        case 2: return OnMultParallel2(n, threads, print_sample);
        case 3: return OnMultLineParallel(n, threads, print_sample);
        case 4: return OnMultLineParallelSimd(n, threads, print_sample);
        case 5: return OnMultLineParallelCollapse2(n, threads, print_sample);
        default:
            cerr << "Invalid op." << endl;
            exit(1);
    }
}

int main(int argc, char *argv[])
{
    if (argc < 4) {
        cout << "Usage: ./MatrixProductOMP <op> <size> <threads>" << endl;
        cout << "  op: 1=OnMultParallel1, 2=OnMultParallel2, 3=OnMultLineParallel" << endl;
        return 1;
    }

    int op = atoi(argv[1]);
    int matrix_size = atoi(argv[2]);
    int num_threads = atoi(argv[3]);

    cout << "Dimensions: " << matrix_size << endl;
    cout << "Threads: " << num_threads << endl;

    switch (op) {
        case 1:
            OnMultParallel1(matrix_size, num_threads);
            break;
        case 2:
            OnMultParallel2(matrix_size, num_threads);
            break;
        case 3:
            OnMultLineParallel(matrix_size, num_threads);
            break;
        default:
            cout << "Invalid op. Use 1, 2 or 3." << endl;
            return 1;
    }

    return 0;
}