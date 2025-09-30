import kotlin.random.Random
import kotlin.system.exitProcess

// Batalha Naval
// Autores: Pedro Henrique dos Santos, Amanda Poroski, Moisés Menezes.

const val SIZE = 10
const val MAX_TURNS = 15

const val ANSI_RESET = "\u001B[0m"
const val ANSI_RED = "\u001B[31m"
const val ANSI_GREEN = "\u001B[32m"
const val ANSI_BLUE = "\u001B[34m"

enum class ShipType(val symbol: Char, val score: Int, val displayName: String) {
    PORTA_AVIOES('P', 5, "Porta-aviões"),
    CRUZADOR('C', 15, "Cruzador"),
    REBOCADOR('R', 10, "Rebocador")
}

// coordenada
data class Coord(val r: Int, val c: Int)

fun inBounds(coord: Coord) = coord.r in 0 until SIZE && coord.c in 0 until SIZE

// convertenfo a entrada
fun parseCoordinate(input: String): Coord? {
    val s = input.trim().replace(",", " ").replace(";", " ")
    val letterNumber = Regex("""^([A-Ja-j])\s*([1-9]|10)$""")
    val m = letterNumber.find(s)
    if (m != null) {
        val col = m.groupValues[1][0].uppercaseChar() - 'A'
        val row = m.groupValues[2].toInt() - 1
        return Coord(row, col)
    }

    val parts = s.split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (parts.size == 2) {
        val r = parts[0].toIntOrNull()
        val c = parts[1].toIntOrNull()
        if (r != null && c != null) {
            val coord = Coord(r - 1, c - 1)
            if (inBounds(coord)) return coord
        }
    }
    return null
}

// posições aleatórias
fun placeFleet(random: Random = Random): MutableMap<Coord, ShipType> {
    val counts = mapOf(
        ShipType.PORTA_AVIOES to 10,
        ShipType.CRUZADOR to 1,
        ShipType.REBOCADOR to 2
    )

    val fleet = mutableMapOf<Coord, ShipType>()
    while (fleet.size < counts.values.sum()) {
        val r = random.nextInt(SIZE)
        val c = random.nextInt(SIZE)
        val coord = Coord(r, c)
        if (fleet.containsKey(coord)) continue
        // escolher tipo
        val countsPlaced = counts.keys.associateWith { t -> fleet.values.count { it == t } }.toMutableMap()
        val nextType = when {
            countsPlaced[ShipType.PORTA_AVIOES]!! < counts[ShipType.PORTA_AVIOES]!! -> ShipType.PORTA_AVIOES
            countsPlaced[ShipType.CRUZADOR]!! < counts[ShipType.CRUZADOR]!! -> ShipType.CRUZADOR
            else -> ShipType.REBOCADOR
        }
        fleet[coord] = nextType
    }
    return fleet
}

// exibe tabuleiro parcial:
fun displayBoard(guesses: Set<Coord>, hits: Map<Coord, ShipType>) {
    // colunas A-J
    print("   ")
    for (c in 0 until SIZE) print(" ${'A' + c} ")
    println()
    for (r in 0 until SIZE) {
        // num linhas 1..10
        print(String.format("%2d ", r + 1))
        for (c in 0 until SIZE) {
            val coord = Coord(r, c)
            when {
                hits.containsKey(coord) -> {
                    print(" ${ANSI_RED}X${ANSI_RESET} ")
                }
                guesses.contains(coord) -> {
                    print(" ${ANSI_GREEN}o${ANSI_RESET} ")
                }
                else -> {
                    print(" . ")
                }
            }
        }
        println()
    }
}

// navios abatidos em VERMELHO, navios restantes em AZUL, misses em VERDE
fun revealMap(fleet: Map<Coord, ShipType>, guesses: Set<Coord>, hits: Map<Coord, ShipType>) {
    print("   ")
    for (c in 0 until SIZE) print(" ${'A' + c} ")
    println()
    for (r in 0 until SIZE) {
        print(String.format("%2d ", r + 1))
        for (c in 0 until SIZE) {
            val coord = Coord(r, c)
            when {
                hits.containsKey(coord) -> { // navio abatido (mostra tipo em vermelho)
                    val symbol = hits[coord]!!.symbol
                    print(" ${ANSI_RED}$symbol${ANSI_RESET} ")
                }
                fleet.containsKey(coord) -> { // navio não abatido (azul)
                    val symbol = fleet[coord]!!.symbol
                    print(" ${ANSI_BLUE}$symbol${ANSI_RESET} ")
                }
                guesses.contains(coord) -> { // chute que errou (verde)
                    print(" ${ANSI_GREEN}o${ANSI_RESET} ")
                }
                else -> {
                    print(" . ")
                }
            }
        }
        println()
    }
}

fun chebyshevDistance(a: Coord, b: Coord): Int {
    return maxOf(kotlin.math.abs(a.r - b.r), kotlin.math.abs(a.c - b.c))
}

//dica de proximidade
fun proximityHint(guess: Coord, fleet: Map<Coord, ShipType>, hits: Map<Coord, ShipType>): Char {
    val alive = fleet.keys.filter { it !in hits.keys }
    if (alive.isEmpty()) return 'M' // sem navios restantes
    val minDist = alive.map { chebyshevDistance(guess, it) }.minOrNull() ?: Int.MAX_VALUE
    return when {
        minDist == 1 -> '1'
        minDist == 2 -> '2'
        minDist == 3 -> '3'
        else -> 'M'
    }
}

fun readLineSafe(prompt: String): String {
    print(prompt)
    return readLine() ?: ""
}

fun main() {
    // I
    // iníciar do jogo
    while (true) {
        println("==== BATALHA NAVAL (Console) ====")
        println("Objetivo: afundar a frota inimiga em $MAX_TURNS tentativas.")
        println("Formato de entrada: A1..J10 (ex: A5) ou 'linha coluna' (ex: 5 3).")
        println()

        // posiciona frota de maneira
        val fleet = placeFleet(Random)
        // Chutes e acertos
        val guesses = mutableSetOf<Coord>()
        val hits = mutableMapOf<Coord, ShipType>()
        var score = 0
        var turns = 0

        // informação de quantos navios para progresso
        val totalShips = fleet.size
        println("Frota posicionada. Total de navios: $totalShips (10 porta-aviões, 1 cruzador, 2 rebocadores).")
        println()

        while (turns < MAX_TURNS) {
            println("Turno ${turns + 1} de $MAX_TURNS | Pontos: $score | Navios abatidos: ${hits.size} / $totalShips")
            displayBoard(guesses, hits)
            var input: String
            var coord: Coord?
            // validação
            do {
                input = readLineSafe("Digite coordenada (ex A1 ou 5 3): ")
                coord = parseCoordinate(input)
                if (coord == null) {
                    println("Entrada inválida. Tente novamente.")
                    continue
                }
                if (coord in guesses || coord in hits.keys) {
                    println("Você já atirou nessa posição. Escolha outra.")
                    coord = null
                }
            } while (coord == null)

            turns++
            // Verifica se atingiu navio
            if (fleet.containsKey(coord)) {
                val ship = fleet[coord]!!
                // marca como abatido
                hits[coord] = ship
                // pontuação conforme tipo
                score += ship.score
                // mensagem e destaque em vermelho
                println("${ANSI_RED}Alvo atingido! ${ship.displayName} abatido!${ANSI_RESET}")
            } else {
                // erro
                guesses.add(coord)
                println("${ANSI_GREEN}Água!${ANSI_RESET}")
                // dica de proximidade
                val hint = proximityHint(coord, fleet, hits)
                val hintMsg = when (hint) {
                    '1' -> "Errou, mas está a 1 casa de distância."
                    '2' -> "Errou, mas está a 2 casas de distância."
                    '3' -> "Errou, mas está a 3 casas de distância."
                    else -> "Errou por muito, distância maior que 3."
                }
                println("Dica: $hintMsg")
            }

            // condição de vitória
            if (hits.size == totalShips) {
                println("${ANSI_RED}Parabéns! Você abatou toda a frota!${ANSI_RESET}")
                break
            }
            println()
        }

        // Final do jogo
        println("\n===== FIM DE JOGO =====")
        println("Tentativas usadas: $turns / $MAX_TURNS")
        println("Navios abatidos: ${hits.size} / $totalShips")
        println("Pontuação final: $score")
        println("\n-- Mapa final (navios abatidos em VERMELHO, restantes em AZUL, erros em VERDE) --")
        revealMap(fleet, guesses, hits)

        // resumo completo
        val killedByType = hits.values.groupingBy { it }.eachCount()
        println("\nResumo por tipo:")
        for (t in ShipType.values()) {
            val killed = killedByType[t] ?: 0
            val total = when (t) {
                ShipType.PORTA_AVIOES -> 10
                ShipType.CRUZADOR -> 1
                ShipType.REBOCADOR -> 2
            }
            println(" - ${t.displayName}: abatidos $killed / $total")
        }

        // Opções: Jogar Novamente ou Sair
        while (true) {
            val opt = readLineSafe("\nDeseja jogar novamente? (S/N): ").trim().uppercase()
            if (opt == "S" || opt == "SIM") {
                break
            } else if (opt == "N" || opt == "NAO" || opt == "NÃO") {
                println("Saindo... Obrigado por jogar!")
                exitProcess(0)
            } else {
                println("Entrada inválida. Digite S ou N.")
            }
        }
    }
}