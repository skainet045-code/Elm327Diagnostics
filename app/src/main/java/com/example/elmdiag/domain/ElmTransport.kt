package com.example.elmdiag.domain

interface ElmTransport {
    suspend fun connect()
    suspend fun disconnect()
    suspend fun sendCommand(cmd: String): String
    fun isConnected(): Boolean
}
