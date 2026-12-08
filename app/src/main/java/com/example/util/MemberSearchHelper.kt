package com.example.util

import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import java.text.Normalizer

object MemberSearchHelper {

  private val bengaliDigitMap =
    mapOf(
      '০' to '0',
      '১' to '1',
      '২' to '2',
      '৩' to '3',
      '৪' to '4',
      '৫' to '5',
      '৬' to '6',
      '৭' to '7',
      '৮' to '8',
      '৯' to '9',
    )

  /**
   * Normalizes Bengali/English text:
   * - Applies Unicode NFC so `য়` (decomposed) and `য়` (precomposed), `ড়`/`ড়`, `ঢ়`/`ঢ়` match identically
   * - Converts Bengali digits (০-৯) to ASCII (0-9)
   * - Normalizes `ঃ`/`:`/punctuation into clean spaces
   */
  fun normalizeText(input: String): String {
    if (input.isBlank()) return ""
    val nfc =
      Normalizer.normalize(input, Normalizer.Form.NFC)
        .replace("\u09AF\u09BC", "\u09DF") // য + ় -> য়
        .replace("\u09A1\u09BC", "\u09DC") // ড + ় -> ড়
        .replace("\u09A2\u09BC", "\u09DD") // ঢ + ় -> ঢ়
    val sb = StringBuilder(nfc.length)
    for (ch in nfc) {
      val mapped = bengaliDigitMap[ch] ?: ch
      when {
        mapped == 'ঃ' || mapped == ':' || mapped == '।' || mapped == '.' || mapped == '-' || mapped == ',' ->
          sb.append(' ')
        else -> sb.append(mapped.lowercaseChar())
      }
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
  }

  /**
   * Produces a phonetic Latin approximation of Bengali/English text for forgiving Banglish search.
   */
  fun toPhoneticLatin(input: String): String {
    val norm = normalizeText(input)
    val sb = StringBuilder(norm.length * 2)
    for (ch in norm) {
      when (ch) {
        'অ', 'ও', 'ো' -> sb.append('o')
        'আ', 'া' -> sb.append('a')
        'ই', 'ি', 'ঈ', 'ী' -> sb.append('i')
        'উ', 'ু', 'ঊ', 'ূ' -> sb.append('u')
        'এ', 'ে' -> sb.append('e')
        'ঐ', 'ৈ' -> sb.append("oi")
        'ঔ', 'ৌ' -> sb.append("ou")
        'ৃ' -> sb.append("ri")
        'ক' -> sb.append('k')
        'খ' -> sb.append("kh")
        'গ' -> sb.append('g')
        'ঘ' -> sb.append("gh")
        'ঙ', 'ং' -> sb.append("ng")
        'চ', 'ছ' -> sb.append("ch")
        'জ', 'য' -> sb.append('j')
        'ঝ' -> sb.append("jh")
        'ঞ' -> sb.append('n')
        'ট', 'ত', 'ৎ' -> sb.append('t')
        'ঠ', 'থ' -> sb.append("th")
        'ড', 'দ' -> sb.append('d')
        'ঢ', 'ধ' -> sb.append("dh")
        'ড়', 'ঢ়', 'র' -> sb.append('r')
        'ণ', 'ন' -> sb.append('n')
        'প' -> sb.append('p')
        'ফ' -> sb.append('f')
        'ব' -> sb.append('b')
        'ভ' -> sb.append("bh")
        'ম' -> sb.append('m')
        'য়' -> sb.append('y')
        'ল' -> sb.append('l')
        'শ', 'ষ', 'স' -> sb.append('s')
        'হ' -> sb.append('h')
        'ঁ', '্', '়' -> Unit
        else -> sb.append(ch)
      }
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
  }

  private fun toConsonantSkeleton(latinOrBanglish: String): String {
    val canonical =
      latinOrBanglish
        .lowercase()
        .replace("ph", "f")
        .replace("bh", "b")
        .replace("kh", "k")
        .replace("gh", "g")
        .replace("th", "t")
        .replace("dh", "d")
        .replace("jh", "j")
        .replace("sh", "s")
        .replace("ch", "c")
        .replace('v', 'b')
        .replace('z', 'j')
        .replace('q', 'k')
        .replace('w', 'o')
        .replace('y', 'i')
    val sb = StringBuilder(canonical.length)
    var last = '\u0000'
    for (ch in canonical) {
      if (ch in 'a'..'z' && ch !in "aeiou") {
        if (ch != last) {
          sb.append(ch)
          last = ch
        }
      } else if (ch in '0'..'9') {
        sb.append(ch)
        last = ch
      } else if (ch == ' ') {
        if (sb.isNotEmpty() && sb.last() != ' ') sb.append(' ')
        last = '\u0000'
      }
    }
    return sb.toString().trim()
  }

  /**
   * Filters and ranks members matching [query].
   * Supports:
   * - Bengali Unicode normalization (`য়`/`য়`, `ড়`/`ড়`, etc.)
   * - Bengali & English numbers (`১২` or `12` matches `MEM-012` / phone)
   * - Multi-token search across Name, ID, Role, Father's Name, House Name, Country, City, Phone
   * - Banglish phonetic search (e.g. `ibrahim`, `karim`, `riyad`, `mahfuz`, `sohel`, `dubai`)
   */
  fun filterAndRankMembers(members: List<Member>, query: String): List<Member> {
    val cleanQuery = normalizeText(query)
    if (cleanQuery.isEmpty()) return members

    val tokens = cleanQuery.split(' ').filter { it.isNotEmpty() }
    val digitsOnlyQuery = cleanQuery.filter { it.isDigit() }

    return members
      .mapNotNull { member ->
        val score = scoreMember(member, cleanQuery, tokens, digitsOnlyQuery)
        if (score > 0) member to score else null
      }
      .sortedByDescending { it.second }
      .map { it.first }
  }

  private fun scoreMember(
    member: Member,
    cleanQuery: String,
    tokens: List<String>,
    digitsOnlyQuery: String,
  ): Int {
    val codeNorm = normalizeText(member.memberCode)
    val codeDigits = member.memberCode.filter { it.isDigit() }
    val nameNorm = normalizeText(member.fullName)
    val roleNorm = normalizeText("${member.role} ${FoundationLabels.compactRoleLabel(member.role)}")
    val fatherNorm = normalizeText(member.fatherName)
    val houseNorm = normalizeText(member.houseName)
    val extraNorm =
      normalizeText("${member.country} ${member.city} ${member.villageArea} ${member.phone} ${member.bloodGroup}")

    val allNorm = "$codeNorm $nameNorm $roleNorm $fatherNorm $houseNorm $extraNorm"
    val allPhonetic = toPhoneticLatin(allNorm)
    val namePhonetic = toPhoneticLatin(member.fullName)
    val allSkeleton = toConsonantSkeleton(allPhonetic)
    val nameSkeleton = toConsonantSkeleton(namePhonetic)

    val allTokensMatch =
      tokens.all { token ->
        val isAscii = token.all { it.code < 128 }
        val tokenSkel = if (isAscii && token.length >= 2) toConsonantSkeleton(token) else ""
        allNorm.contains(token) ||
          (isAscii && allPhonetic.contains(token)) ||
          (tokenSkel.length >= 2 && allSkeleton.contains(tokenSkel))
      }

    if (!allTokensMatch) return 0

    var score = 10
    if (codeNorm == cleanQuery || (digitsOnlyQuery.isNotEmpty() && codeDigits.toIntOrNull() == digitsOnlyQuery.toIntOrNull())) {
      score += 500
    } else if (codeNorm.contains(cleanQuery)) {
      score += 320
    }
    if (nameNorm.startsWith(cleanQuery)) {
      score += 400
    } else if (nameNorm.contains(cleanQuery)) {
      score += 280
    } else if (namePhonetic.contains(cleanQuery)) {
      score += 240
    } else if (cleanQuery.all { it.code < 128 } && toConsonantSkeleton(cleanQuery).let { it.length >= 2 && nameSkeleton.contains(it) }) {
      score += 140
    }
    if (fatherNorm.contains(cleanQuery) || houseNorm.contains(cleanQuery)) {
      score += 120
    }
    if (roleNorm.contains(cleanQuery)) {
      score += 80
    }
    return score
  }
}
