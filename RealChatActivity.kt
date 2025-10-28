package com.example.securemessenger

import android.app.AlertDialog
import android.media.RingtoneManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.security.KeyPair
import javax.crypto.SecretKey

class RealChatActivity : AppCompatActivity() {
    private lateinit var messageAdapter: MessageAdapter
    private lateinit var messagesRecyclerView: RecyclerView
    private lateinit var messageEditText: EditText
    private lateinit var sendButton: com.google.android.material.floatingactionbutton.FloatingActionButton
    private lateinit var statusText: TextView
    private lateinit var typingIndicator: TextView
    
    // Криптографические ключи
    private lateinit var rsaKeyPair: KeyPair
    private lateinit var aesKey: SecretKey
    
    // Сетевой менеджер
    private var networkManager: NetworkManager? = null
    private var username: String = "Пользователь"
    private var serverIp: String = "192.168.1.100"
    private var serverPort: Int = 8080
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)
        
        try {
            initViews()
            initCrypto()
            setupRecyclerView()
            setupClickListeners()
            showConnectionDialog()
            
            // Добавляем приветственное сообщение
            messageAdapter.addMessage(
                Message(
                    content = "Добро пожаловать в Secure Messenger! Подключитесь к серверу для начала общения.",
                    sender = "Система",
                    isEncrypted = false
                )
            )
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка инициализации: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
            finish()
        }
    }
    
    private fun initViews() {
        try {
            messagesRecyclerView = findViewById(R.id.messages_recycler_view)
            messageEditText = findViewById(R.id.message_edit_text)
            sendButton = findViewById(R.id.send_button)
            statusText = findViewById(R.id.status_text)
            typingIndicator = findViewById(R.id.typing_indicator)
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка поиска элементов: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
            throw e
        }
    }
    
    private fun initCrypto() {
        try {
            rsaKeyPair = CryptoUtils.generateRSAKeyPair()
            // Используем общий предопределённый AES ключ для всех клиентов
            // В реальном приложении ключи должны обмениваться через RSA
            aesKey = CryptoUtils.getSharedAESKey()
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка инициализации криптографии: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun setupRecyclerView() {
        messageAdapter = MessageAdapter(mutableListOf(), username)
        messagesRecyclerView.apply {
            adapter = messageAdapter
            layoutManager = LinearLayoutManager(this@RealChatActivity)
        }
    }
    
    private fun setupClickListeners() {
        sendButton.setOnClickListener {
            val messageText = messageEditText.text.toString().trim()
            if (messageText.isNotEmpty()) {
                sendMessage(messageText)
                messageEditText.setText("")
            }
        }
        
        // Индикатор "печатает..."
        messageEditText.addTextChangedListener(object : TextWatcher {
            private val typingHandler = Handler(Looper.getMainLooper())
            private var isTyping = false
            
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!isTyping && s?.isNotEmpty() == true) {
                    isTyping = true
                    // Можно отправить сигнал на сервер
                }
                typingHandler.removeCallbacksAndMessages(null)
                typingHandler.postDelayed({
                    isTyping = false
                }, 1000)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }
    
    private fun showConnectionDialog() {
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
        }
        
        val usernameEditText = EditText(this).apply {
            hint = "Имя пользователя"
            setText(username)
        }
        
        val ipEditText = EditText(this).apply {
            hint = "IP адрес сервера"
            setText(serverIp)
        }
        
        val portEditText = EditText(this).apply {
            hint = "Порт"
            setText(serverPort.toString())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        
        dialogView.addView(usernameEditText)
        dialogView.addView(ipEditText)
        dialogView.addView(portEditText)
        
        AlertDialog.Builder(this)
            .setTitle("Подключение к серверу")
            .setView(dialogView)
            .setPositiveButton("Подключиться") { _, _ ->
                username = usernameEditText.text.toString().trim().takeIf { it.isNotEmpty() } ?: "Пользователь"
                serverIp = ipEditText.text.toString().trim().takeIf { it.isNotEmpty() } ?: "192.168.1.100"
                serverPort = portEditText.text.toString().trim().toIntOrNull() ?: 8080
                
                connectToServer()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
    
    private fun connectToServer() {
        try {
            networkManager = NetworkManager(
                serverIp = serverIp,
                serverPort = serverPort,
                username = username,
                onMessageReceived = { message ->
                    runOnUiThread {
                        // Звуковой сигнал при получении сообщения
                        if (message.sender != username && message.sender != "Система") {
                            playNotificationSound()
                        }
                        
                        // Расшифровываем входящее зашифрованное сообщение
                        val decryptedContent = try {
                            val encryptedBytes = CryptoUtils.decodeFromBase64(message.content)
                            val decryptedBytes = CryptoUtils.decryptWithAES(encryptedBytes, aesKey)
                            String(decryptedBytes)
                        } catch (e: Exception) {
                            "[Ошибка расшифровки: ${message.content}]"
                        }
                        
                        val displayMsg = message.copy(
                            content = decryptedContent,
                            isEncrypted = false
                        )
                        messageAdapter.addMessage(displayMsg)
                        messagesRecyclerView.scrollToPosition(messageAdapter.itemCount - 1)
                    }
                },
                onConnectionStatusChanged = { connected ->
                    runOnUiThread {
                        if (connected) {
                            statusText.text = "✅ Подключено к $serverIp:$serverPort"
                            messageAdapter.addMessage(
                                Message(
                                    content = "🔒 Защищённое соединение установлено",
                                    sender = "Система",
                                    isEncrypted = false
                                )
                            )
                        } else {
                            statusText.text = "❌ Отключено"
                            messageAdapter.addMessage(
                                Message(
                                    content = "⚠️ Соединение потеряно",
                                    sender = "Система",
                                    isEncrypted = false
                                )
                            )
                        }
                    }
                }
            )
            
            networkManager?.connect()
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка подключения: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun sendMessage(text: String) {
        try {
            // Шифруем сообщение с помощью AES
            val encryptedBytes = CryptoUtils.encryptWithAES(text.toByteArray(), aesKey)
            val encryptedMessage = CryptoUtils.encodeToBase64(encryptedBytes)
            
            // Отправляем ЗАШИФРОВАННОЕ сообщение через сеть
            networkManager?.sendMessage(encryptedMessage)
            
            // В UI отображаем ОРИГИНАЛЬНЫЙ текст
            val message = Message(
                content = text,  // Показываем читаемый текст
                sender = username,
                isEncrypted = false  // Для UI это расшифрованное сообщение
            )
            
            // Добавляем в список сообщений
            messageAdapter.addMessage(message)
            
            // Прокручиваем к последнему сообщению
            messagesRecyclerView.scrollToPosition(messageAdapter.itemCount - 1)
        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка отправки сообщения: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun playNotificationSound() {
        try {
            val notification = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(applicationContext, notification)
            ringtone.play()
        } catch (e: Exception) {
            // Игнорируем ошибки звука
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        networkManager?.disconnect()
    }
}