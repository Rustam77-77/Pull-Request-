import org.junit.Test
import org.junit.Before
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ChatServiceTest {
    private lateinit var service: ChatService

    @Before
    fun setup() {
        service = ChatService()
    }

    @Test
    fun `should send message and create new chat`() {
        val message = service.sendMessage(1, 2, "Привет!")

        assertEquals(1, message.id)
        assertEquals("Привет!", message.text)
        assertEquals(1, service.getChats(1).size)
    }

    @Test
    fun `should add message to existing chat`() {
        service.sendMessage(1, 2, "Первое сообщение")
        service.sendMessage(1, 2, "Второе сообщение")

        val chats = service.getChats(1)
        assertEquals(1, chats.size)
        assertEquals(2, chats[0].messages.size)
    }

    @Test
    fun `should count unread chats correctly`() {
        service.sendMessage(1, 2, "Сообщение от 1 к 2")
        service.sendMessage(3, 2, "Сообщение от 3 к 2")

        assertEquals(2, service.getUnreadChatsCount(2))
        assertEquals(0, service.getUnreadChatsCount(1))
    }

    @Test
    fun `should mark messages as read when getting messages`() {
        service.sendMessage(1, 2, "Сообщение")
        val chatId = service.getChats(2)[0].id

        assertEquals(1, service.getUnreadChatsCount(2))
        service.getMessages(chatId, 2)
        assertEquals(0, service.getUnreadChatsCount(2))
    }

    @Test
    fun `should get last N messages`() {
        service.sendMessage(1, 2, "Сообщение 1")
        service.sendMessage(1, 2, "Сообщение 2")
        service.sendMessage(1, 2, "Сообщение 3")

        val messages = service.getMessages(service.getChats(1)[0].id, 1, 2)
        assertEquals(2, messages.size)
        assertEquals("Сообщение 2", messages[0].text)
    }

    @Test
    fun `should throw exception when chat not found`() {
        assertFailsWith<ChatNotFoundException> {
            service.getMessages(999, 1)
        }
    }

    @Test
    fun `should throw exception when user has no access to chat`() {
        service.sendMessage(1, 2, "Сообщение")
        val chatId = service.getChats(1)[0].id

        assertFailsWith<AccessDeniedException> {
            service.getMessages(chatId, 3)
        }
    }

    @Test
    fun `should delete chat`() {
        service.sendMessage(1, 2, "Сообщение")
        val chatId = service.getChats(1)[0].id

        service.deleteChat(chatId, 1)
        assertEquals(0, service.getChats(1).size)
    }

    @Test
    fun `should delete message`() {
        val message = service.sendMessage(1, 2, "Сообщение")
        service.sendMessage(1, 2, "Второе сообщение")

        service.deleteMessage(message.id, 1)
        assertEquals(1, service.getChats(1)[0].messages.size)
    }

    @Test
    fun `should delete chat when deleting last message`() {
        val message = service.sendMessage(1, 2, "Единственное сообщение")

        service.deleteMessage(message.id, 1)
        assertEquals(0, service.getChats(1).size)
    }

    @Test
    fun `should throw exception when deleting someone else's message`() {
        val message = service.sendMessage(1, 2, "Сообщение")

        assertFailsWith<AccessDeniedException> {
            service.deleteMessage(message.id, 2)
        }
    }

    @Test
    fun `should throw exception when deleting non-existent message`() {
        assertFailsWith<MessageNotFoundException> {
            service.deleteMessage(999, 1)
        }
    }

    @Test
    fun `should edit message`() {
        val message = service.sendMessage(1, 2, "Старый текст")

        service.editMessage(message.id, 1, "Новый текст")

        val chatId = service.getChats(1)[0].id
        val updatedMessage = service.getMessages(chatId, 1)[0]
        assertEquals("Новый текст", updatedMessage.text)
    }

    @Test
    fun `should throw exception when editing non-existent message`() {
        assertFailsWith<MessageNotFoundException> {
            service.editMessage(999, 1, "Текст")
        }
    }

    @Test
    fun `should throw exception when editing someone else's message`() {
        val message = service.sendMessage(1, 2, "Сообщение")

        assertFailsWith<AccessDeniedException> {
            service.editMessage(message.id, 2, "Новый текст")
        }
    }

    @Test
    fun `should throw exception when deleting chat that does not exist`() {
        assertFailsWith<ChatNotFoundException> {
            service.deleteChat(999, 1)
        }
    }

    @Test
    fun `should throw exception when deleting chat without access`() {
        service.sendMessage(1, 2, "Сообщение")
        val chatId = service.getChats(1)[0].id

        assertFailsWith<AccessDeniedException> {
            service.deleteChat(chatId, 3)
        }
    }
}