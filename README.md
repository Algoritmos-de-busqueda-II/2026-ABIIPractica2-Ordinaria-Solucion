# Solución de referencia — Práctica 2 (convocatoria ordinaria): Trabajo Coordinado entre Humanos

| | |
|---|---|
| **Autores** | Sergio Cavero Díaz, José Manuel Colmenar Verdugo, Eduardo García Pardo, Javier Yuste Moure [REVISAR] |
| **Fecha** | 24 de diciembre de 2026 |
| **Asignatura** | Algoritmos de Búsqueda II — Grado en Inteligencia Artificial |
| **Institución** | Universidad Rey Juan Carlos |
| **Depósito** | BURJC Digital (https://burjcdigital.urjc.es) y Software Heritage (SWHID pendiente) — Handle: https://hdl.handle.net/10115/544177 |
| **Licencia** | MIT (ver [LICENSE](LICENSE)) |

> Material docente en abierto de la Universidad Rey Juan Carlos.

## Qué práctica resuelve

Este repositorio contiene la **solución de referencia** de la **Práctica 2 de la convocatoria ordinaria** de la asignatura
*Algoritmos de Búsqueda II* (curso 2026-27): **«Trabajo Coordinado entre Humanos»**. El enunciado pide metaheurísticas de los **bloques III y IV** (algoritmos de enjambre y algoritmos evolutivos); aquí se resuelve con un **algoritmo genético híbrido** (evolutivo, algoritmo 1) y **optimización por enjambre de partículas** (PSO, enjambre, algoritmo 2).

El proyecto parte de la plantilla que se entregó al estudiantado
(`Algoritmos-de-busqueda-II/2026-ABIIPractica2Template`, Java 21 + Maven) y respeta todas sus reglas: las
clases originales de `Model` no se han modificado salvo para completar el método
`Evaluator.evaluate`, que la plantilla dejaba sin implementar; la carpeta `src/test` de la
plantilla está intacta (solo se han añadido clases y pruebas nuevas), y `Algorithm1`/`Algorithm2` implementan la interfaz
`Algorithm`.

## El problema

Hay que decidir el orden en el que se fabrican $n$ tótems que pasan, todos en el mismo orden,
por una cadena de $m$ humanos, minimizando el instante en que termina el último tótem
($C_{max}$, *makespan*). Con $p_{i,j}$ el tiempo del tótem $i$ en el humano $j$:

$$
C_{i,1} = C_{i-1,1} + p_{i,1}, \qquad C_{i,j} = \max(C_{i-1,j},\, C_{i,j-1}) + p_{i,j}.
$$

Es el *Permutation Flow Shop Scheduling Problem* (PFSP) con objetivo $C_{max}$; las instancias
de la práctica son las clásicas de Carlier (car) y Reeves (rec). Una solución es una
permutación de los tótems (formato exigido en el fichero CSV de la entrega).

### Ideas comunes a los dos algoritmos

- **Función objetivo** (`Model/Evaluator.java`, método `evaluate`, que la plantilla dejaba sin
  implementar). Aplica la recurrencia anterior guardando una sola fila, en $O(n m)$. Supera la
  prueba `AlgorithmEvaluatorTest` de la plantilla.
- **Aceleración de Taillard** (`Model/FlowShop.java`, método `bestInsertion`). Calcula el
  makespan de insertar un tótem en las $k+1$ posiciones de una secuencia parcial de $k$ tótems
  en $O(k m)$ mediante cabezas $e$, colas $q$ y tiempos $f$ del tótem insertado.
- **Constructivo NEH** (`Algorithms/Constructive/NEH.java`). Ordena los tótems de mayor a menor
  tiempo total y los inserta uno a uno en su mejor posición.
- **Búsqueda local de inserción** (`Algorithms/LocalSearch/InsertionLocalSearch.java`). Extrae
  cada tótem (en orden aleatorio) y lo reinserta en la mejor posición; repite mientras haya
  mejora.
- **Límite de tiempo**: $5 \cdot n \cdot m$ ms con un mínimo de 1 s por instancia
  (`Algorithms/TimeBudget.java`), muy por debajo de los 60 s permitidos.

## Algoritmos

### Algoritmo 1 — Algoritmo genético híbrido (`Algorithms/Algorithm1.java`, `Algorithms/Metaheuristics/HybridGeneticAlgorithm.java`)

Algoritmo genético de estado estacionario (inspirado en Ruiz, Maroto y Alcaraz, 2006):

- **Codificación**: permutación de tótems.
- **Población inicial** (20 individuos): la solución NEH, variantes de NEH con el orden de
  inserción perturbado y permutaciones aleatorias.
- **Selección**: torneo binario.
- **Cruce de orden de dos puntos (OX)**, probabilidad 0,9: el hijo copia el tramo central del
  primer padre y completa el resto con los tótems que faltan en el orden del segundo padre.
- **Mutación por inserción** (*shift*), probabilidad 0,5.
- **Hibridación**: con probabilidad 0,1 el hijo se mejora con la búsqueda local de inserción.
- **Reemplazo**: el hijo sustituye al peor si es mejor y no hay ya una secuencia idéntica.

### Algoritmo 2 — PSO con claves aleatorias (`Algorithms/Algorithm2.java`, `Algorithms/Metaheuristics/ParticleSwarmOptimization.java`)

Según la propuesta de Tasgetiren et al. (2007):

- **Representación**: cada partícula es un vector real con una clave por tótem; la secuencia se
  obtiene con la regla **SPV** (*Smallest Position Value*): se fabrican en orden creciente de clave.
- **Movimiento**: $v \leftarrow w v + c_1 r_1 (p_{best} - x) + c_2 r_2 (g_{best} - x)$,
  $x \leftarrow x + v$, con $c_1 = c_2 = 2$, inercia $w$ que baja linealmente de 0,9 a 0,4 a lo
  largo del tiempo y velocidades limitadas a $[-4, 4]$.
- **Inicialización**: 20 partículas con posiciones aleatorias en $[0, 4]$; una de ellas codifica
  la secuencia NEH.
- **Búsqueda local sobre $g_{best}$**: en cada iteración se perturba la mejor secuencia global
  con dos inserciones aleatorias y se mejora con la búsqueda local de inserción; si no empeora,
  se vuelve a codificar como claves (reutilizando los valores de las claves de $g_{best}$) y
  sustituye a $g_{best}$.

## Cómo compilar y ejecutar

Requisitos: Java 21 o superior y Maven 3.

```bash
# Compilar y ejecutar todas las pruebas (las de la plantilla y las añadidas).
# Las pruebas de Algorithm1Test y Algorithm2Test ejecutan cada algoritmo sobre todas las
# instancias, por lo que tardan aproximadamente 25 s cada una.
mvn package

# Solo compilar, sin pruebas
mvn -DskipTests package

# Experimentación: ejecuta los dos algoritmos sobre todas las instancias y escribe
# results/GA.csv, results/PSO.csv (formato de entrega del enunciado) y results/resultados.md
java -cp target/classes es.urjc.grafo.ABII.Experiments.Main src/main/resources/instances results
```

Los algoritmos usan una semilla fija (`20252026`), pero se detienen por tiempo, así que los
resultados pueden variar ligeramente entre ejecuciones y máquinas. Los constructores
`Algorithm1(semilla, milisegundos)` y `Algorithm2(semilla, milisegundos)` permiten cambiar la
semilla y el límite de tiempo.

## Estructura del código

```
src/main/java/es/urjc/grafo/ABII/
├── Algorithms/
│   ├── Algorithm.java, Algorithm1.java (GA), Algorithm2.java (PSO)
│   ├── TimeBudget.java                     límite de tiempo
│   ├── Constructive/NEH.java, RandomConstructive.java
│   ├── LocalSearch/InsertionLocalSearch.java
│   └── Metaheuristics/HybridGeneticAlgorithm.java, ParticleSwarmOptimization.java
├── Experiments/Main.java                   experimentación y ficheros de entrega
└── Model/
    ├── Instance.java, Solution.java       (plantilla, sin cambios)
    ├── Evaluator.java                     (plantilla; implementado el método evaluate)
    └── FlowShop.java                      makespan rápido y aceleración de Taillard (añadida)
src/test/java/
├── Algorithm1Test.java, Algorithm2Test.java, AlgorithmGeneralTest.java, AlgorithmEvaluatorTest.java   (plantilla, sin cambios)
└── FlowShopTest.java   (pruebas añadidas)
results/                 CSV de entrega y tabla de resultados generados con Experiments.Main
```

## Resultados

Una ejecución de cada algoritmo por instancia con la configuración por defecto, en un
Apple M3 Pro con 18 GB de RAM, macOS 15 y Java 24 (GraalVM CE). La columna *Referencia* contiene
los valores que el enunciado exige igualar o mejorar (minimización) (son los mismos que usan las pruebas de la plantilla y
el fichero `Comparacion-defensa.xlsx`). La desviación se calcula como (valor − referencia) / referencia; un valor negativo indica que se mejora la referencia.

| Instancia | Tótems | Humanos | Referencia | GA Cmax | Desv. (%) | Tiempo (s) | PSO Cmax | Desv. (%) | Tiempo (s) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| instancia2.txt | 13 | 4 | 7166 | 7166 | +0.00 | 1.00 | 7166 | +0.00 | 1.00 |
| instancia5.txt | 10 | 6 | 7720 | 7720 | +0.00 | 1.00 | 7720 | +0.00 | 1.00 |
| instancia6.txt | 8 | 9 | 8505 | 8505 | +0.00 | 1.00 | 8505 | +0.00 | 1.00 |
| instancia12.txt | 20 | 5 | 1140 | 1109 | -2.72 | 1.00 | 1109 | -2.72 | 1.00 |
| instancia14.txt | 20 | 10 | 1621 | 1566 | -3.39 | 1.00 | 1566 | -3.39 | 1.00 |
| instancia17.txt | 20 | 15 | 2049 | 1930 | -5.81 | 1.50 | 1930 | -5.81 | 1.50 |
| instancia18.txt | 20 | 15 | 2032 | 1950 | -4.04 | 1.50 | 1950 | -4.04 | 1.50 |
| instancia21.txt | 30 | 10 | 2189 | 2020 | -7.72 | 1.50 | 2020 | -7.72 | 1.50 |
| instancia22.txt | 30 | 10 | 2181 | 2013 | -7.70 | 1.50 | 2011 | -7.79 | 1.50 |
| instancia26.txt | 50 | 10 | 3391 | 3053 | -9.97 | 2.50 | 3053 | -9.97 | 2.50 |
| instancia27.txt | 50 | 10 | 3386 | 3114 | -8.03 | 2.50 | 3114 | -8.03 | 2.50 |
| instancia29.txt | 75 | 20 | 5673 | 5039 | -11.18 | 7.50 | 5028 | -11.37 | 7.50 |

Los dos algoritmos igualan la referencia en las tres instancias pequeñas de Carlier (que ya es el óptimo) y la mejoran en todas las demás, en unos 22 s en total para las 12 instancias.
Los ficheros `results/*.csv` siguen el formato de entrega del enunciado (cabecera
`Nombre;Apellidos;DNI;Metaheurística` y una línea `instancia;valor;tiempo (s);solución` por
instancia). Los ficheros `Comparacion.xlsx` (con otras instancias, las de evaluación) y `Comparacion-defensa.xlsx` (con las instancias incluidas en el repositorio) de la plantilla se conservan sin rellenar.

## Uso de inteligencia artificial

El código, las pruebas añadidas y este README se han desarrollado con ayuda de un asistente de
inteligencia artificial generativa (Claude, de Anthropic), a partir de los enunciados oficiales y
de la plantilla de la práctica. Los autores han revisado el código y los resultados [REVISAR].

## Licencia

Distribuido bajo la licencia MIT. Consulte el fichero [LICENSE](LICENSE).
