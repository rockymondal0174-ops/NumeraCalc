package com.numera.calc.ast

/**
 * Immutable 2D Mathematical Abstract Syntax Tree for Natural Textbook Display.
 * Phase 2 extends AST with DerivativeNode (d/dx|x=a) and ProductNode (∏).
 */
sealed interface MathNode {
    fun slotCount(): Int = 0
    fun getSlot(slotIndex: Int): RowNode? = null
    fun withSlot(slotIndex: Int, newRow: RowNode): MathNode = this
    fun isEmptyTemplate(): Boolean {
        if (slotCount() == 0) return false
        return (0 until slotCount()).all { getSlot(it)?.children.isNullOrEmpty() }
    }
    fun toPlainString(): String
}

data class RowNode(
    val children: List<MathNode> = emptyList()
) : MathNode {
    override fun toPlainString(): String = children.joinToString("") { it.toPlainString() }
}

data class TokenNode(
    val text: String
) : MathNode {
    override fun toPlainString(): String = text
}

data class FractionNode(
    val numerator: RowNode = RowNode(),
    val denominator: RowNode = RowNode()
) : MathNode {
    override fun slotCount(): Int = 2
    override fun getSlot(slotIndex: Int): RowNode? = when (slotIndex) {
        0 -> numerator
        1 -> denominator
        else -> null
    }
    override fun withSlot(slotIndex: Int, newRow: RowNode): MathNode = when (slotIndex) {
        0 -> copy(numerator = newRow)
        1 -> copy(denominator = newRow)
        else -> this
    }
    override fun toPlainString(): String = "(${numerator.toPlainString()})/(${denominator.toPlainString()})"
}

data class RootNode(
    val radicand: RowNode = RowNode(),
    val degree: RowNode? = null
) : MathNode {
    override fun slotCount(): Int = if (degree != null) 2 else 1
    override fun getSlot(slotIndex: Int): RowNode? = if (degree != null) {
        when (slotIndex) {
            0 -> degree
            1 -> radicand
            else -> null
        }
    } else {
        if (slotIndex == 0) radicand else null
    }
    override fun withSlot(slotIndex: Int, newRow: RowNode): MathNode = if (degree != null) {
        when (slotIndex) {
            0 -> copy(degree = newRow)
            1 -> copy(radicand = newRow)
            else -> this
        }
    } else {
        if (slotIndex == 0) copy(radicand = newRow) else this
    }
    override fun toPlainString(): String = if (degree != null) {
        "root(${degree.toPlainString()},${radicand.toPlainString()})"
    } else {
        "√(${radicand.toPlainString()})"
    }
}

data class PowerNode(
    val exponent: RowNode = RowNode()
) : MathNode {
    override fun slotCount(): Int = 1
    override fun getSlot(slotIndex: Int): RowNode? = if (slotIndex == 0) exponent else null
    override fun withSlot(slotIndex: Int, newRow: RowNode): MathNode =
        if (slotIndex == 0) copy(exponent = newRow) else this
    override fun toPlainString(): String = "^(${exponent.toPlainString()})"
}

data class LogBaseNode(
    val base: RowNode = RowNode(),
    val argument: RowNode = RowNode()
) : MathNode {
    override fun slotCount(): Int = 2
    override fun getSlot(slotIndex: Int): RowNode? = when (slotIndex) {
        0 -> base
        1 -> argument
        else -> null
    }
    override fun withSlot(slotIndex: Int, newRow: RowNode): MathNode = when (slotIndex) {
        0 -> copy(base = newRow)
        1 -> copy(argument = newRow)
        else -> this
    }
    override fun toPlainString(): String = "log_${base.toPlainString()}(${argument.toPlainString()})"
}

data class SigmaNode(
    val lower: RowNode = RowNode(),
    val upper: RowNode = RowNode(),
    val body: RowNode = RowNode()
) : MathNode {
    override fun slotCount(): Int = 3
    override fun getSlot(slotIndex: Int): RowNode? = when (slotIndex) {
        0 -> lower
        1 -> upper
        2 -> body
        else -> null
    }
    override fun withSlot(slotIndex: Int, newRow: RowNode): MathNode = when (slotIndex) {
        0 -> copy(lower = newRow)
        1 -> copy(upper = newRow)
        2 -> copy(body = newRow)
        else -> this
    }
    override fun toPlainString(): String =
        "Σ(x=${lower.toPlainString()}..${upper.toPlainString()}, ${body.toPlainString()})"
}

data class ProductNode(
    val lower: RowNode = RowNode(),
    val upper: RowNode = RowNode(),
    val body: RowNode = RowNode()
) : MathNode {
    override fun slotCount(): Int = 3
    override fun getSlot(slotIndex: Int): RowNode? = when (slotIndex) {
        0 -> lower
        1 -> upper
        2 -> body
        else -> null
    }
    override fun withSlot(slotIndex: Int, newRow: RowNode): MathNode = when (slotIndex) {
        0 -> copy(lower = newRow)
        1 -> copy(upper = newRow)
        2 -> copy(body = newRow)
        else -> this
    }
    override fun toPlainString(): String =
        "∏(x=${lower.toPlainString()}..${upper.toPlainString()}, ${body.toPlainString()})"
}

data class IntegralNode(
    val lower: RowNode = RowNode(),
    val upper: RowNode = RowNode(),
    val body: RowNode = RowNode()
) : MathNode {
    override fun slotCount(): Int = 3
    override fun getSlot(slotIndex: Int): RowNode? = when (slotIndex) {
        0 -> lower
        1 -> upper
        2 -> body
        else -> null
    }
    override fun withSlot(slotIndex: Int, newRow: RowNode): MathNode = when (slotIndex) {
        0 -> copy(lower = newRow)
        1 -> copy(upper = newRow)
        2 -> copy(body = newRow)
        else -> this
    }
    override fun toPlainString(): String =
        "∫(${lower.toPlainString()}..${upper.toPlainString()}, ${body.toPlainString()} dx)"
}

data class DerivativeNode(
    val body: RowNode = RowNode(),
    val atPoint: RowNode = RowNode()
) : MathNode {
    override fun slotCount(): Int = 2
    override fun getSlot(slotIndex: Int): RowNode? = when (slotIndex) {
        0 -> body
        1 -> atPoint
        else -> null
    }
    override fun withSlot(slotIndex: Int, newRow: RowNode): MathNode = when (slotIndex) {
        0 -> copy(body = newRow)
        1 -> copy(atPoint = newRow)
        else -> this
    }
    override fun toPlainString(): String =
        "d/dx(${body.toPlainString()})|x=${atPoint.toPlainString()}"
}

data class SlotStep(
    val nodeIndex: Int,
    val slotIndex: Int
)

data class CursorPath(
    val steps: List<SlotStep> = emptyList(),
    val index: Int = 0
)

data class EditResult(
    val root: RowNode,
    val cursor: CursorPath
)

object MathAstEditor {

    fun getRowAt(root: RowNode, steps: List<SlotStep>): RowNode {
        var current = root
        for (step in steps) {
            val child = current.children.getOrNull(step.nodeIndex) ?: return current
            current = child.getSlot(step.slotIndex) ?: return current
        }
        return current
    }

    fun updateRowAt(root: RowNode, steps: List<SlotStep>, transform: (RowNode) -> RowNode): RowNode {
        if (steps.isEmpty()) return transform(root)
        val head = steps.first()
        val tail = steps.drop(1)
        val child = root.children.getOrNull(head.nodeIndex) ?: return root
        val slotRow = child.getSlot(head.slotIndex) ?: return root
        val updatedSlot = updateRowAt(slotRow, tail, transform)
        val updatedChild = child.withSlot(head.slotIndex, updatedSlot)
        val updatedChildren = root.children.toMutableList().apply {
            set(head.nodeIndex, updatedChild)
        }
        return root.copy(children = updatedChildren)
    }

    fun insertToken(root: RowNode, cursor: CursorPath, text: String): EditResult =
        insertNode(root, cursor, TokenNode(text), enterFirstSlot = false)

    fun insertNode(
        root: RowNode,
        cursor: CursorPath,
        node: MathNode,
        enterFirstSlot: Boolean = node.slotCount() > 0,
        targetSlot: Int = 0
    ): EditResult {
        val currentRow = getRowAt(root, cursor.steps)
        val safeIdx = cursor.index.coerceIn(0, currentRow.children.size)
        val updatedRoot = updateRowAt(root, cursor.steps) { row ->
            val list = row.children.toMutableList()
            list.add(safeIdx, node)
            row.copy(children = list)
        }
        val nextCursor = if (enterFirstSlot && node.slotCount() > 0) {
            val slot = targetSlot.coerceIn(0, node.slotCount() - 1)
            CursorPath(steps = cursor.steps + SlotStep(safeIdx, slot), index = 0)
        } else {
            CursorPath(steps = cursor.steps, index = safeIdx + 1)
        }
        return EditResult(updatedRoot, nextCursor)
    }

    fun insertFractionSmart(root: RowNode, cursor: CursorPath): EditResult {
        val row = getRowAt(root, cursor.steps)
        val safeIdx = cursor.index.coerceIn(0, row.children.size)
        var startIdx = safeIdx
        while (startIdx > 0) {
            val prev = row.children[startIdx - 1]
            if (prev is TokenNode && isNumericOrIdentToken(prev.text)) startIdx-- else break
        }
        return if (startIdx < safeIdx) {
            val numChildren = row.children.subList(startIdx, safeIdx)
            val frac = FractionNode(numerator = RowNode(numChildren), denominator = RowNode())
            val updatedRoot = updateRowAt(root, cursor.steps) { r ->
                val list = r.children.toMutableList()
                repeat(safeIdx - startIdx) { list.removeAt(startIdx) }
                list.add(startIdx, frac)
                r.copy(children = list)
            }
            EditResult(updatedRoot, CursorPath(cursor.steps + SlotStep(startIdx, 1), 0))
        } else {
            insertNode(root, cursor, FractionNode(), enterFirstSlot = true, targetSlot = 0)
        }
    }

    fun moveLeft(root: RowNode, cursor: CursorPath): CursorPath {
        val currentRow = getRowAt(root, cursor.steps)
        val safeIdx = cursor.index.coerceIn(0, currentRow.children.size)
        if (safeIdx > 0) {
            val prevNode = currentRow.children[safeIdx - 1]
            return if (prevNode.slotCount() > 0) {
                val lastSlot = prevNode.slotCount() - 1
                val slotRow = prevNode.getSlot(lastSlot) ?: RowNode()
                CursorPath(cursor.steps + SlotStep(safeIdx - 1, lastSlot), slotRow.children.size)
            } else {
                CursorPath(cursor.steps, safeIdx - 1)
            }
        }
        if (cursor.steps.isNotEmpty()) {
            val lastStep = cursor.steps.last()
            val parentSteps = cursor.steps.dropLast(1)
            val parentRow = getRowAt(root, parentSteps)
            val parentNode = parentRow.children.getOrNull(lastStep.nodeIndex)
            if (parentNode != null && lastStep.slotIndex > 0) {
                val prevSlotIdx = lastStep.slotIndex - 1
                val prevSlotRow = parentNode.getSlot(prevSlotIdx) ?: RowNode()
                return CursorPath(parentSteps + SlotStep(lastStep.nodeIndex, prevSlotIdx), prevSlotRow.children.size)
            }
            return CursorPath(parentSteps, lastStep.nodeIndex)
        }
        return cursor
    }

    fun moveRight(root: RowNode, cursor: CursorPath): CursorPath {
        val currentRow = getRowAt(root, cursor.steps)
        val safeIdx = cursor.index.coerceIn(0, currentRow.children.size)
        if (safeIdx < currentRow.children.size) {
            val nextNode = currentRow.children[safeIdx]
            return if (nextNode.slotCount() > 0) {
                CursorPath(cursor.steps + SlotStep(safeIdx, 0), 0)
            } else {
                CursorPath(cursor.steps, safeIdx + 1)
            }
        }
        if (cursor.steps.isNotEmpty()) {
            val lastStep = cursor.steps.last()
            val parentSteps = cursor.steps.dropLast(1)
            val parentRow = getRowAt(root, parentSteps)
            val parentNode = parentRow.children.getOrNull(lastStep.nodeIndex)
            if (parentNode != null && lastStep.slotIndex + 1 < parentNode.slotCount()) {
                return CursorPath(parentSteps + SlotStep(lastStep.nodeIndex, lastStep.slotIndex + 1), 0)
            }
            return CursorPath(parentSteps, (lastStep.nodeIndex + 1).coerceAtMost(parentRow.children.size))
        }
        return cursor
    }

    fun moveUp(root: RowNode, cursor: CursorPath): CursorPath? {
        if (cursor.steps.isEmpty()) return null
        val lastStep = cursor.steps.last()
        val parentSteps = cursor.steps.dropLast(1)
        val parentNode = getRowAt(root, parentSteps).children.getOrNull(lastStep.nodeIndex) ?: return null
        val targetSlot = when (parentNode) {
            is FractionNode -> if (lastStep.slotIndex == 1) 0 else null
            is SigmaNode, is ProductNode, is IntegralNode -> when (lastStep.slotIndex) {
                0, 2 -> 1
                else -> null
            }
            is LogBaseNode -> if (lastStep.slotIndex == 0) 1 else null
            else -> null
        } ?: return null
        val targetRow = parentNode.getSlot(targetSlot) ?: return null
        return CursorPath(
            steps = parentSteps + SlotStep(lastStep.nodeIndex, targetSlot),
            index = cursor.index.coerceAtMost(targetRow.children.size)
        )
    }

    fun moveDown(root: RowNode, cursor: CursorPath): CursorPath? {
        if (cursor.steps.isEmpty()) return null
        val lastStep = cursor.steps.last()
        val parentSteps = cursor.steps.dropLast(1)
        val parentNode = getRowAt(root, parentSteps).children.getOrNull(lastStep.nodeIndex) ?: return null
        val targetSlot = when (parentNode) {
            is FractionNode -> if (lastStep.slotIndex == 0) 1 else null
            is SigmaNode, is ProductNode, is IntegralNode -> when (lastStep.slotIndex) {
                1, 2 -> 0
                else -> null
            }
            is LogBaseNode -> if (lastStep.slotIndex == 1) 0 else null
            else -> null
        } ?: return null
        val targetRow = parentNode.getSlot(targetSlot) ?: return null
        return CursorPath(
            steps = parentSteps + SlotStep(lastStep.nodeIndex, targetSlot),
            index = cursor.index.coerceAtMost(targetRow.children.size)
        )
    }

    fun backspace(root: RowNode, cursor: CursorPath): EditResult {
        val currentRow = getRowAt(root, cursor.steps)
        val safeIdx = cursor.index.coerceIn(0, currentRow.children.size)
        if (safeIdx > 0) {
            val prev = currentRow.children[safeIdx - 1]
            if (prev.slotCount() == 0 || prev.isEmptyTemplate()) {
                val updatedRoot = updateRowAt(root, cursor.steps) { row ->
                    val list = row.children.toMutableList()
                    list.removeAt(safeIdx - 1)
                    row.copy(children = list)
                }
                return EditResult(updatedRoot, CursorPath(cursor.steps, safeIdx - 1))
            } else {
                val lastSlot = prev.slotCount() - 1
                val slotRow = prev.getSlot(lastSlot) ?: RowNode()
                return EditResult(root, CursorPath(cursor.steps + SlotStep(safeIdx - 1, lastSlot), slotRow.children.size))
            }
        }
        if (cursor.steps.isNotEmpty()) {
            val lastStep = cursor.steps.last()
            val parentSteps = cursor.steps.dropLast(1)
            val parentRow = getRowAt(root, parentSteps)
            val templateNode = parentRow.children.getOrNull(lastStep.nodeIndex) ?: return EditResult(root, cursor)

            if (templateNode.isEmptyTemplate()) {
                val updatedRoot = updateRowAt(root, parentSteps) { row ->
                    val list = row.children.toMutableList()
                    list.removeAt(lastStep.nodeIndex)
                    row.copy(children = list)
                }
                return EditResult(updatedRoot, CursorPath(parentSteps, lastStep.nodeIndex))
            }
            val otherSlotsEmpty = (0 until templateNode.slotCount())
                .filter { it != lastStep.slotIndex }
                .all { templateNode.getSlot(it)?.children.isNullOrEmpty() }
            if (lastStep.slotIndex == 0 && otherSlotsEmpty) {
                val content = templateNode.getSlot(0)?.children.orEmpty()
                val updatedRoot = updateRowAt(root, parentSteps) { row ->
                    val list = row.children.toMutableList()
                    list.removeAt(lastStep.nodeIndex)
                    list.addAll(lastStep.nodeIndex, content)
                    row.copy(children = list)
                }
                return EditResult(updatedRoot, CursorPath(parentSteps, lastStep.nodeIndex))
            }
            return EditResult(root, moveLeft(root, cursor))
        }
        return EditResult(root, cursor)
    }

    private fun isNumericOrIdentToken(text: String): Boolean {
        if (text.isEmpty()) return false
        return text.all { it.isDigit() || it == '.' } ||
            text in setOf("π", "e", "Ans", "A", "B", "C", "D", "E", "F", "x", "y", "z")
    }
}

object MathAstSerializer {
    fun serialize(node: MathNode): String = when (node) {
        is RowNode -> "R[" + node.children.joinToString(",") { serialize(it) } + "]"
        is TokenNode -> "T(${escape(node.text)})"
        is FractionNode -> "F{${serialize(node.numerator)};${serialize(node.denominator)}}"
        is RootNode -> if (node.degree != null) {
            "N{${serialize(node.degree)};${serialize(node.radicand)}}"
        } else {
            "Q{${serialize(node.radicand)}}"
        }
        is PowerNode -> "P{${serialize(node.exponent)}}"
        is LogBaseNode -> "L{${serialize(node.base)};${serialize(node.argument)}}"
        is SigmaNode -> "S{${serialize(node.lower)};${serialize(node.upper)};${serialize(node.body)}}"
        is ProductNode -> "M{${serialize(node.lower)};${serialize(node.upper)};${serialize(node.body)}}"
        is IntegralNode -> "I{${serialize(node.lower)};${serialize(node.upper)};${serialize(node.body)}}"
        is DerivativeNode -> "D{${serialize(node.body)};${serialize(node.atPoint)}}"
    }

    fun deserializeRow(input: String): RowNode {
        if (input.isBlank()) return RowNode()
        val parser = Parser(input)
        return (parser.parseNode() as? RowNode) ?: RowNode()
    }

    private fun escape(s: String): String = s
        .replace("\\", "\\\\")
        .replace(")", "\\)")
        .replace("(", "\\(")

    private class Parser(private val s: String) {
        private var pos = 0

        fun parseNode(): MathNode {
            if (pos >= s.length) return RowNode()
            return when (val ch = s[pos++]) {
                'R' -> parseRow()
                'T' -> parseToken()
                'F' -> {
                    expect('{'); val n = parseNode() as RowNode; expect(';'); val d = parseNode() as RowNode; expect('}')
                    FractionNode(n, d)
                }
                'Q' -> {
                    expect('{'); val r = parseNode() as RowNode; expect('}')
                    RootNode(radicand = r, degree = null)
                }
                'N' -> {
                    expect('{'); val deg = parseNode() as RowNode; expect(';'); val rad = parseNode() as RowNode; expect('}')
                    RootNode(radicand = rad, degree = deg)
                }
                'P' -> {
                    expect('{'); val e = parseNode() as RowNode; expect('}')
                    PowerNode(e)
                }
                'L' -> {
                    expect('{'); val b = parseNode() as RowNode; expect(';'); val a = parseNode() as RowNode; expect('}')
                    LogBaseNode(b, a)
                }
                'S' -> {
                    expect('{'); val lo = parseNode() as RowNode; expect(';'); val hi = parseNode() as RowNode
                    expect(';'); val body = parseNode() as RowNode; expect('}')
                    SigmaNode(lo, hi, body)
                }
                'M' -> {
                    expect('{'); val lo = parseNode() as RowNode; expect(';'); val hi = parseNode() as RowNode
                    expect(';'); val body = parseNode() as RowNode; expect('}')
                    ProductNode(lo, hi, body)
                }
                'I' -> {
                    expect('{'); val lo = parseNode() as RowNode; expect(';'); val hi = parseNode() as RowNode
                    expect(';'); val body = parseNode() as RowNode; expect('}')
                    IntegralNode(lo, hi, body)
                }
                'D' -> {
                    expect('{'); val body = parseNode() as RowNode; expect(';'); val pt = parseNode() as RowNode; expect('}')
                    DerivativeNode(body, pt)
                }
                else -> TokenNode(ch.toString())
            }
        }

        private fun parseRow(): RowNode {
            expect('[')
            val items = mutableListOf<MathNode>()
            while (pos < s.length && s[pos] != ']') {
                items.add(parseNode())
                if (pos < s.length && s[pos] == ',') pos++
            }
            expect(']')
            return RowNode(items)
        }

        private fun parseToken(): TokenNode {
            expect('(')
            val sb = StringBuilder()
            while (pos < s.length && s[pos] != ')') {
                if (s[pos] == '\\' && pos + 1 < s.length) {
                    pos++
                    sb.append(s[pos++])
                } else {
                    sb.append(s[pos++])
                }
            }
            expect(')')
            return TokenNode(sb.toString())
        }

        private fun expect(c: Char) {
            if (pos < s.length && s[pos] == c) pos++
        }
    }
}
