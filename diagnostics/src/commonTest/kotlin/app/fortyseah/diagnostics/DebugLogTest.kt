package app.fortyseah.diagnostics

import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DebugLogTest {
    private val folder = Path(SystemTemporaryDirectory, "debug-log-test-${Random.nextLong()}")
    private val file = Path(folder, "debug.log")

    @BeforeTest
    fun start() = DebugLog.start(folder.toString())

    @AfterTest
    fun turnOff() {
        DebugLog.turn(false)
        SystemFileSystem.delete(folder, mustExist = false)
    }

    @Test
    fun offKeepsNothing() {
        assertTrue(DebugLog.available)
        assertFalse(DebugLog.on)
        DebugLog.note("opened")
        assertEquals(emptyList(), DebugLog.lines())
        assertFalse(SystemFileSystem.exists(file))
    }

    @Test
    fun onKeepsTheLastLinesAcrossARestartAndOffDeletesThem() {
        DebugLog.turn(true)
        repeat(3 * DebugLog.KEEP) { DebugLog.note("line $it") }
        DebugLog.start(folder.toString())
        assertTrue(DebugLog.on)
        val lines = DebugLog.lines()
        assertEquals(DebugLog.KEEP, lines.size)
        assertTrue(lines.last().endsWith("  line ${3 * DebugLog.KEEP - 1}"), lines.last())
        DebugLog.turn(false)
        assertFalse(SystemFileSystem.exists(file))
        assertEquals(emptyList(), DebugLog.lines())
    }
}
