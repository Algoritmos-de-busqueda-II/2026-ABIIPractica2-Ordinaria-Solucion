package es.urjc.grafo.ABII.Algorithms;

import es.urjc.grafo.ABII.Algorithms.Metaheuristics.HybridGeneticAlgorithm;
import es.urjc.grafo.ABII.Model.FlowShop;
import es.urjc.grafo.ABII.Model.Instance;
import es.urjc.grafo.ABII.Model.Solution;

import java.util.Random;

/**
 * Algoritmo metaheurístico 1 (obligatorio, bloque de algoritmos evolutivos): algoritmo genético híbrido (población 20, cruce OX con probabilidad 0,9, mutación shift con probabilidad 0,5 y búsqueda local de inserción con probabilidad 0,1).
 * Ver {@link HybridGeneticAlgorithm} para la descripción completa.
 */
public class Algorithm1 implements Algorithm {

    private final long seed;
    private final long timeLimitMillis;

    /** Configuración por defecto: semilla fija y límite de tiempo según el tamaño. */
    public Algorithm1() {
        this(20252026L, -1);
    }

    /**
     * @param seed            semilla del generador aleatorio
     * @param timeLimitMillis límite de tiempo por instancia en ms (negativo = valor por defecto)
     */
    public Algorithm1(long seed, long timeLimitMillis) {
        this.seed = seed;
        this.timeLimitMillis = timeLimitMillis;
    }

    public Solution run(Instance instance) {
        long millis = timeLimitMillis > 0 ? timeLimitMillis
                : TimeBudget.defaultMillis(instance.getNumberOfTotems(), instance.getNumberOfHumans());
        HybridGeneticAlgorithm algorithm = new HybridGeneticAlgorithm(20, 0.9, 0.5, 0.1, new Random(seed));
        return FlowShop.toSolution(algorithm.run(instance, TimeBudget.ofMillis(millis)));
    }

    public String toString() {
        return "GA";
    }
}
