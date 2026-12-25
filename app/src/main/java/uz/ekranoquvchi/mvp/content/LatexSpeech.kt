package uz.ekranoquvchi.mvp.content

/**
 * LaTeX matematik yozuvini o'zbekcha nutqqa aylantiradi (v45): sun'iy intellekt javoblari, Telegram va o'quv matnlarida
 * "\frac{a}{b}", "x^2", "\sqrt{x}", "\sum_{i=1}^{n}", "\int_a^b" kabi yozuvlar.
 * Faqat $...$, $$...$$, \(...\), \[...\] ichidagi yoki yalang'och buyruqli (\frac, \sqrt...) qismlar o'zgaradi; oddiy matn
 * (masalan, "$5 va $10" narxlari) o'zgarmaydi. Tarmoqsiz, Android'siz: oddiy JVM'da sinaladi.
 * O'zbekcha aytilishlar taxminiy (ScienceMath bilan bir xil so'zlar): lingvist va o'qituvchi bilan tasdiqlanishi kerak.
 */
object LatexSpeech {
    private val DELIMITED = Regex(
        "\\$\\$(.+?)\\$\\$|\\\\\\[(.+?)\\\\\\]|\\\\\\((.+?)\\\\\\)|\\$([^\\n$]{1,200}?)\\$",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val BARE = Regex("\\\\(frac|dfrac|sqrt|sum|prod|int|lim|alpha|beta|gamma|delta|theta|lambda|pi|sigma|omega|cdot|times|leq|geq|neq|infty)(?![A-Za-z])")

    private val SIMPLE: Map<String, String> = mapOf(
        "alpha" to "alfa", "beta" to "beta", "gamma" to "gamma", "delta" to "delta", "epsilon" to "epsilon",
        "varepsilon" to "epsilon", "zeta" to "zeta", "eta" to "eta", "theta" to "teta", "vartheta" to "teta",
        "iota" to "yota", "kappa" to "kappa", "lambda" to "lambda", "mu" to "mu", "nu" to "nyu", "xi" to "ksi",
        "pi" to "pi", "rho" to "ro", "sigma" to "sigma", "tau" to "tau", "upsilon" to "ipsilon", "phi" to "fi",
        "varphi" to "fi", "chi" to "xi", "psi" to "psi", "omega" to "omega",
        "Gamma" to "katta gamma", "Delta" to "katta delta", "Theta" to "katta teta", "Lambda" to "katta lambda",
        "Pi" to "katta pi", "Sigma" to "katta sigma", "Phi" to "katta fi", "Psi" to "katta psi", "Omega" to "katta omega",
        "cdot" to "ko'paytirish", "times" to "ko'paytirish", "ast" to "ko'paytirish", "div" to "bo'lish",
        "pm" to "plyus minus", "mp" to "minus plyus",
        "leq" to "kichik yoki teng", "le" to "kichik yoki teng", "geq" to "katta yoki teng", "ge" to "katta yoki teng",
        "neq" to "teng emas", "ne" to "teng emas", "approx" to "taxminan teng", "equiv" to "ekvivalent",
        "sim" to "o'xshash", "propto" to "proporsional", "ll" to "juda kichik", "gg" to "juda katta",
        "infty" to "cheksizlik", "to" to "intiladi", "rightarrow" to "intiladi", "leftarrow" to "chapga yo'nalgan strelka",
        "Rightarrow" to "demak", "implies" to "demak", "Leftrightarrow" to "teng kuchli", "iff" to "teng kuchli",
        "in" to "tegishli", "notin" to "tegishli emas", "subset" to "qism to'plam", "subseteq" to "qism to'plam yoki teng",
        "cup" to "birlashma", "cap" to "kesishma", "emptyset" to "bo'sh to'plam", "varnothing" to "bo'sh to'plam",
        "forall" to "har qanday", "exists" to "mavjud", "neg" to "inkor", "land" to "va", "lor" to "yoki",
        "angle" to "burchak", "triangle" to "uchburchak", "perp" to "perpendikulyar", "parallel" to "parallel",
        "circ" to "daraja", "degree" to "daraja", "prime" to "shtrix", "partial" to "xususiy hosila", "nabla" to "nabla",
        "ldots" to "va hokazo", "dots" to "va hokazo", "cdots" to "va hokazo", "vdots" to "va hokazo",
        "sin" to "sinus", "cos" to "kosinus", "tan" to "tangens", "tg" to "tangens", "cot" to "kotangens",
        "ctg" to "kotangens", "sec" to "sekans", "csc" to "kosekans", "arcsin" to "arksinus", "arccos" to "arkkosinus",
        "arctan" to "arktangens", "sinh" to "giperbolik sinus", "cosh" to "giperbolik kosinus", "tanh" to "giperbolik tangens",
        "log" to "logarifm", "ln" to "natural logarifm", "lg" to "o'nli logarifm", "exp" to "eksponenta",
        "min" to "minimum", "max" to "maksimum", "det" to "determinant", "gcd" to "eng katta umumiy bo'luvchi",
        "mod" to "modul bo'yicha", "bmod" to "modul bo'yicha", "pmod" to "modul bo'yicha",
        "quad" to "", "qquad" to "", "displaystyle" to "", "limits" to "", "nolimits" to "", "mathrm" to "", "textstyle" to "",
    )

    /** Matnda LaTeX bormi (convert o'zgartiradigan bo'lsa true). */
    fun hasMath(text: String): Boolean = convert(text) != text

    /** LaTeX qismlari nutq matniga aylantiriladi; LaTeX bo'lmasa matn o'zgarishsiz (o'sha obyekt) qaytadi. */
    fun convert(text: String): String {
        if (text.indexOf('\\') < 0 && text.indexOf('$') < 0) return text
        var changed = false
        val replaced = DELIMITED.replace(text) { m ->
            val inner = m.groups[1]?.value ?: m.groups[2]?.value ?: m.groups[3]?.value ?: m.groups[4]?.value ?: ""
            val single = m.groups[4] != null
            if (single && (inner.isEmpty() || inner.first().isWhitespace() || inner.last().isWhitespace() || !inner.any { c -> c.isLetter() })) {
                m.value
            } else {
                changed = true
                " " + toSpeech(inner) + " "
            }
        }
        if (changed) return tidy(replaced)
        if (BARE.containsMatchIn(text)) return tidy(toSpeech(text))
        return text
    }

    /** Bitta formulani nutqqa aylantiradi (delimitersiz). */
    fun toSpeech(src: String): String {
        val p = Cursor(src)
        return tidy(sequence(p, null))
    }

    private const val MAX_DEPTH = 60

    private fun nested(src: String, depth: Int): String = tidy(sequence(Cursor(src, depth + 1), null))

    private class Cursor(val s: String, var depth: Int = 0) {
        var i = 0
        fun more() = i < s.length
        fun peek(): Char = s[i]
    }

    private fun tidy(s: String): String =
        s.replace(Regex("\\s+"), " ").replace(Regex(" ([,.;:])"), "$1").trim()

    private fun skipSpaces(p: Cursor) {
        while (p.more() && p.peek() == ' ') p.i++
    }

    private fun sequence(p: Cursor, stop: Char?): String {
        if (p.depth >= MAX_DEPTH) {
            // Bundan chuqur formula o'qib tushuntirilmaydi: qolgani belgilarsiz, oddiy matn sifatida
            val rest = p.s.substring(p.i)
            p.i = p.s.length
            return rest.replace(Regex("[{}^_\\\\]+"), " ")
        }
        p.depth++
        val sb = StringBuilder()
        while (p.more()) {
            val c = p.peek()
            if (stop != null && c == stop) break
            when (c) {
                '\\' -> sb.append(' ').append(command(p)).append(' ')
                '{' -> {
                    p.i++
                    sb.append(' ').append(sequence(p, '}')).append(' ')
                    if (p.more()) p.i++
                }
                '^' -> {
                    p.i++
                    sb.append(' ').append(power(atom(p))).append(' ')
                }
                '_' -> {
                    p.i++
                    sb.append(" indeks ").append(atom(p)).append(' ')
                }
                '+' -> { sb.append(" plyus "); p.i++ }
                '-' -> { sb.append(" minus "); p.i++ }
                '=' -> { sb.append(" teng "); p.i++ }
                '<' -> { sb.append(" kichik "); p.i++ }
                '>' -> { sb.append(" katta "); p.i++ }
                '*' -> { sb.append(" ko'paytirish "); p.i++ }
                '/' -> { sb.append(" bo'lish "); p.i++ }
                '!' -> { sb.append(" faktorial "); p.i++ }
                '%' -> { sb.append(" foiz "); p.i++ }
                '(' -> { sb.append(" qavs ochiladi "); p.i++ }
                ')' -> { sb.append(" qavs yopiladi "); p.i++ }
                '|' -> { sb.append(" modul "); p.i++ }
                '~', '&', '[', ']' -> { sb.append(' '); p.i++ }
                else -> { sb.append(c); p.i++ }
            }
        }
        p.depth--
        return sb.toString()
    }

    /** {...} guruhning xom matni yoki bitta belgi/buyruq. */
    private fun rawAtom(p: Cursor): String {
        skipSpaces(p)
        if (!p.more()) return ""
        val c = p.peek()
        if (c == '{') {
            var depth = 0
            val start = p.i + 1
            while (p.more()) {
                val ch = p.peek()
                if (ch == '{') depth++
                if (ch == '}') {
                    depth--
                    if (depth == 0) break
                }
                p.i++
            }
            val raw = p.s.substring(start, minOf(p.i, p.s.length))
            if (p.more()) p.i++
            return raw
        }
        if (c == '\\') {
            val start = p.i
            p.i++
            if (p.more() && p.peek().isLetter()) {
                while (p.more() && p.peek().isLetter()) p.i++
            } else if (p.more()) {
                p.i++
            }
            return p.s.substring(start, p.i)
        }
        p.i++
        return c.toString()
    }

    private fun atom(p: Cursor): String = tidy(sequence(Cursor(rawAtom(p), p.depth), null))

    private fun power(x: String): String = when (x.trim()) {
        "2" -> "kvadrat"
        "3" -> "kub"
        // 90^\circ va f^\prime: ko'rsatkich emas, belgining o'zi o'qiladi
        "daraja", "shtrix" -> x.trim()
        else -> "ning $x darajasi"
    }

    private fun fraction(a: String, b: String): String {
        val na = a.trim().toIntOrNull()
        val nb = b.trim().toIntOrNull()
        if (na != null && nb != null && na in 0..999 && nb in 2..999) return UzNumbers.ablative(nb) + " " + UzNumbers.words(na)
        return "kasr, surati $a, maxraji $b, kasr tugadi"
    }

    private fun root(index: String?, x: String): String {
        val single = !x.trim().contains(' ')
        val name = when (index?.trim()) {
            null, "" -> "kvadrat ildiz"
            "2" -> "kvadrat ildiz"
            "3" -> "kub ildiz"
            else -> "$index darajali ildiz"
        }
        return if (single) "$x ning ${name}i" else "$name ostida $x, ildiz tugadi"
    }

    private fun command(p: Cursor): String {
        p.i++ // '\'
        if (!p.more()) return ""
        if (!p.peek().isLetter()) {
            val ch = p.peek()
            p.i++
            return when (ch) {
                '{' -> "figurali qavs ochiladi"
                '}' -> "figurali qavs yopiladi"
                '%' -> "foiz"
                '|' -> "norma"
                ',', ';', ':', '!', ' ', '\\' -> ""
                else -> ch.toString()
            }
        }
        val start = p.i
        while (p.more() && p.peek().isLetter()) p.i++
        val name = p.s.substring(start, p.i)
        return when (name) {
            "frac", "dfrac", "tfrac" -> {
                val a = atom(p)
                val b = atom(p)
                fraction(a, b)
            }
            "sqrt" -> {
                skipSpaces(p)
                var idx: String? = null
                if (p.more() && p.peek() == '[') {
                    p.i++
                    idx = tidy(sequence(p, ']'))
                    if (p.more()) p.i++
                }
                root(idx, atom(p))
            }
            "sum", "prod", "int", "iint", "oint", "lim" -> bigOperator(name, p)
            "text", "textbf", "textit", "mathbf", "mathit", "mathrm", "operatorname", "mbox", "boldsymbol" -> atom(p)
            "mathbb" -> when (val k = atom(p).trim()) {
                "N" -> "natural sonlar to'plami"
                "Z" -> "butun sonlar to'plami"
                "Q" -> "ratsional sonlar to'plami"
                "R" -> "haqiqiy sonlar to'plami"
                "C" -> "kompleks sonlar to'plami"
                else -> k
            }
            "left", "right", "big", "Big", "bigg", "Bigg" -> ""
            "vec", "overrightarrow" -> atom(p) + " vektor"
            "overline", "bar" -> atom(p) + " ustiga chiziq"
            "hat" -> atom(p) + " shapkali"
            "tilde" -> atom(p) + " tilda"
            "binom" -> {
                val n = atom(p)
                val k = atom(p)
                "$n dan $k ta kombinatsiya"
            }
            else -> SIMPLE[name] ?: name
        }
    }

    private fun bigOperator(name: String, p: Cursor): String {
        var lower: String? = null
        var upper: String? = null
        for (round in 0 until 2) {
            skipSpaces(p)
            if (!p.more()) break
            if (p.peek() == '_' && lower == null) {
                p.i++
                lower = rawAtom(p)
            } else if (p.peek() == '^' && upper == null) {
                p.i++
                upper = rawAtom(p)
            } else {
                break
            }
        }
        val lo = lower?.let { nested(it, p.depth) }
        val up = upper?.let { nested(it, p.depth) }
        if (name == "lim") {
            val raw = lower ?: return "limit"
            val parts = raw.split("\\to", "\\rightarrow")
            if (parts.size == 2) {
                val v = nested(parts[0], p.depth)
                val a = nested(parts[1], p.depth)
                return "$v $a ga intilganda limit"
            }
            return "$lo bo'yicha limit"
        }
        val word = when (name) {
            "sum" -> "yig'indi"
            "prod" -> "ko'paytma"
            "int" -> "integral"
            "iint" -> "ikki karrali integral"
            else -> "kontur integrali"
        }
        return when {
            lo != null && up != null -> "$lo dan $up gacha $word"
            lo != null -> "$lo bo'yicha $word"
            up != null -> "$up gacha $word"
            else -> word
        }
    }
}
