package es.urjc.grafo.ABII.Algorithms.Metaheuristics;

import es.urjc.grafo.ABII.Algorithms.Constructive.NEH;
import es.urjc.grafo.ABII.Algorithms.LocalSearch.InsertionLocalSearch;
import es.urjc.grafo.ABII.Algorithms.TimeBudget;
import es.urjc.grafo.ABII.Model.FlowShop;
import es.urjc.grafo.ABII.Model.Instance;

import java.util.Arrays;
import java.util.Random;

/**
 * Optimización por enjambre de partículas (PSO) para el flow shop de permutación con
 * codificación por claves aleatorias y regla SPV (Tasgetiren et al., 2007).
 * <ul>
 *     <li><b>Representación</b>: cada partícula es un vector real x de dimensión n (una clave por
 *     tótem). La secuencia se obtiene con la regla del menor valor de posición (<i>Smallest
 *     Position Value</i>, SPV): los tótems se fabrican en orden creciente de su clave.</li>
 *     <li><b>Movimiento</b> (PSO clásico con inercia):
 *     <pre>
 *       v = w·v + c1·r1·(pbest - x) + c2·r2·(gbest - x)
 *       x = x + v
 *     </pre>
 *     con w decreciendo linealmente de {@code wMax} a {@code wMin} a lo largo del tiempo y
 *     velocidades limitadas a [-vMax, vMax].</li>
 *     <li><b>Inicialización</b>: posiciones aleatorias en [0, xMax]; una partícula se siembra con
 *     la secuencia NEH.</li>
 *     <li><b>Búsqueda local sobre gbest</b>: en cada iteración se perturba la mejor secuencia
 *     global con dos inserciones aleatorias y se mejora con la búsqueda local de inserción; si
 *     el resultado no es peor, se traduce de nuevo a claves y sustituye a gbest. Así el enjambre
 *     explora en el espacio continuo y la búsqueda local intensifica en el discreto.</li>
 * </ul>
 */
public class ParticleSwarmOptimization {

    private final int swarmSize;
    private final double c1;
    private final double c2;
    private final double wMax;
    private final double wMin;
    private final double xMax;
    private final double vMax;
    private final Random random;

    public ParticleSwarmOptimization(int swarmSize, double c1, double c2, double wMax, double wMin,
                                     double xMax, double vMax, Random random) {
        this.swarmSize = swarmSize;
        this.c1 = c1;
        this.c2 = c2;
        this.wMax = wMax;
        this.wMin = wMin;
        this.xMax = xMax;
        this.vMax = vMax;
        this.random = random;
    }

    public int[] run(Instance instance, TimeBudget budget) {
        FlowShop fs = new FlowShop(instance);
        int n = fs.getNumberOfTotems();
        InsertionLocalSearch localSearch = new InsertionLocalSearch(fs, random);

        double[][] x = new double[swarmSize][n];
        double[][] v = new double[swarmSize][n];
        double[][] pBest = new double[swarmSize][];
        int[] pBestValue = new int[swarmSize];

        // Inicialización.
        for (int k = 0; k < swarmSize; k++) {
            for (int d = 0; d < n; d++) {
                x[k][d] = random.nextDouble() * xMax;
                v[k][d] = (2 * random.nextDouble() - 1) * vMax;
            }
        }
        int[] neh = NEH.construct(fs);
        x[0] = keysFromSequence(neh);

        double[] gBest = null;
        int[] gBestSeq = null;
        int gBestValue = Integer.MAX_VALUE;
        for (int k = 0; k < swarmSize; k++) {
            int[] seq = spv(x[k]);
            pBest[k] = x[k].clone();
            pBestValue[k] = fs.makespan(seq);
            if (pBestValue[k] < gBestValue) {
                gBestValue = pBestValue[k];
                gBest = x[k].clone();
                gBestSeq = seq;
            }
        }

        while (!budget.isOver()) {
            double w = wMax - (wMax - wMin) * budget.elapsedFraction();
            // 1. Movimiento de las partículas.
            for (int k = 0; k < swarmSize; k++) {
                for (int d = 0; d < n; d++) {
                    double r1 = random.nextDouble();
                    double r2 = random.nextDouble();
                    double vel = w * v[k][d]
                            + c1 * r1 * (pBest[k][d] - x[k][d])
                            + c2 * r2 * (gBest[d] - x[k][d]);
                    v[k][d] = Math.max(-vMax, Math.min(vMax, vel));
                    x[k][d] += v[k][d];
                }
                int[] seq = spv(x[k]);
                int value = fs.makespan(seq);
                if (value < pBestValue[k]) {
                    pBestValue[k] = value;
                    pBest[k] = x[k].clone();
                    if (value < gBestValue) {
                        gBestValue = value;
                        gBest = x[k].clone();
                        gBestSeq = seq;
                    }
                }
            }
            // 2. Búsqueda local sobre la mejor partícula global.
            int[] candidate = gBestSeq.clone();
            perturb(candidate);
            int value = localSearch.improve(candidate, fs.makespan(candidate), budget);
            if (value <= gBestValue) {
                gBestValue = value;
                gBestSeq = candidate;
                gBest = keysFromSequence(candidate, gBest);
            }
        }
        return gBestSeq;
    }

    /** Regla SPV: los tótems se ordenan por valor creciente de su clave. */
    static int[] spv(double[] keys) {
        int n = keys.length;
        Integer[] idx = new Integer[n];
        for (int i = 0; i < n; i++) idx[i] = i;
        Arrays.sort(idx, (a, b) -> Double.compare(keys[a], keys[b]));
        int[] seq = new int[n];
        for (int i = 0; i < n; i++) seq[i] = idx[i];
        return seq;
    }

    /** Claves equiespaciadas en [0, xMax) cuya decodificación SPV es {@code seq}. */
    private double[] keysFromSequence(int[] seq) {
        double[] keys = new double[seq.length];
        for (int pos = 0; pos < seq.length; pos++) {
            keys[seq[pos]] = xMax * pos / seq.length;
        }
        return keys;
    }

    /**
     * Reasigna los mismos valores de clave de {@code oldKeys} (ordenados) para que su
     * decodificación SPV sea {@code seq}; así la posición de gbest cambia lo mínimo posible.
     */
    private static double[] keysFromSequence(int[] seq, double[] oldKeys) {
        double[] sorted = oldKeys.clone();
        Arrays.sort(sorted);
        double[] keys = new double[seq.length];
        for (int pos = 0; pos < seq.length; pos++) {
            keys[seq[pos]] = sorted[pos];
        }
        return keys;
    }

    /** Dos movimientos de inserción aleatorios. */
    private void perturb(int[] seq) {
        int n = seq.length;
        if (n < 2) return;
        for (int t = 0; t < 2; t++) {
            int from = random.nextInt(n);
            int to = random.nextInt(n - 1);
            int job = FlowShop.removeAt(seq, n, from);
            FlowShop.insert(seq, n - 1, job, to >= from ? to + 1 : to);
        }
    }
}
