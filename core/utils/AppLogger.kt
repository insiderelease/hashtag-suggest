package com.hashtagsuggest.core.utils

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Logger interno per il debug dell'applicazione.
 * 
 * Salva i log in un file rolling nella cache dell'app.
 * - Max size: 200 KB
    * Quando il file supera questa dimensione, viene rinominato e ne viene creato uno nuovo
 * - Max files: 2 (current + 1 backup)
 * 
 * NOTA: Questo logger è separato da Timber e serve per avere un log persistente
 * che l'utente può consultare in caso di problemi.
 */
class AppLogger(private val context: Context) {

    companion object {
        private const val LOG_FILE_NAME = "app_log.txt"
        private const val LOG_FILE_BACKUP = "app_log_old.txt"
        private const val MAX_LOG_SIZE = 200 * 1024 // 200 KB
        private const val MAX_LOG_FILES = 2
    }

    private val logFile: File
        get() = File(context.cacheDir, LOG_FILE_NAME)

    private val backupFile: File
        get() = File(context.cacheDir, LOG_FILE_BACKUP)

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())

    init {
        // Assicurati che il file esista
        if (!logFile.exists()) {
            logFile.createNewFile()
        }
    }

    /**
     * Scrive un messaggio di log.
     * 
     * @param level Livello del log (D, I, W, E)
     * @param tag Tag del log
     * @param message Messaggio
     */
    suspend fun log(level: String, tag: String, message: String) = withContext(Dispatchers.IO) {
        try {
            // Verifica dimensione file e ruota se necessario
            rotateLogIfNeeded()

            // Formatta il messaggio
            val timestamp = dateFormat.format(Date())
            val logLine = "$timestamp [$level] $tag: $message\n"

            // Scrivi nel file
            logFile.appendText(logLine)
        } catch (e: Exception) {
            Timber.e(e, "Errore nella scrittura del log")
        }
    }

    /**
     * Scrive un log di debug.
     */
    suspend fun d(tag: String, message: String) {
        log("D", tag, message)
    }

    /**
     * Scrive un log di info.
     */
    suspend fun i(tag: String, message: String) {
        log("I", tag, message)
    }

    /**
     * Scrive un log di warning.
     */
    suspend fun w(tag: String, message: String) {
        log("W", tag, message)
    }

    /**
     * Scrive un log di errore.
     */
    suspend fun e(tag: String, message: String, throwable: Throwable? = null) {
        val fullMessage = if (throwable != null) {
            "$message\n${throwable.stackTraceToString()}"
        } else {
            message
        }
        log("E", tag, fullMessage)
    }

    /**
     * Legge tutto il contenuto del log.
     */
    suspend fun readLog(): String = withContext(Dispatchers.IO) {
        try {
            if (logFile.exists()) {
                logFile.readText()
            } else {
                ""
            }
        } catch (e: Exception) {
            Timber.e(e, "Errore nella lettura del log")
            ""
        }
    }

    /**
     * Legge le ultime N righe del log.
     */
    suspend fun readLastLines(lines: Int = 50): List<String> = withContext(Dispatchers.IO) {
        try {
            if (!logFile.exists()) return@withContext emptyList()

            val allLines = logFile.readLines()
            if (allLines.size <= lines) {
                allLines
            } else {
                allLines.takeLast(lines)
            }
        } catch (e: Exception) {
            Timber.e(e, "Errore nella lettura delle ultime righe del log")
            emptyList()
        }
    }

    /**
     * Cancella tutti i log.
     */
    suspend fun clearLog() = withContext(Dispatchers.IO) {
        try {
            logFile.writeText("")
            if (backupFile.exists()) {
                backupFile.delete()
            }
            Timber.d("Log cancellato")
        } catch (e: Exception) {
            Timber.e(e, "Errore nella cancellazione del log")
        }
    }

    /**
     * Ottiene la dimensione del file di log in bytes.
     */
    fun getLogSize(): Long {
        return if (logFile.exists()) logFile.length() else 0
    }

    /**
     * Verifica se il file di log supera la dimensione massima e lo ruota.
     */
    private suspend fun rotateLogIfNeeded() = withContext(Dispatchers.IO) {
        try {
            if (logFile.exists() && logFile.length() > MAX_LOG_SIZE) {
                // Cancella il backup esistente
                if (backupFile.exists()) {
                    backupFile.delete()
                }
                
                // Rinomina il file corrente in backup
                logFile.renameTo(backupFile)
                
                // Crea un nuovo file vuoto
                logFile.createNewFile()
                
                Timber.d("Log ruotato")
            }
        } catch (e: Exception) {
            Timber.e(e, "Errore nella rotazione del log")
        }
    }

    /**
     * Condivide il file di log.
     */
    fun getLogFile(): File {
        return logFile
    }
}

/**
 * Tree di Timber che scrive anche sul file di log interno.
 */
class FileLoggingTree(private val appLogger: AppLogger) : Timber.Tree() {
    
    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        val level = when (priority) {
            android.util.Log.DEBUG -> "D"
            android.util.Log.INFO -> "I"
            android.util.Log.WARN -> "W"
            android.util.Log.ERROR -> "E"
            else -> "?"
        }
        
        // Usa una coroutine per scrivere sul file
        kotlinx.coroutines.GlobalScope.launch {
            appLogger.log(level, tag ?: "Unknown", message)
            t?.let {
                appLogger.log(level, tag ?: "Unknown", it.stackTraceToString())
            }
        }
    }
}
