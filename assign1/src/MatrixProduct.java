import java.util.Scanner;

public class MatrixProduct {
    //multiplies one line of the first matrix by each column of the
    //second matrix 
    static void onMult(int m_ar, int m_br) {
        double[] pha = new double[m_ar * m_ar];
        double[] phb = new double[m_ar * m_ar];
        double[] phc = new double[m_ar * m_ar];

        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_ar; j++) {
                pha[i * m_ar + j] = 1.0;
            }
        }

        for (int i = 0; i < m_br; i++) {
            for (int j = 0; j < m_br; j++) {
                phb[i * m_br + j] = (double) (i + 1);
            }
        }

        long Time1 = System.nanoTime();

        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_br; j++) {
                double temp = 0.0;
                for (int k = 0; k < m_ar; k++) {
                    temp += pha[i * m_ar + k] * phb[k * m_br + j];
                }
                phc[i * m_br + j] = temp;
            }
        }

        long Time2 = System.nanoTime();
        double seconds = (Time2 - Time1) / 1_000_000_000.0;
        System.out.printf("Time: %3.3f seconds%n", seconds);

        System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, m_br); j++) {
            System.out.print(phc[j] + " ");
        }
        System.out.println();
    }


    // Line-by-line matrix multiplication
    // multiplies an element from the first matrix by the
    // correspondent line of the second matrix
    static void onMultLine(int m_ar, int m_br) {
        double[] pha = new double[m_ar * m_ar];
        double[] phb = new double[m_br * m_ar];
        double[] phc = new double[m_ar * m_ar];

        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_ar; j++) {
                pha[i * m_ar + j] = 1.0;
            }
        }

        for (int i = 0; i < m_br; i++) {
            for (int j = 0; j < m_br; j++) {
                phb[i * m_br + j] = (double) (i + 1);
            }
        }

        // phc defaults to 0.0 in Java -> no need to manually zero it

        long Time1 = System.nanoTime();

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

        long Time2 = System.nanoTime();
        double seconds = (Time2 - Time1) / 1_000_000_000.0;
        System.out.printf("Time: %3.3f seconds%n", seconds);

        System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, m_br); j++) {
            System.out.print(phc[j] + " ");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        int op;
        do {
            System.out.println();
            System.out.println("1. Multiplication");
            System.out.println("2. Line Multiplication");
            System.out.println("0. Exit");
            System.out.print("Selection?: ");
            op = sc.nextInt();

            if (op == 0) break;

            switch (op) {
                case 1:
                    //para incrementar automaticamente de 512 em 512 desde dimensoes desde 1024 até 3072
                    for (int n = 1024; n <= 3072; n += 512) {
                        int lin = n, col = n;
                        System.out.println("Dimensions: lins=cols ? " + col);
                        onMult(lin, col);
                    }
                    break;

                case 2:
                    for (int n = 1024; n <= 3072; n += 512) {
                        int lin = n, col = n;
                        System.out.println("Dimensions: lins=cols ? " + col);
                        onMultLine(lin, col);
                    }
                    break;

                default:
                    System.out.println("Invalid option.");
                    break;
            }

        } while (op != 0);

        sc.close();
    }
}