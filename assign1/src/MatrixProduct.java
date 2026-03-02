public class MatrixProduct {

    //multiplies one line of the first matrix by each column of the
    //second matrix
    static void OnMult(int m_ar) {

        double[] pha = new double[m_ar * m_ar];
        double[] phb = new double[m_ar * m_ar];
        double[] phc = new double[m_ar * m_ar];

        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_ar; j++) {
                int k = i * m_ar + j;
                pha[k] = 1.0;
                phb[k] = (double) (i + 1);
            }
        }

        long Time1 = System.nanoTime();

        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_ar; j++) {
                double temp = 0.0;
                for (int k = 0; k < m_ar; k++) {
                    temp += pha[i * m_ar + k] * phb[k * m_ar + j];
                }
                phc[i * m_ar + j] = temp;
            }
        }

        long Time2 = System.nanoTime();
        double seconds = (Time2 - Time1) / 1_000_000_000.0;
        System.out.printf("Time: %3.3f seconds%n", seconds);

        double flops = (2.0 * m_ar * m_ar * m_ar) / seconds;
        System.out.println("FLOPS: " + flops);

        System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, m_ar); j++) {
            System.out.print(phc[j] + " ");
        }
        System.out.println();
    }


    // Line-by-line matrix multiplication
    // multiplies an element from the first matrix by the
    // correspondent line of the second matrix
    static void OnMultLine(int m_ar) {

        double[] pha = new double[m_ar * m_ar];
        double[] phb = new double[m_ar * m_ar];
        double[] phc = new double[m_ar * m_ar];

        for (int i = 0; i < m_ar; i++) {
            for (int j = 0; j < m_ar; j++) {
                int k = i * m_ar + j;
                pha[k] = 1.0;
                phb[k] = (double) (i + 1);
                phc[k] = 0.0; //inicializar phc para a acumulação
            }
        }

        long Time1 = System.nanoTime();

        //Melhorei algoritmo -> Melhora tempo: ordem i-k-j vs i-j-k, não repete calculos do index
        for (int i = 0; i < m_ar; i++) {
            int iRowA = i * m_ar; //start index of row i in matrix A
            int iRowC = i * m_ar;
            for (int k = 0; k < m_ar; k++) {
                double a = pha[iRowA + k];
                int kRowB = k * m_ar;
                for (int j = 0; j < m_ar; j++) {
                    phc[iRowC + j] += a * phb[kRowB + j];
                }
            }
        }

        long Time2 = System.nanoTime();
        double seconds = (Time2 - Time1) / 1_000_000_000.0;
        System.out.printf("Time: %3.3f seconds%n", seconds);

        double flops = (2.0 * m_ar * m_ar * m_ar) / seconds;
        System.out.println("FLOPS: " + flops);

        System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, m_ar); j++) {
            System.out.print(phc[j] + " ");
        }
        System.out.println();
    }

    public static void main(String[] args) {

        if (args.length < 2) {
            System.out.println("Usage: java MatrixProduct <op> <size> [blocksize]");
            System.out.println("  op: 1=OnMult, 2=OnMultLine, 3=OnMultBlock");
            return;
        }

        int op = Integer.parseInt(args[0]);
        int matrix_size = Integer.parseInt(args[1]);

        System.out.println("Dimensions: " + matrix_size);

        switch (op) {
            case 1:
                OnMult(matrix_size);
                break;
            case 2:
                OnMultLine(matrix_size);
                break;
            default:
                System.out.println("Invalid option. Use 1, 2 or 3.");
                break;
        }
    }
}