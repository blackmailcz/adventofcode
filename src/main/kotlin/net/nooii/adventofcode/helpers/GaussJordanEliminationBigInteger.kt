package net.nooii.adventofcode.helpers

import java.math.BigInteger

/**
 * Exact Gauss-Jordan elimination for integer systems.
 *
 * Uses fraction-free row operations on [BigInteger] (no rounding, no tolerance), so the
 * result is exact. Works for general m×n systems, like [GeneralGaussJordanElimination].
 *
 * @param matrix the coefficient matrix (m × n)
 * @param vector the right-hand side vector (length m)
 * @param freeVariableValues optional values for free variables, in the order of [Result.NeedsFreeVariables.freeColumns].
 *        Extra values are ignored, missing values default to 0.
 */
class GaussJordanEliminationBigInteger(
    matrix: Array<Array<BigInteger>>,
    vector: Array<BigInteger>,
    private val freeVariableValues: List<BigInteger> = emptyList()
) {

    private val m = matrix.size                       // number of equations
    private val n = if (matrix.isEmpty()) 0 else matrix[0].size   // number of variables

    // Augmented matrix [A|b]
    private val aug: Array<Array<BigInteger>> = Array(m) { i ->
        Array(n + 1) { j -> if (j < n) matrix[i][j] else vector[i] }
    }

    // pivotColumns[r] = column of the pivot in row r (valid for r < rank)
    private val pivotColumns = IntArray(m) { -1 }
    private var rank = 0

    sealed class Result {
        /** Unique solution where every variable is an integer. */
        data class Unique(val solution: List<BigInteger>) : Result()

        /** Variable [column] is the fraction [numerator] / [denominator] (denominator is not 1). */
        data class NonIntegral(val column: Int, val numerator: BigInteger, val denominator: BigInteger) : Result()

        /** Infinitely many solutions; [freeColumns] are the undetermined variables. */
        data class NeedsFreeVariables(val freeColumns: List<Int>) : Result()

        /** The system is inconsistent. */
        object NoSolution : Result()
    }

    /** Value of a single variable, as reported by [values]. */
    sealed class Value {
        /** Determined and an integer. */
        data class Integer(val value: BigInteger) : Value()

        /** Determined, but the fraction [numerator] / [denominator] (denominator is not 1). */
        data class Fraction(val numerator: BigInteger, val denominator: BigInteger) : Value()

        /** Depends on a free variable that has no value, or the system is inconsistent (the NaN case). */
        object Undetermined : Value()
    }

    private val result: Result by lazy { compute() }

    init {
        eliminate()
    }

    fun solve(): Result = result

    private fun eliminate() {
        for (col in 0 until n) {
            if (rank >= m) break

            // Find a row at or below `rank` with a nonzero entry in this column
            var pivotRow = -1
            for (r in rank until m) {
                if (aug[r][col].signum() != 0) {
                    pivotRow = r
                    break
                }
            }
            if (pivotRow == -1) continue

            swap(rank, pivotRow)

            // Eliminate this column from every other row, without dividing (fraction-free)
            val p = aug[rank][col]
            for (i in 0 until m) {
                if (i == rank) continue
                val f = aug[i][col]
                if (f.signum() == 0) continue
                for (j in 0..n) {
                    aug[i][j] = aug[i][j].multiply(p).subtract(f.multiply(aug[rank][j]))
                }
                reduceRow(i)
            }

            pivotColumns[rank] = col
            rank++
        }
    }

    private fun compute(): Result {
        // Rows without a pivot must have a zero right-hand side, otherwise contradiction
        for (r in rank until m) {
            if (aug[r][n].signum() != 0) return Result.NoSolution
        }

        val pivotSet = pivotColumns.take(rank).toSet()
        val freeColumns = (0 until n).filter { it !in pivotSet }
        if (freeColumns.isNotEmpty() && freeVariableValues.isEmpty()) {
            return Result.NeedsFreeVariables(freeColumns)
        }

        // Free variables take the provided values (missing ones default to 0)
        val values = arrayOfNulls<BigInteger>(n)
        for ((idx, f) in freeColumns.withIndex()) {
            values[f] = freeVariableValues.getOrElse(idx) { BigInteger.ZERO }
        }

        // Pivot variables: x[c] = (rhs - sum(free contributions)) / pivot, must divide exactly
        for (r in 0 until rank) {
            val c = pivotColumns[r]
            var rhs = aug[r][n]
            for (f in freeColumns) {
                rhs = rhs.subtract(aug[r][f].multiply(values[f]!!))
            }
            val den = aug[r][c]
            if (rhs.remainder(den).signum() != 0) {
                // Reduce the fraction for display; sign goes on the numerator
                val g = rhs.gcd(den)
                var num = rhs.divide(g)
                var d = den.divide(g)
                if (d.signum() < 0) {
                    num = num.negate()
                    d = d.negate()
                }
                return Result.NonIntegral(c, num, d)
            }
            values[c] = rhs.divide(den)
        }
        return Result.Unique(values.map { it!! })
    }

    /**
     * Reports every variable on its own, so one undetermined or fractional variable
     * does not hide the others. Index i of the list is variable i.
     */
    fun values(): List<Value> {
        if (solve() is Result.NoSolution) return List(n) { Value.Undetermined }

        val pivotSet = pivotColumns.take(rank).toSet()
        val freeColumns = (0 until n).filter { it !in pivotSet }

        // Known values: free variables that were given a value
        val known = arrayOfNulls<BigInteger>(n)
        for ((idx, f) in freeColumns.withIndex()) {
            if (idx < freeVariableValues.size) known[f] = freeVariableValues[idx]
        }

        // Row holding each pivot variable (-1 for free variables)
        val rowOf = IntArray(n) { -1 }
        for (r in 0 until rank) rowOf[pivotColumns[r]] = r

        return (0 until n).map { c ->
            val r = rowOf[c]
            if (r == -1) {
                known[c]?.let { Value.Integer(it) } ?: Value.Undetermined
            } else {
                var rhs = aug[r][n]
                var determined = true
                for (f in freeColumns) {
                    val coef = aug[r][f]
                    if (coef.signum() == 0) continue
                    val v = known[f]
                    if (v == null) {
                        determined = false
                        break
                    }
                    rhs = rhs.subtract(coef.multiply(v))
                }
                if (determined) toValue(rhs, aug[r][c]) else Value.Undetermined
            }
        }
    }

    private fun toValue(num: BigInteger, den: BigInteger): Value {
        if (num.remainder(den).signum() == 0) return Value.Integer(num.divide(den))
        val g = num.gcd(den)
        var reducedNum = num.divide(g)
        var reducedDen = den.divide(g)
        if (reducedDen.signum() < 0) {
            reducedNum = reducedNum.negate()
            reducedDen = reducedDen.negate()
        }
        return Value.Fraction(reducedNum, reducedDen)
    }

    private fun swap(row1: Int, row2: Int) {
        if (row1 == row2) return
        val temp = aug[row1]
        aug[row1] = aug[row2]
        aug[row2] = temp
    }

    /** Divides a row by the gcd of its entries to keep the numbers small. */
    private fun reduceRow(i: Int) {
        var g = BigInteger.ZERO
        for (x in aug[i]) g = g.gcd(x)
        if (g.signum() > 0 && g != BigInteger.ONE) {
            for (j in 0..n) aug[i][j] = aug[i][j].divide(g)
        }
    }
}
