package com.v2nox.app

import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.*
import java.io.DataInputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

class ActiveProxyLatencyTest {
    @Test fun cancelInterruptsBlockedHandshake() = runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { listener ->
            listener.soTimeout = 3000
            val job = launch(Dispatchers.IO) { LocalSocks("127.0.0.1", listener.localPort, null, null).probe() }
            listener.accept().use { socket ->
                socket.soTimeout = 2000
                DataInputStream(socket.getInputStream()).readFully(ByteArray(3))
                withTimeout(1500) { job.cancelAndJoin() }
                assertEquals(-1, socket.getInputStream().read())
            }
        }
    }

    @Test fun authenticationAloneNeverPassesAndFallbackIsTried() = runBlocking {
        ServerSocket(0, 2, InetAddress.getByName("127.0.0.1")).use { listener ->
            listener.soTimeout = 3000
            val result = async(Dispatchers.IO) { LocalSocks("127.0.0.1", listener.localPort, null, null).probe() }
            val destinations = mutableSetOf<String>()
            repeat(2) {
                listener.accept().use { socket ->
                    socket.soTimeout = 2000
                    val input = DataInputStream(socket.getInputStream())
                    input.readFully(ByteArray(3))
                    socket.getOutputStream().write(byteArrayOf(5, 0))
                    input.readFully(ByteArray(4))
                    destinations += String(ByteArray(input.readUnsignedByte()).also(input::readFully))
                    socket.getOutputStream().write(byteArrayOf(5, 4))
                }
            }
            assertNull(result.await())
            assertEquals(2, destinations.size)
            assertTrue(destinations.none { SolaceLogBuffer.dumpText().contains(it) })
        }
    }

    @Test fun targetsOnlyActiveProfileAndUsesSocksRemoteDns() {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { listener ->
            listener.soTimeout = 2_000
            val observed = FutureTask {
                listener.accept().use { socket ->
                    socket.soTimeout = 2_000
                    val input = DataInputStream(socket.getInputStream())
                    assertArrayEquals(byteArrayOf(5, 1, 0), ByteArray(3).also(input::readFully))
                    socket.getOutputStream().write(byteArrayOf(5, 0))
                    assertArrayEquals(byteArrayOf(5, 1, 0, 3), ByteArray(4).also(input::readFully))
                    val host = ByteArray(input.readUnsignedByte()).also(input::readFully)
                    assertEquals(443, input.readUnsignedShort())
                    socket.getOutputStream().write(byteArrayOf(5, 4))
                    String(host, Charsets.US_ASCII)
                }
            }
            Thread(observed).apply { isDaemon = true }.start()
            ActiveProxyLatency.start("active", LocalSocks("127.0.0.1", listener.localPort, null, null))
            try {
                assertEquals(-1L, ActiveProxyLatency.measure("other"))
                assertEquals(-1L, ActiveProxyLatency.measure("active"))
                assertEquals("www.gstatic.com", observed.get(3, TimeUnit.SECONDS))
            } finally {
                ActiveProxyLatency.stop()
            }
        }
    }
}
