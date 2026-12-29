package com.example.data

import android.content.Context
import org.json.JSONArray
import java.io.IOException

class WisdomRepository(private val context: Context) {

    @Volatile
    private var cached: List<DailyWisdom>? = null

    fun loadAll(): List<DailyWisdom> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val loaded = readFromAssets()
            cached = loaded
            return loaded
        }
    }

    fun getByDayOfYear(dayOfYear: Int): DailyWisdom {
        val list = loadAll()
        val safeIndex = (dayOfYear - 1).coerceIn(0, (list.size - 1).coerceAtLeast(0))
        return list.getOrElse(safeIndex) {
            DailyWisdom(
                dayOfYear = 1,
                month = 1,
                dayOfMonth = 1,
                quote = "لقد خُلقت بجمال وروعة.",
                author = "",
                tip = "ابدأ عامك بابتسامة وثقة بنفسك.",
                goal = "ابتكر شعارًا إيجابيًا يرافقك طوال العام.",
                category = "ثقة"
            )
        }
    }

    private fun readFromAssets(): List<DailyWisdom> {
        return try {
            val raw = context.assets.open(ASSET_FILE).bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
            val array = JSONArray(raw)
            val result = ArrayList<DailyWisdom>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    DailyWisdom(
                        dayOfYear = obj.getInt("d"),
                        month = obj.getInt("m"),
                        dayOfMonth = obj.getInt("day"),
                        quote = obj.getString("q"),
                        author = obj.optString("a", ""),
                        tip = obj.getString("t"),
                        goal = obj.getString("g"),
                        category = obj.getString("c")
                    )
                )
            }
            result.sortedBy { it.dayOfYear }
        } catch (_: IOException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val ASSET_FILE = "daily_wisdom_2027.json"
    }
}
