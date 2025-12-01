package ru.netology

data class Message(
    val id: Int,
    val senderId: Int,
    val receiverId: Int,
    val text: String,
    val isRead: Boolean = false
)

data class Chat(
    val id: Int,
    val participants: Pair<Int, Int>,
    val messages: List<Message> = emptyList()
)

class ChatService {
    private var chats = mutableListOf<Chat>()
    private var messageIdCounter = 1
    private var chatIdCounter = 1

    fun sendMessage(senderId: Int, receiverId: Int, text: String): Message {
        val message = Message(messageIdCounter++, senderId, receiverId, text)
        
        val chat = chats.find { 
            it.participants == Pair(senderId, receiverId) || 
            it.participants == Pair(receiverId, senderId) 
        }
        
        if (chat != null) {
            chats = chats.map { 
                if (it.id == chat.id) it.copy(messages = it.messages + message) 
                else it 
            }.toMutableList()
        } else {
            chats.add(Chat(chatIdCounter++, Pair(senderId, receiverId), listOf(message)))
        }
        
        return message
    }

    fun getUnreadChatsCount(userId: Int): Int {
        return chats.asSequence()
            .filter { it.participants.first == userId || it.participants.second == userId }
            .filter { chat -> 
                chat.messages.any { message -> 
                    !message.isRead && message.receiverId == userId 
                }
            }
            .count()
    }

    fun getChats(userId: Int): List<Chat> {
        return chats.asSequence()
            .filter { it.participants.first == userId || it.participants.second == userId }
            .toList()
    }

    fun getMessages(chatId: Int, userId: Int, lastMessages: Int = 0): List<Message> {
        val chat = chats.find { it.id == chatId }
            ?: throw ChatNotFoundException("Чат с id $chatId не найден")
        
        if (chat.participants.first != userId && chat.participants.second != userId) {
            throw AccessDeniedException("У пользователя нет доступа к этому чату")
        }
        
        markMessagesAsRead(chatId, userId)
        
        return if (lastMessages > 0) {
            chat.messages.takeLast(lastMessages)
        } else {
            chat.messages
        }
    }

    private fun markMessagesAsRead(chatId: Int, userId: Int) {
        chats = chats.map { chat ->
            if (chat.id == chatId) {
                chat.copy(messages = chat.messages.map { message ->
                    if (message.receiverId == userId && !message.isRead) {
                        message.copy(isRead = true)
                    } else message
                })
            } else chat
        }.toMutableList()
    }

    fun deleteChat(chatId: Int, userId: Int) {
        val chat = chats.find { it.id == chatId }
            ?: throw ChatNotFoundException("Чат с id $chatId не найден")
        
        if (chat.participants.first != userId && chat.participants.second != userId) {
            throw AccessDeniedException("У пользователя нет доступа к этому чату")
        }
        
        chats.removeIf { it.id == chatId }
    }

    fun deleteMessage(messageId: Int, userId: Int) {
        var messageFound = false
        
        chats = chats.map { chat ->
            val message = chat.messages.find { it.id == messageId }
            if (message != null) {
                messageFound = true
                if (message.senderId != userId) {
                    throw AccessDeniedException("Только отправитель может удалить сообщение")
                }
                
                val updatedMessages = chat.messages.filter { it.id != messageId }
                
                if (updatedMessages.isEmpty()) {
                    return@map null
                }
                chat.copy(messages = updatedMessages)
            } else chat
        }.filterNotNull().toMutableList()
        
        if (!messageFound) {
            throw MessageNotFoundException("Сообщение с id $messageId не найдено")
        }
    }

    fun editMessage(messageId: Int, userId: Int, newText: String) {
        var messageFound = false
        
        chats = chats.map { chat ->
            chat.copy(messages = chat.messages.map { message ->
                if (message.id == messageId) {
                    messageFound = true
                    if (message.senderId != userId) {
                        throw AccessDeniedException("Только отправитель может редактировать сообщение")
                    }
                    message.copy(text = newText)
                } else message
            })
        }.toMutableList()
        
        if (!messageFound) {
            throw MessageNotFoundException("Сообщение с id $messageId не найдено")
        }
    }

    fun clear() {
        chats.clear()
        messageIdCounter = 1
        chatIdCounter = 1
    }
}

class ChatNotFoundException(message: String) : Exception(message)
class MessageNotFoundException(message: String) : Exception(message)
class AccessDeniedException(message: String) : Exception(message)