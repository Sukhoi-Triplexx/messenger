package com.example.securemessenger

import android.util.Log
import java.io.*
import java.net.*
import java.security.PublicKey
import java.util.concurrent.Executors
import javax.crypto.SecretKey

class NetworkManager(
    private val serverIp: String,
    private val serverPort: Int,
    private val username: String,
    private val onMessageReceived: (Message) -> Unit,
    private val onConnectionStatusChanged: (Boolean) -> Unit
) {
    private var socket: Socket? = null
    private var outputStream: PrintWriter? = null
    private var inputStream: BufferedReader? = null
    private var isConnected = false
    private var isRunning = false
    private val executor = Executors.newSingleThreadExecutor()
    private var listenerThread: Thread? = null
    
    companion object {
        private const val TAG = "NetworkManager"
    }
    
    fun connect() {
        executor.execute {
            try {
                socket = Socket(serverIp, serverPort)
                outputStream = PrintWriter(socket?.getOutputStream(), true)
                inputStream = BufferedReader(InputStreamReader(socket?.getInputStream()))
                
                isConnected = true
                isRunning = true
                onConnectionStatusChanged(true)
                
                // Send username to server
                sendUsername()
                
                // Start listening for messages in a SEPARATE thread
                listenerThread = Thread {
                    listenForMessages()
                }
                listenerThread?.start()
            } catch (e: Exception) {
                Log.e(TAG, "Connection error: ${e.message}")
                isConnected = false
                onConnectionStatusChanged(false)
            }
        }
    }
    
    private fun sendUsername() {
        try {
            val message = NetworkMessage(
                type = "USERNAME",
                content = username,
                sender = username
            )
            sendNetworkMessage(message)
        } catch (e: Exception) {
            Log.e(TAG, "Error sending username: ${e.message}")
        }
    }
    
    private fun sendNetworkMessage(message: NetworkMessage) {
        try {
            val json = message.toJson()
            outputStream?.println(json)
            outputStream?.flush()
        } catch (e: Exception) {
            Log.e(TAG, "Error sending network message: ${e.message}")
        }
    }
    
    fun sendMessage(content: String, recipient: String? = null) {
        Log.d(TAG, "sendMessage called: isConnected=$isConnected")
        if (!isConnected) {
            Log.e(TAG, "Cannot send message: not connected")
            return
        }
        
        executor.execute {
            try {
                val message = NetworkMessage(
                    type = "MESSAGE",
                    content = content,
                    sender = username,
                    recipient = recipient
                )
                val json = message.toJson()
                Log.d(TAG, "Sending message: $json")
                outputStream?.println(json)
                outputStream?.flush()
                Log.d(TAG, "Message sent successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error sending message: ${e.message}")
                e.printStackTrace()
            }
        }
    }
    
    private fun listenForMessages() {
        Log.d(TAG, "Started listening for messages")
        try {
            while (isRunning && isConnected) {
                val line = inputStream?.readLine()
                if (line != null) {
                    Log.d(TAG, "Received message: $line")
                    val message = NetworkMessage.fromJson(line)
                    when (message.type) {
                        "MESSAGE" -> {
                            Log.d(TAG, "Processing MESSAGE from ${message.sender}")
                            val displayMessage = Message(
                                content = message.content,
                                sender = message.sender,
                                isEncrypted = false // Will be encrypted at the UI level
                            )
                            onMessageReceived(displayMessage)
                        }
                        "USER_JOINED" -> {
                            Log.d(TAG, "Processing USER_JOINED: ${message.sender}")
                            val displayMessage = Message(
                                content = "${message.sender} присоединился к чату",
                                sender = "Система",
                                isEncrypted = false
                            )
                            onMessageReceived(displayMessage)
                        }
                    }
                } else {
                    Log.w(TAG, "Received null line, connection may be closed")
                    break
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error listening for messages: ${e.message}")
            e.printStackTrace()
            isConnected = false
            onConnectionStatusChanged(false)
        }
    }
    
    fun disconnect() {
        isRunning = false
        isConnected = false
        try {
            listenerThread?.interrupt()
            outputStream?.close()
            inputStream?.close()
            socket?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing connection: ${e.message}")
        }
        onConnectionStatusChanged(false)
    }
    
    fun isConnected(): Boolean = isConnected
}