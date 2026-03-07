#include <stdio.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <omp.h>

using namespace std;

//1ª implementação paralela do Simple
//paraleliza o loop exterior (i): cada thread trata linhas diferentes

void OnMultParallel1(int m_ar, int num_threads){
    double *pha, *phb, *phc;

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

    omp_set_num_threads(num_threads);
    double Time1 = omp_get_wtime();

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

    double Time2 = omp_get_wtime();
    double elapsed = Time2 - Time1;

    cout << "Time: " << elapsed << " seconds" << endl;
    double flops = (2.0 * m_ar * m_ar * m_ar) / elapsed;
    cout << "FLOPS: " << flops << endl;

    cout << "Result matrix: " << endl;
    for (int j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;

    free(pha);
    free(phb);
    free(phc);
}

// 2ª implementação paralela do Simple
// paraleliza o loop interior (k) - tem race condition na variável temp

void OnMultParallel2(int m_ar, int num_threads){
    double *pha, *phb, *phc;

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

    omp_set_num_threads(num_threads);
    double Time1 = omp_get_wtime();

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
    double Time2 = omp_get_wtime();
    double elapsed = Time2 - Time1;

    cout << "Time: " << elapsed << " seconds" << endl;
    double flops = (2.0 * m_ar * m_ar * m_ar) / elapsed;
    cout << "FLOPS: " << flops << endl;

    cout << "Result matrix: " << endl;
    for (int j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;

    free(pha);
    free(phb);
    free(phc);
}

//Implementação paralela do Line
//paraleliza o loop exterior (i) - cada thread trata linhas diferentes
void OnMultLineParallel(int m_ar, int num_threads){

    double *pha, *phb, *phc;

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
    omp_set_num_threads(num_threads);
    double Time1 = omp_get_wtime();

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

    double Time2 = omp_get_wtime();
    double elapsed = Time2 - Time1;

    cout << "Time: " << elapsed << " seconds" << endl;
    double flops = (2.0 * m_ar * m_ar * m_ar) / elapsed;
    cout << "FLOPS: " << flops << endl;

    cout << "Result matrix: " << endl;
    for (int j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;

    free(pha);
    free(phb);
    free(phc);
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