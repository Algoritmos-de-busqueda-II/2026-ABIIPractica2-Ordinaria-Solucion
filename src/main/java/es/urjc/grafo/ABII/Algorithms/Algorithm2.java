package es.urjc.grafo.ABII.Algorithms;

import es.urjc.grafo.ABII.Algorithms.Metaheuristics.ParticleSwarmOptimization;
import es.urjc.grafo.ABII.Model.FlowShop;
import es.urjc.grafo.ABII.Model.Instance;
import es.urjc.grafo.ABII.Model.Solution;

import java.util.Random;

/**
 * Algoritmo metaheurístico 2 (opcional, bloque de algoritmos de enjambre): PSO con claves aleatorias y regla SPV, más búsqueda local sobre la mejor partícula (20 partículas, c1 = c2 = 2, w de 0,9 a 0,4, posiciones en [0, 4] y velocidades en [-4, 4]).
 * Ver {@link ParticleSwarmOptimization} para la descripción completa.
 */
public class Algorithm2 implements Algorithm {

    private final long seed;
    private final long timeLimitMillis;

    /** Configuración por defecto: semilla fija y límite de tiempo según el tamaño. */
    public Algorithm2() {
        this(20252026L, -1);
    }

    /**
     * @param seed            semilla del generador aleatorio
     * @param timeLimitMillis límite de tiempo por instancia en ms (negativo = valor por defecto)
     */
    public Algorithm2(long seed, long timeLimitMillis) {
        this.seed = seed;
        this.timeLimitMillis = timeLimitMillis;
    }

    public Solution run(Instance instance) {
        long millis = timeLimitMillis > 0 ? timeLimitMillis
                : TimeBudget.defaultMillis(instance.getNumberOfTotems(), instance.getNumberOfHumans());
        ParticleSwarmOptimization algorithm = new ParticleSwarmOptimization(20, 2.0, 2.0, 0.9, 0.4, 4.0, 4.0, new Random(seed));
        return FlowShop.toSolution(algorithm.run(instance, TimeBudget.ofMillis(millis)));
    }

    public String toString() {
        return "PSO";
    }
}
