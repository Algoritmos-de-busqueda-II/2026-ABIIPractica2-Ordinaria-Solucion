package es.urjc.grafo.ABII.Algorithms.Metaheuristics;

import es.urjc.grafo.ABII.Algorithms.Constructive.NEH;
import es.urjc.grafo.ABII.Algorithms.Constructive.RandomConstructive;
import es.urjc.grafo.ABII.Algorithms.LocalSearch.InsertionLocalSearch;
import es.urjc.grafo.ABII.Algorithms.TimeBudget;
import es.urjc.grafo.ABII.Model.FlowShop;
import es.urjc.grafo.ABII.Model.Instance;

import java.util.Arrays;
import java.util.Random;

/**
 * Algoritmo genético híbrido de estado estacionario para el flow shop de permutación
 * (inspirado en Ruiz, Maroto y Alcaraz, 2006).
 * <ul>
 *     <li><b>Codificación</b>: permutación de tótems (orden de fabricación).</li>
 *     <li><b>Población inicial</b>: la solución NEH, variantes de NEH con orden de inserción
 *     perturbado y el resto permutaciones aleatorias.</li>
 *     <li><b>Selección</b>: torneo binario.</li>
 *     <li><b>Cruce</b>: cruce de orden de dos puntos (OX): el hijo copia el tramo central del
 *     primer padre y completa el resto con los tótems que faltan en el orden en que aparecen
 *     en el segundo padre; siempre produce permutaciones válidas.</li>
 *     <li><b>Mutación</b>: movimiento de inserción (<i>shift</i>) aleatorio.</li>
 *     <li><b>Hibridación</b>: con probabilidad {@code localSearchProbability} el hijo se mejora
 *     con la búsqueda local de inserción.</li>
 *     <li><b>Reemplazo</b>: el hijo sustituye al peor individuo si es mejor y no hay ya una
 *     secuencia idéntica en la población (evita la convergencia prematura).</li>
 * </ul>
 */
public class HybridGeneticAlgorithm {

    private final int populationSize;
    private final double crossoverProbability;
    private final double mutationProbability;
    private final double localSearchProbability;
    private final Random random;

    public HybridGeneticAlgorithm(int populationSize, double crossoverProbability, double mutationProbability,
                                  double localSearchProbability, Random random) {
        this.populationSize = populationSize;
        this.crossoverProbability = crossoverProbability;
        this.mutationProbability = mutationProbability;
        this.localSearchProbability = localSearchProbability;
        this.random = random;
    }

    public int[] run(Instance instance, TimeBudget budget) {
        FlowShop fs = new FlowShop(instance);
        int n = fs.getNumberOfTotems();
        InsertionLocalSearch localSearch = new InsertionLocalSearch(fs, random);

        // Población inicial.
        int[][] population = new int[populationSize][];
        int[] fitness = new int[populationSize];
        int[] neh = NEH.construct(fs);
        population[0] = neh;
        for (int k = 1; k < populationSize; k++) {
            if (k < populationSize / 4) {
                // Variante de NEH: orden de inserción ligeramente perturbado.
                int[] priority = neh.clone();
                shiftMutation(priority);
                shiftMutation(priority);
                population[k] = NEH.insertAll(fs, priority);
            } else {
                population[k] = RandomConstructive.construct(n, random);
            }
        }
        int bestIdx = 0;
        for (int k = 0; k < populationSize; k++) {
            fitness[k] = fs.makespan(population[k]);
            if (fitness[k] < fitness[bestIdx]) bestIdx = k;
        }
        int[] best = population[bestIdx].clone();
        int bestValue = fitness[bestIdx];

        // Evolución.
        while (!budget.isOver()) {
            int[] p1 = population[tournament(fitness)];
            int[] p2 = population[tournament(fitness)];
            int[] child = random.nextDouble() < crossoverProbability ? orderCrossover(p1, p2) : p1.clone();
            if (random.nextDouble() < mutationProbability) {
                shiftMutation(child);
            }
            int value = fs.makespan(child);
            if (random.nextDouble() < localSearchProbability) {
                value = localSearch.improve(child, value, budget);
            }
            if (value < bestValue) {
                bestValue = value;
                best = child.clone();
            }
            // Reemplazo del peor.
            int worst = 0;
            boolean duplicate = false;
            for (int k = 0; k < populationSize; k++) {
                if (fitness[k] > fitness[worst]) worst = k;
                if (fitness[k] == value && Arrays.equals(population[k], child)) duplicate = true;
            }
            if (!duplicate && value < fitness[worst]) {
                population[worst] = child;
                fitness[worst] = value;
            }
        }
        return best;
    }

    /** Torneo binario: devuelve el índice del mejor (menor makespan) de dos individuos al azar. */
    private int tournament(int[] fitness) {
        int a = random.nextInt(fitness.length);
        int b = random.nextInt(fitness.length);
        return fitness[a] <= fitness[b] ? a : b;
    }

    /** Cruce de orden (OX) de dos puntos. */
    int[] orderCrossover(int[] p1, int[] p2) {
        int n = p1.length;
        int a = random.nextInt(n);
        int b = random.nextInt(n);
        if (a > b) {
            int t = a;
            a = b;
            b = t;
        }
        int[] child = new int[n];
        boolean[] used = new boolean[n];
        for (int i = a; i <= b; i++) {
            child[i] = p1[i];
            used[p1[i]] = true;
        }
        // El resto de posiciones (empezando tras b, de forma circular) se rellena con los
        // tótems de p2 que faltan, en el orden en que aparecen en p2 (empezando tras b).
        int pos = (b + 1) % n;
        for (int k = 0; k < n; k++) {
            int job = p2[(b + 1 + k) % n];
            if (!used[job]) {
                child[pos] = job;
                used[job] = true;
                pos = (pos + 1) % n;
            }
        }
        return child;
    }

    /** Mutación por inserción: se extrae un tótem y se coloca en otra posición aleatoria. */
    private void shiftMutation(int[] seq) {
        int n = seq.length;
        if (n < 2) return;
        int from = random.nextInt(n);
        int to = random.nextInt(n - 1);
        int job = FlowShop.removeAt(seq, n, from);
        FlowShop.insert(seq, n - 1, job, to >= from ? to + 1 : to);
    }
}
