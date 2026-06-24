package com.licenta.animalplatform.config;

import com.licenta.animalplatform.repository.UserRepository;
import com.licenta.animalplatform.util.JwtUtil;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * autentifică mesajele STOMP (Simple Text Oriented Messaging Protocol) pe baza tokenului JWT trimis la conectarea WebSocket
 */
@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    /**
     * construiește o instanță de WebSocketAuthChannelInterceptor și inițializează datele de care aceasta are nevoie
     */
    public WebSocketAuthChannelInterceptor(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    /**
     * verifică tokenul de la conectare și atașează utilizatorul autentificat mesajului STOMP
     */
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authorization = accessor.getFirstNativeHeader("Authorization");
            if (authorization != null && authorization.startsWith("Bearer ")) {
                String token = authorization.substring(7);
                String email = jwtUtil.extractUsername(token);
                if (jwtUtil.validateToken(token, email) && userRepository.findByEmail(email).isPresent()) {
                    accessor.setUser(new StompPrincipal(email));
                }
            }
        }

        return message;
    }

    /**
     * păstrează identitatea utilizatorului autentificat pe durata unei sesiuni STOMP
     */
    private static class StompPrincipal implements Principal {
        private final String name;

        /**
         * creează identitatea STOMP asociată adresei de e-mail autentificate
         */
        private StompPrincipal(String name) {
            this.name = name;
        }

        /**
         * oferă acces la numele din această înregistrare
         */
        @Override
        public String getName() {
            return name;
        }
    }
}
