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
 * autentifica mesajele STOMP (Simple Text Oriented Messaging Protocol) pe baza tokenului JWT trimis la conectarea WebSocket
 */
@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    /**
     * construieste interceptorul care verifica tokenul JWT la conectarea prin WebSocket
     *
     * @param jwtUtil utilitarul folosit pentru citirea si validarea tokenurilor JWT
     * @param userRepository repository-ul folosit pentru verificarea existentei utilizatorului autentificat
     */
    public WebSocketAuthChannelInterceptor(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    /**
     * verifica tokenul de la conectare si ataseaza utilizatorul autentificat mesajului STOMP
     *
     * @param message mesajul STOMP primit pe canalul WebSocket
     * @param channel canalul prin care trece mesajul inainte sa ajunga la handler
     * @return mesajul primit, completat cu utilizatorul autentificat atunci cand tokenul este valid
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
     * pastreaza identitatea utilizatorului autentificat pe durata unei sesiuni STOMP
     */
    private static class StompPrincipal implements Principal {
        private final String name;

        /**
         * creeaza identitatea STOMP asociata adresei de e-mail autentificate
         *
         * @param name adresa de e-mail folosita ca nume al utilizatorului in sesiunea WebSocket
         */
        private StompPrincipal(String name) {
            this.name = name;
        }

        /**
         * ofera acces la numele din aceasta inregistrare
         *
         * @return adresa de e-mail asociata sesiunii STOMP
         */
        @Override
        public String getName() {
            return name;
        }
    }
}
