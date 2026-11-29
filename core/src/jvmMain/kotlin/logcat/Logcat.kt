package logcat

import org.slf4j.LoggerFactory
import java.io.PrintWriter
import java.io.StringWriter

/** Desktop stand-in for square/logcat so the shared code keeps its call sites. */
enum class LogPriority { VERBOSE, DEBUG, INFO, WARN, ERROR, ASSERT }

inline fun Any.logcat(
    priority: LogPriority = LogPriority.DEBUG,
    tag: String? = null,
    message: () -> String,
) = log(tag ?: this::class.java.simpleName.ifEmpty { "NullSeek" }, priority, message)

inline fun logcat(
    tag: String,
    priority: LogPriority = LogPriority.DEBUG,
    message: () -> String,
) = log(tag, priority, message)

@PublishedApi
internal inline fun log(
    tag: String,
    priority: LogPriority,
    message: () -> String,
) {
    val logger = LoggerFactory.getLogger(tag)
    when (priority) {
        LogPriority.VERBOSE -> if (logger.isTraceEnabled) logger.trace(message())
        LogPriority.DEBUG -> if (logger.isDebugEnabled) logger.debug(message())
        LogPriority.INFO -> if (logger.isInfoEnabled) logger.info(message())
        LogPriority.WARN -> if (logger.isWarnEnabled) logger.warn(message())
        LogPriority.ERROR, LogPriority.ASSERT -> logger.error(message())
    }
}

fun Throwable.asLog(): String = StringWriter().also { printStackTrace(PrintWriter(it)) }.toString()
