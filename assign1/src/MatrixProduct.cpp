#include <stdio.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <cstdlib>

using namespace std;

#define SYSTEMTIME clock_t

//multiplies one line of the first matrix by each column of the
//second matrix 
void OnMult(int m_ar, int m_br) 
{
    SYSTEMTIME Time1, Time2;
    
    char st[100];
    double temp;
    int i, j, k;

    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i = 0; i < m_ar; i++)
        for(j = 0; j < m_ar; j++)
            pha[i*m_ar + j] = 1.0;

    for(i = 0; i < m_br; i++)
        for(j = 0; j < m_br; j++)
            phb[i*m_br + j] = (double)(i + 1);

    Time1 = clock();

    for(i = 0; i < m_ar; i++)
    {
        for(j = 0; j < m_br; j++)
        {
            temp = 0;
            for(k = 0; k < m_ar; k++)
            {    
                temp += pha[i*m_ar + k] * phb[k*m_br + j];
            }
            phc[i*m_ar + j] = temp;
        }
    }

    Time2 = clock();
    snprintf(st, sizeof(st), "Time: %3.3f seconds\n",
         (double)(Time2 - Time1) / CLOCKS_PER_SEC);
    cout << st;

    cout << "Result matrix: " << endl;
    for(i = 0; i < 1; i++)
    {
        for(j = 0; j < min(10, m_br) ; j++)
            cout << phc[j] << " ";
    }
    cout << endl;

    free(pha);
    free(phb);
    free(phc);
}


// Line-by-line matrix multiplication
// multiplies an element from the first matrix by the
// correspondent line of the second matrix
void OnMultLine(int m_ar, int m_br) 
{
    SYSTEMTIME Time1, Time2;
    char st[100];
    int i, j;

    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i = 0; i < m_ar; i++)
        for(j = 0; j < m_ar; j++)
            pha[i*m_ar + j] = 1.0;

    for(i = 0; i < m_br; i++)
        for(j = 0; j < m_br; j++)
            phb[i*m_br + j] = (double)(i + 1);
            
    for(int i = 0; i<m_ar; i++){
        for(int j = 0; j<m_ar; j++){
            phc[i*m_ar + j] = 0.0; //inicializar phc para a acumulação
        }
    }

    Time1 = clock();

    //Melhorei algoritmo -> Melhora tempo: ordem i-k-j vs i-j-k, não repete calculos do index
    for (int i = 0; i < m_ar; i++) { 
        int iRowA = i * m_ar; //start index of row i in matrix A
        int iRowC = i * m_br; 
        for (int k = 0; k < m_ar; k++) { 
            double a = pha[iRowA + k]; 
            int kRowB = k * m_br; 
            for (int j = 0; j < m_br; j++) { 
                phc[iRowC + j] += a * phb[kRowB + j]; 
            } 
        } 
    }

    Time2 = clock();

    snprintf(st, sizeof(st), "Time: %3.3f seconds\n",
         (double)(Time2 - Time1) / CLOCKS_PER_SEC);
    cout << st;

    cout << "Result matrix: " << endl;
    for(i = 0; i < 1; i++)
    {
        for(j = 0; j < min(10, m_br) ; j++)
            cout << phc[j] << " ";
    }
    cout << endl;

    free(pha);
    free(phb);
    free(phc);
}


// Block matrix multiplication
void OnMultBlock(int m_ar, int m_br, int bkSize)
{
 SYSTEMTIME Time1, Time2;
    char st[100];
    int i, j, k, i0, j0, k0;

    double *pha, *phb, *phc;

    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    for(i = 0; i < m_ar; i++)
        for(j = 0; j < m_ar; j++)
            pha[i*m_ar + j] = 1.0;

    for(i = 0; i < m_br; i++)
        for(j = 0; j < m_br; j++)
            phb[i*m_br + j] = (double)(i + 1);
            
    for(int i = 0; i<m_ar; i++){
        for(int j = 0; j<m_ar; j++){
            phc[i*m_ar + j] = 0.0; //inicializar phc para a acumulação
        }
    }

    Time1 = clock();
    
    //Melhorei algoritmo -> Melhora tempo:
    for (i0 = 0; i0 < m_ar; i0 += bkSize) {
        for (k0 = 0; k0 < m_ar; k0 += bkSize) {
            for (j0 = 0; j0 < m_ar; j0 += bkSize) {

                int iMax = min(i0 + bkSize, m_ar);
                int kMax = min(k0 + bkSize, m_ar);
                int jMax = min(j0 + bkSize, m_ar);

                for (i = i0; i < iMax; ++i) { // dentro dos blocos
                    int iRowA = i * m_ar;
                    int iRowC = i * m_ar;
                    for (k = k0; k < kMax; ++k) {
                        double a = pha[iRowA + k];
                        int kRowB = k * m_ar;
                        for (j = j0; j < jMax; ++j) {
                            phc[iRowC + j] += a * phb[kRowB + j];
                        }
                    }
            }
            }
        }
    }

    Time2 = clock();

    snprintf(st, sizeof(st), "Time: %3.3f seconds\n",
         (double)(Time2 - Time1) / CLOCKS_PER_SEC);
    cout << st;

    cout << "Result matrix: " << endl;
    for(i = 0; i < 1; i++)
    {
        for(j = 0; j < min(10, m_br) ; j++)
            cout << phc[j] << " ";
    }
    cout << endl;

    free(pha);
    free(phb);
    free(phc);
}


int main(int argc, char *argv[])
{
    int lin, col;
    int op;

    do {
        cout << endl << "1. Multiplication" << endl;
        cout << "2. Line Multiplication" << endl;
        cout << "3. Block Multiplication" << endl;
        cout << "0. Exit" << endl;
        cout << "Selection?: ";
        cin >> op;

        if (op == 0)
            break;
            
        switch (op) {
            case 1:
                //para incrementar automaticamente de 512 em 512 desde dimensoes desde 1024 até 3072
                for(int i= 1024; i<=3072; i+=512){
                    lin = col = i;
                    cout << "Dimensions: lins=cols ? " << col << endl ;
                    OnMult(lin, col);
                }
                break;
            case 2:
                for(int i= 1024; i<=3072; i+=512){
                    lin = col = i;
                    cout << "Dimensions: lins=cols ? " << col << endl ;
                    OnMultLine(lin, col); 
                }
                //esta parte do case 2 é apenas nesta versao em c++; não fazer em java 
                for(int i= 4096; i<=10240; i+=2048){ 
                    lin = col = i;
                    cout << "Dimensions: lins=cols ? " << col << endl ;
                    OnMultLine(lin, col);
                }
                break;
            case 3:
                for (int blockSize : {128, 256, 512}){
                    for(int i= 4096; i<=10240; i+=2048){
                        lin = col = i;
                        cout << "Dimensions: lins=cols ? " << col << endl ;
                        cout << "Block Size? " << blockSize << endl ;
                        OnMultBlock(lin, col, blockSize);
                    }
                }
                break;
            }

    } while (op != 0);

    return 0;
}