package com.example.securemessenger

import android.graphics.Color
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.*

class MessageAdapter(private val messages: MutableList<Message>, private val currentUsername: String = "Пользователь") :
    RecyclerView.Adapter<MessageAdapter.MessageViewHolder>() {

    class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val messageText: TextView = itemView.findViewById(R.id.message_text)
        val senderText: TextView = itemView.findViewById(R.id.sender_text)
        val timestampText: TextView = itemView.findViewById(R.id.timestamp_text)
        val avatarText: TextView = itemView.findViewById(R.id.avatar_text)
        val messageCard: MaterialCardView = itemView.findViewById(R.id.message_card)
        val messageContainer: LinearLayout = itemView.findViewById(R.id.message_container)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_message, parent, false)
        return MessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val message = messages[position]
        holder.messageText.text = message.content
        holder.senderText.text = message.sender
        
        // Форматирование времени
        val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        holder.timestampText.text = dateFormat.format(Date(message.timestamp))
        
        // Аватар - первая буква имени
        holder.avatarText.text = message.sender.firstOrNull()?.uppercase() ?: "?"
        
        // Разные стили для своих и чужих сообщений
        val isOwnMessage = message.sender == currentUsername
        
        if (isOwnMessage) {
            // Свои сообщения - справа, зелёный/синий
            holder.messageContainer.gravity = Gravity.END
            holder.messageCard.setCardBackgroundColor(Color.parseColor("#DCF8C6")) // WhatsApp зелёный
            holder.avatarText.visibility = View.GONE
            holder.senderText.visibility = View.GONE
        } else {
            // Чужие сообщения - слева, белый
            holder.messageContainer.gravity = Gravity.START
            holder.messageCard.setCardBackgroundColor(Color.WHITE)
            holder.avatarText.visibility = View.VISIBLE
            holder.senderText.visibility = View.VISIBLE
            
            // Цвет аватара по имени
            val avatarColor = getColorForUsername(message.sender)
            holder.avatarText.setBackgroundColor(avatarColor)
        }
        
        // Системные сообщения (центр, серый)
        if (message.sender == "Система") {
            holder.messageContainer.gravity = Gravity.CENTER
            holder.messageCard.setCardBackgroundColor(Color.parseColor("#EEEEEE"))
            holder.avatarText.visibility = View.GONE
            holder.senderText.visibility = View.GONE
            holder.messageText.setTextColor(Color.parseColor("#757575"))
        } else {
            holder.messageText.setTextColor(Color.BLACK)
        }
    }

    override fun getItemCount(): Int = messages.size

    fun addMessage(message: Message) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    fun clearMessages() {
        messages.clear()
        notifyDataSetChanged()
    }
    
    // Генерация цвета по имени
    private fun getColorForUsername(username: String): Int {
        val colors = listOf(
            Color.parseColor("#E91E63"), // Pink
            Color.parseColor("#9C27B0"), // Purple
            Color.parseColor("#3F51B5"), // Indigo
            Color.parseColor("#2196F3"), // Blue
            Color.parseColor("#009688"), // Teal
            Color.parseColor("#4CAF50"), // Green
            Color.parseColor("#FF9800"), // Orange
            Color.parseColor("#795548")  // Brown
        )
        val index = username.hashCode() % colors.size
        return colors[Math.abs(index)]
    }
}