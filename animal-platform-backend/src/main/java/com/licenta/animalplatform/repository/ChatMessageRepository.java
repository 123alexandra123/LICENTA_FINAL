package com.licenta.animalplatform.repository;

import com.licenta.animalplatform.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * asigura accesul la istoricul conversatiilor si la mesajele necitite
 */
@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /**
     * incarca mesajele schimbate intre cei doi utilizatori in ordine cronologica
     *
     * @param user1 identificatorul primului utilizator din conversatie
     * @param user2 identificatorul celui de-al doilea utilizator din conversatie
     * @return lista mesajelor schimbate intre cei doi utilizatori
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE " +
           "(cm.senderId = :user1 AND cm.receiverId = :user2) OR " +
           "(cm.senderId = :user2 AND cm.receiverId = :user1) " +
           "ORDER BY cm.sentAt ASC")
    List<ChatMessage> findConversationBetweenUsers(@Param("user1") Integer user1, @Param("user2") Integer user2);

    /**
     * incarca toate mesajele trimise sau primite de utilizator
     *
     * @param userId identificatorul utilizatorului pentru care se cauta mesajele
     * @return lista mesajelor in care utilizatorul este expeditor sau destinatar
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE cm.senderId = :userId OR cm.receiverId = :userId ORDER BY cm.sentAt DESC")
    List<ChatMessage> findAllMessagesByUser(@Param("userId") Integer userId);

    /**
     * incarca mesajele necitite ale destinatarului indicat
     *
     * @param userId identificatorul destinatarului pentru care se cauta mesajele necitite
     * @return lista mesajelor necitite primite de utilizator
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE cm.receiverId = :userId AND cm.isRead = false ORDER BY cm.sentAt DESC")
    List<ChatMessage> findUnreadMessagesByReceiver(@Param("userId") Integer userId);

    /**
     * incarca mesajele utilizatorului pentru tipul de conversatie ales
     *
     * @param userId identificatorul utilizatorului pentru care se filtreaza mesajele
     * @param chatType tipul conversatiei, de exemplu adoptie sau informatii medicale
     * @return lista mesajelor care apartin tipului de conversatie indicat
     */
    @Query("SELECT cm FROM ChatMessage cm WHERE " +
           "(cm.senderId = :userId OR cm.receiverId = :userId) AND cm.chatType = :chatType " +
           "ORDER BY cm.sentAt DESC")
    List<ChatMessage> findMessagesByUserAndType(@Param("userId") Integer userId, @Param("chatType") ChatMessage.ChatType chatType);
}
