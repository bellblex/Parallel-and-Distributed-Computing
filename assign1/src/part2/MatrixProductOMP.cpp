#include <stdio.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <omp.h>
#include <cstring> 

using namespace std;

//1ª implementação paralela do Simple
//paraleliza o loop exterior (i): cada thread trata linhas diferentes

void OnMultParallel1(int m_ar, int num_threads){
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
double time_par_start = omp_get_wtime();

#pragma omp parallel for
for (int i = 0; i < m_ar; i++){
    int iRowA = i * m_ar;
    int iRowC = i * m_ar;
    for (int k = 0; k < m_ar; k++){
        double a = pha[iRowA + k];
        int kRowB = k * m_ar;
        for (int j = 0; j < m_ar; j++){
            phc[iRowC + j] += a * phb[kRowB + j];
        }
    }
}

double time_par_end = omp_get_wtime();
double time_par = time_par_end - time_par_start;

memset(phc, 0, m_ar * m_ar * sizeof(double));

omp_set_num_threads(1);
double time_serial_start = omp_get_wtime();

#pragma omp parallel for
for (int i = 0; i < m_ar; i++){
    int iRowA = i * m_ar;
    int iRowC = i * m_ar;
    for (int k = 0; k < m_ar; k++){
        double a = pha[iRowA + k];
        int kRowB = k * m_ar;
        for (int j = 0; j < m_ar; j++){
            phc[iRowC + j] += a * phb[kRowB + j];
        }
    }
}

double time_serial_end = omp_get_wtime();
double time_serial = time_serial_end - time_serial_start;

double speedup = time_serial / time_par;
double efficiency = (speedup / num_threads) * 100.0;
double gflops = (2.0 * m_ar * m_ar * m_ar) / (time_par * 1e9);
    

    cout << "Result matrix: " << endl;
    for (int j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;

    cout << "Sequential time: " << time_seq << " segundos" << endl;
    cout << "Parallel time: " << time_par << " segundos" << endl;
    cout << "GFlops: " << gflops   << endl;
    cout << "Speedup: " << speedup << " for p= " << num_threads << endl;
    cout << "Efficiency: " << efficiency << endl; 


    free(pha);
    free(phb);
    free(phc);
}

// 2ª implementação paralela do Simple
// paraleliza o loop interior (k) - tem race condition na variável temp

void OnMultParallel2(int m_ar, int num_threads){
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

    double speedup = time_seq / time_par;
    double efficiency = (speedup/num_threads) * 100.0;
    double gflops = (2.0 * m_ar * m_ar * m_ar) / (time_par * 1e9);
    

    cout << "Result matrix: " << endl;
    for (int j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;

    cout << "Sequential time: " << time_seq << " segundos" << endl;
    cout << "Parallel time: " << time_par << " segundos" << endl;
    cout << "GFlops: " << gflops   << endl;
    cout << "Speedup: " << speedup << " for p= " << num_threads << endl;
    cout << "Efficiency: " << efficiency << endl; 

    free(pha);
    free(phb);
    free(phc);
}

// //Implementação paralela do Line
// //paraleliza o loop exterior (i) - cada thread trata linhas diferentes
// void OnMultLineParallel(int m_ar, int num_threads){

//     double *pha, *phb, *phc;

//     double time_seq_start = omp_get_wtime();
//     pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
//     phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
//     phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

//     for(int i = 0; i < m_ar; i++){
//         for(int j = 0; j < m_ar; j++){
//             int k = i * m_ar + j;
//             pha[k] = 1.0;
//             phb[k] = (double) i + 1;
//             phc[k] = 0.0;
//         }
//     }
//     double time_seq_end = omp_get_wtime();
//     double time_seq = time_seq_end - time_seq_start;

//     omp_set_num_threads(num_threads);
//     double time_par_start = omp_get_wtime();

//     #pragma omp parallel for
//     for (int i = 0; i < m_ar; i++) {
//         int iRowA = i * m_ar;
//         int iRowC = i * m_ar;
//         for (int k = 0; k < m_ar; k++) {
//             double a = pha[iRowA + k];
//             int kRowB = k * m_ar;
//             for (int j = 0; j < m_ar; j++) {
//                 phc[iRowC + j] += a * phb[kRowB + j];
//             }
//         }
//     }

//     double time_par_end = omp_get_wtime();
//     double time_par = time_par_end - time_par_start;

//     double time_total = time_par + time_seq;
//     double s = time_seq/time_total;
//     double speedup = 1.0/(s+(1.0-s)/num_threads);
//     double gflops = (2.0 * m_ar * m_ar * m_ar) / (time_par * 1e9);

//     cout << "Result matrix: " << endl;
//     for (int j = 0; j < min(10, m_ar); j++)
//         cout << phc[j] << " ";
//     cout << endl;

//     cout << "Sequential time: " << time_seq << " segundos" << endl;
//     cout << "Parallel time: " << time_par << " segundos" << endl;
//     cout << "GFlops: " << gflops   << endl;
//     cout << "Speedup: " << speedup << " for p= " << num_threads << endl;

//     free(pha);
//     free(phb);
//     free(phc);
// }


int main(int argc, char *argv[])
{
    if (argc < 4) {
        cout << "Usage: ./MatrixProductOMP <op> <size> <threads>" << endl;
        cout << "  op: 1=OnMultParallel1, 2=OnMultParallel2" << endl;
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
        // case 3:
        //     OnMultLineParallel(matrix_size, num_threads);
        //     break;
        default:
            cout << "Invalid op. Use 1, 2 or 3." << endl;
            return 1;
    }

    return 0;
}