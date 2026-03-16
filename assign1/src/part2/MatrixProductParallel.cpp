#include <stdio.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <cstdlib>
#include <omp.h>

using namespace std;

//multiplies one line of the first matrix by each column of the
//second matrix 
void OnMult(int m_ar, int num_threads) 
{

    double temp;
    int i, j, k;

    double *pha, *phb, *phc;

    double time_seq_start = omp_get_wtime(); //sequencial
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));


    for(i = 0; i < m_ar; i++) {
        for(j = 0; j < m_ar; j++) {
            int k = i*m_ar + j;
            pha[k] = 1.0;
            phb[k] = (double)(i + 1);
        }
    }
    double time_seq_end = omp_get_wtime(); //sequencial
    double time_seq = time_seq_end - time_seq_start;
    
    omp_set_num_threads(num_threads);
    double time_par_start =  omp_get_wtime(); //paralelo

    #pragma omp parallel for private(i,j,k,temp) shared(pha,phb,phc)
    for(i = 0; i < m_ar; i++)
    {
        for(j = 0; j < m_ar; j++)
        {
            temp = 0;
            for(k = 0; k < m_ar; k++)
            {    
                temp += pha[i*m_ar + k] * phb[k*m_ar + j];
            }
            phc[i*m_ar + j] = temp;
        }
    }

    double time_par_end =  omp_get_wtime();//paralelo
    double time_par = time_par_end - time_par_start;

    double time_total = time_par + time_seq;
    double s = time_seq/time_total;
    double speedup = 1.0/(s+(1.0-s)/num_threads);
    double gflops = (2.0 * m_ar * m_ar * m_ar) / (time_par * 1e9);
    double efficiency = speedup/num_threads;

    cout << "Result matrix: " << endl;
    for(i = 0; i < 1; i++)
    {
        for(j = 0; j < min(10, m_ar) ; j++)
            cout << phc[j] << " ";
    }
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


// Line-by-line matrix multiplication
// multiplies an element from the first matrix by the
// correspondent line of the second matrix
void OnMultLine(int m_ar, int num_threads) 
{
    char st[100];
    int i, j, k;

    double *pha, *phb, *phc;

    double time_seq_start = omp_get_wtime();
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i = 0; i < m_ar; i++) {
        for(j = 0; j < m_ar; j++) {
            int k = i*m_ar + j;
            pha[k] = 1.0;
            phb[k] = (double)(i + 1);
            phc[k] = 0.0; //inicializar phc para a acumulação
        }
    }
    double time_seq_end = omp_get_wtime();
    double time_seq = time_seq_end - time_seq_start;

    omp_set_num_threads(num_threads);
    double time_par_start = omp_get_wtime();
    #pragma omp parallel for private(i,k,j) shared(pha,phb,phc)
    for (i = 0; i < m_ar; i++) { 
        int iRowA = i * m_ar; //start index of row i in matrix A
        int iRowC = i * m_ar; 
        for (k = 0; k < m_ar; k++) { 
            double a = pha[iRowA + k]; 
            int kRowB = k * m_ar; 
            for (j = 0; j < m_ar; j++) { 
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
    double efficiency = speedup/num_threads;

    cout << "Result matrix: " << endl;
    for(i = 0; i < 1; i++)
    {
        for(j = 0; j < min(10, m_ar) ; j++)
            cout << phc[j] << " ";
    }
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

int main(int argc, char *argv[])
{
    if (argc < 3) {
        cout << "Usage: ./MatrixProductOMP <op> <size> <threads>" << endl;
        cout << "  op: 1=OnMult, 2=OnMultLine" << endl;
        return 1;
    }

    int op = atoi(argv[1]);
    int matrix_size = atoi(argv[2]);
    int num_threads = atoi(argv[3]);

    cout << "Dimensions: " << matrix_size << endl;
    cout << "Threads: " << num_threads << endl;

    switch (op) {
        case 1:
            OnMult(matrix_size, num_threads);
            break;
        case 2:
            OnMultLine(matrix_size, num_threads);
            break;
        default:
            cout << "Invalid op. Use 1 or 2. " << endl;
            return 1;
    }

    return 0;
}