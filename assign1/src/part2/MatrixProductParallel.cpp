#include <stdio.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <cstdlib>
#include <omp.h>

using namespace std;

static double gflops(int m_ar, double time) {
    return (2.0 * m_ar * m_ar * m_ar) / (time * 1e9);
}

double OnMult(int m_ar, int num_threads) 
{
    int i, j, k;
    double temp;

    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i = 0; i < m_ar; i++)
        for(j = 0; j < m_ar; j++) {
            pha[i*m_ar + j] = 1.0;
            phb[i*m_ar + j] = (double)(i + 1);
            phc[i*m_ar + j] = 0.0;
        }

    omp_set_num_threads(num_threads);
    double time_start = omp_get_wtime();

    #pragma omp parallel for private(i,j,k,temp) 
    for(i = 0; i < m_ar; i++)
        for(j = 0; j < m_ar; j++) {
            temp = 0;
            for(k = 0; k < m_ar; k++)
                temp += pha[i*m_ar + k] * phb[k*m_ar + j];
            phc[i*m_ar + j] = temp;
        }

    double time = omp_get_wtime() - time_start;

    cout << "Result matrix: ";
    for(j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;

    cout << "Time: " << time << " s" << endl;
    cout << "GFLOPS: " << gflops(m_ar, time) << endl;

    free(pha); free(phb); free(phc);
    return time;
}

double OnMultLine(int m_ar, int num_threads) 
{
    int i, j, k;

    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i = 0; i < m_ar; i++)
        for(j = 0; j < m_ar; j++) {
            pha[i*m_ar + j] = 1.0;
            phb[i*m_ar + j] = (double)(i + 1);
            phc[i*m_ar + j] = 0.0;
        }

    omp_set_num_threads(num_threads);
    double time_start = omp_get_wtime();

    #pragma omp parallel for shared(pha,phb,phc)
    for(i = 0; i < m_ar; i++) {
        int iRowA = i * m_ar;
        int iRowC = i * m_ar;
        for(k = 0; k < m_ar; k++) {
            double a = pha[iRowA + k];
            int kRowB = k * m_ar;
            for(j = 0; j < m_ar; j++)
                phc[iRowC + j] += a * phb[kRowB + j];
        }
    }

    double time = omp_get_wtime() - time_start;

    cout << "Result matrix: ";
    for(j = 0; j < min(10, m_ar); j++)
        cout << phc[j] << " ";
    cout << endl;

    cout << "Time: " << time << " s" << endl;
    cout << "GFLOPS: " << gflops(m_ar, time) << endl;

    free(pha); free(phb); free(phc);
    return time;
}

int main(int argc, char *argv[])
{
    if (argc < 4) {
        cout << "Usage: ./MatrixProductParallel <op> <size> <threads>" << endl;
        cout << "  op: 1=OnMult, 2=OnMultLine" << endl;
        return 1;
    }

    int op = atoi(argv[1]);
    int n = atoi(argv[2]);
    int threads = atoi(argv[3]);


    switch(op) {
        case 1: OnMult(n, threads);     break;
        case 2: OnMultLine(n, threads); break;
        default:
            cout << "Invalid op." << endl;
            return 1;
    }

    return 0;
}