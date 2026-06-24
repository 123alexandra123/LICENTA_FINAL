package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * asigură accesul la istoricul conversațiilor și la mesajele necitite
 */
@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /**
     * încarcă mesajele schimbate între cei doi utilizatori în ordine cronologică
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE " +
           "(cm.senderId = :user1 AND cm.receiverId = :user2) OR " +
           "(cm.senderId = :user2 AND cm.receiverId = :user1) " +
           "ORDER BY cm.sentAt ASC")
    List<ChatMessage> findConversationBetweenUsers(@Param("user1") Integer user1, @Param("user2") Integer user2);

    /**
     * încarcă toate mesajele trimise sau primite de utilizator
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE cm.senderId = :userId OR cm.receiverId = :userId ORDER BY cm.sentAt DESC")
    List<ChatMessage> findAllMessagesByUser(@Param("userId") Integer userId);

    /**
     * încarcă mesajele necitite ale destinatarului indicat
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE cm.receiverId = :userId AND cm.isRead = false ORDER BY cm.sentAt DESC")
    List<ChatMessage> findUnreadMessagesByReceiver(@Param("userId") Integer userId);

    /**
     * încarcă mesajele utilizatorului pentru tipul de conversație ales
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE " +
           "(cm.senderId = :userId OR cm.receiverId = :userId) AND cm.chatType = :chatType " +
           "ORDER BY cm.sentAt DESC")
    List<ChatMessage> findMessagesByUserAndType(@Param("userId") Integer userId, @Param("chatType") ChatMessage.ChatType chatType);
}
