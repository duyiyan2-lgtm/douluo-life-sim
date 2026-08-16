package com.douluo.lifesim.data

object MessageParser {

    private val dialogue = Regex("""^>\s*\*?\*?(.+?)：\*?\*?\s*(.+)$""")
    private val numbered = Regex("""^\s*(?:\d+[\.、\)]\s*|[-•]\s*)(.+)$""")
    private val panelTitle = Regex("""【([^】]*面板)】""")
    private val noticePrefix = Regex("""^【(任务更新|奖励发放|背包变动)】""")

    fun parse(raw: String): List<ContentBlock> {
        val text = raw.trim()
        if (text.isEmpty()) return emptyList()

        if (looksLikePanel(text)) {
            val title = panelTitle.find(text)?.groupValues?.get(1) ?: "面板"
            val tables = parseTables(text)
            val leftover = stripTables(text)
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("武魂") && !it.contains("｜") }
            val blocks = mutableListOf<ContentBlock>()
            leftover.filter { !it.startsWith("【") || !it.endsWith("】") }
                .take(3)
                .forEach { if (!it.startsWith("|")) blocks.add(ContentBlock.Narration(it)) }
            blocks.add(ContentBlock.Panel(title, tables.ifEmpty { listOf(plainTable(text)) }))
            return blocks
        }

        val lines = text.lines()
        val choiceStart = findChoiceStart(lines)
        val body = if (choiceStart >= 0) lines.subList(0, choiceStart) else lines
        val choiceLines = if (choiceStart >= 0) lines.subList(choiceStart, lines.size) else emptyList()

        val blocks = mutableListOf<ContentBlock>()
        val buf = StringBuilder()

        fun flushNarration() {
            val n = buf.toString().trim()
            if (n.isNotEmpty()) blocks.add(ContentBlock.Narration(n))
            buf.clear()
        }

        for (line in body) {
            val t = line.trim()
            if (t.isEmpty()) {
                flushNarration()
                continue
            }
            val dlg = dialogue.find(t)
            if (dlg != null) {
                flushNarration()
                blocks.add(ContentBlock.Dialogue(dlg.groupValues[1].trim(), dlg.groupValues[2].trim()))
                continue
            }
            if (noticePrefix.containsMatchIn(t) || t.startsWith("=== ")) {
                flushNarration()
                blocks.add(ContentBlock.Notice(t))
                continue
            }
            if (buf.isNotEmpty()) buf.append('\n')
            buf.append(t)
        }
        flushNarration()

        val choices = parseChoices(choiceLines)
        if (choices.isNotEmpty()) {
            blocks.add(ContentBlock.Choices(choices))
        } else if (choiceLines.isNotEmpty()) {
            val extra = choiceLines.joinToString("\n").trim()
            if (extra.isNotEmpty()) blocks.add(ContentBlock.Narration(extra))
        }
        return blocks.ifEmpty { listOf(ContentBlock.Narration(text)) }
    }

    private fun looksLikePanel(text: String): Boolean {
        if (panelTitle.containsMatchIn(text)) return true
        if (text.contains("| 项目 |") || text.contains("| 类型 |") || text.contains("| 可前往 |")) return true
        val tableCount = text.lines().count { it.trim().startsWith("|") }
        return tableCount >= 3 && PANEL_ACTIONS.any { text.contains(it) }
    }

    private fun parseTables(text: String): List<MdTable> {
        val tables = mutableListOf<MdTable>()
        val lines = text.lines()
        var i = 0
        var pendingCaption: String? = null
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t.isNotEmpty() && !t.startsWith("|") && !t.startsWith(">") &&
                !t.startsWith("===") && t.length <= 16
            ) {
                pendingCaption = t.trim('#', '*', ' ')
            }
            if (t.startsWith("|")) {
                val chunk = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    chunk.add(lines[i].trim())
                    i++
                }
                parseOneTable(chunk, pendingCaption)?.let { tables.add(it) }
                pendingCaption = null
                continue
            }
            i++
        }
        return tables
    }

    private fun parseOneTable(chunk: List<String>, caption: String?): MdTable? {
        val rows = chunk
            .filter { line -> !line.replace("|", "").replace("-", "").replace(":", "").isBlank() }
            .map { line ->
                line.trim()
                    .removePrefix("|")
                    .removeSuffix("|")
                    .split("|")
                    .map { it.trim().trim('*') }
            }
            .filter { it.any { cell -> cell.isNotBlank() } }
        if (rows.isEmpty()) return null
        val headers = rows.first()
        val data = rows.drop(1)
        return MdTable(caption, headers, data)
    }

    private fun stripTables(text: String): String =
        text.lines().filterNot { it.trim().startsWith("|") }.joinToString("\n")

    private fun plainTable(text: String): MdTable {
        val rows = text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("\\") }
            .take(24)
            .map { listOf(it) }
        return MdTable(null, listOf("内容"), rows)
    }

    private fun findChoiceStart(lines: List<String>): Int {
        for (i in lines.indices.reversed()) {
            val t = lines[i].trim()
            if (t.isEmpty()) continue
            if (t.contains("自由行动")) {
                var start = i
                while (start > 0 && numbered.containsMatchIn(lines[start - 1].trim())) {
                    start--
                }
                if (numbered.containsMatchIn(lines[start].trim()) || t.contains("自由行动")) {
                    return start
                }
            }
        }
        val lastBlock = lines.indexOfLast { numbered.containsMatchIn(it.trim()) }
        if (lastBlock >= 0) {
            val consecutive = lines.drop(lastBlock.coerceAtLeast(0))
                .count { it.isBlank() || numbered.containsMatchIn(it.trim()) }
            if (consecutive >= 2) {
                var start = lastBlock
                while (start > 0 && numbered.containsMatchIn(lines[start - 1].trim())) start--
                return start
            }
        }
        return -1
    }

    private fun parseChoices(lines: List<String>): List<Choice> {
        val items = mutableListOf<Choice>()
        for (line in lines) {
            val t = line.trim()
            if (t.isEmpty()) continue
            val m = numbered.find(t)
            val body = (m?.groupValues?.get(1) ?: t).trim()
            if (body.isEmpty()) continue
            val parts = body.split(Regex("""\s*[—–-]\s*代价[:：]\s*"""), limit = 2)
            val label = parts[0]
                .removePrefix("选项")
                .trim('：', ':', ' ')
            val cost = parts.getOrNull(1)?.trim()
            items.add(Choice(label, cost))
        }
        return items.filter { it.label.isNotBlank() }
    }
}
