package com.intervall

class ClassTimeData {
    private var aufwaermen: Int = 0
    private var interval: Int = 0
    private var pause: Int = 0
    private var anzahl: Int = 0
    private var auslaufen: Int = 0

    fun aufwaermen(): Int {
        return aufwaermen
    }

    fun interval(): Int {
        return interval
    }

    fun pause(): Int {
        return pause
    }

    fun anzahl(): Int {
        return anzahl
    }

    fun auslaufen(): Int {
        return auslaufen
    }

    fun setAufwaermen(seconds: Int) {
        aufwaermen = seconds
    }

    fun setInterval(seconds: Int) {
        interval = seconds
    }

    fun setPause(seconds: Int) {
        pause = seconds
    }

    fun setAnzahl(amount: Int) {
        anzahl = amount
    }

    fun setAuslaufen(seconds: Int) {
        auslaufen = seconds
    }

    fun getSecondsList(): List<Int> {
        val list = mutableListOf<Int>()
        if (aufwaermen > 0) {
            list.add(aufwaermen)
        }
        for (i in 1..anzahl) {
            if (interval > 0) {
                list.add(interval)
            }
            if (pause > 0 && i != anzahl) {
                list.add(pause)
            }
        }
        if (auslaufen > 0) {
            list.add(auslaufen)
        }
        println(list)
        return list
    }

    fun getStorableString(name: String): String {
        // name;aufwaermen;intervall;pause;anzahl;auslaufen
        return "$name;${aufwaermen()};${interval()};${pause()};${anzahl()};${auslaufen()}"
    }

    companion object {
        fun fromStorableString(data: String): ClassTimeData? {
            val parts = data.split(";")
            if (parts.size != 6) {
                
                return null
            }

            val parsedData = ClassTimeData()
            parsedData.setAufwaermen(parts[1].toIntOrNull() ?: return null)
            parsedData.setInterval(parts[2].toIntOrNull() ?: return null)
            parsedData.setPause(parts[3].toIntOrNull() ?: return null)
            parsedData.setAnzahl(parts[4].toIntOrNull() ?: return null)
            parsedData.setAuslaufen(parts[5].toIntOrNull() ?: return null)
            return parsedData
        }
    }
}