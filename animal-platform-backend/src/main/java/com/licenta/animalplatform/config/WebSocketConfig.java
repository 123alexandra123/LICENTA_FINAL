package com.licenta.animalplatform.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * configureaza brokerul de mesaje, endpoint-ul STOMP si filtrarea conexiunilor WebSocket
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthChannelInterceptor webSocketAuthChannelInterceptor;

    @Value("${app.cors.allowed-origin-patterns:http://localhost:4200,http://127.0.0.1:4200}")
    private String[] allowedOriginPatterns;

    /**
     * construieste configuratia WebSocket si primeste verificarea de autentificare folosita pentru mesajele primite
     *
     * @param webSocketAuthChannelInterceptor verificarea care controleaza mesajele trimise de clienti prin WebSocket
     */
    public WebSocketConfig(WebSocketAuthChannelInterceptor webSocketAuthChannelInterceptor) {
        this.webSocketAuthChannelInterceptor = webSocketAuthChannelInterceptor;
    }

    /**
     * configureaza adresele folosite de mesajele WebSocket: /app pentru cereri catre backend, /topic si /queue pentru raspunsuri catre frontend, iar /user pentru mesaje catre un utilizator anume
     *
     * @param config obiectul Spring in care se seteaza prefixele si brokerul de mesaje STOMP
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {


        config.enableSimpleBroker("/topic", "/queue");


        config.setApplicationDestinationPrefixes("/app");


        config.setUserDestinationPrefix("/user");
    }

    /**
     * inregistreaza endpoint-ul prin care frontend-ul deschide conexiunea WebSocket
     *
     * @param registry obiectul Spring in care se adauga adresa publica a conexiunii WebSocket
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {


        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(allowedOriginPatterns)
                .withSockJS();
    }

    /**
     * ataseaza verificarea de autentificare pentru mesajele WebSocket primite de la frontend
     *
     * @param registration configuratia canalului pe care intra mesajele de la clienti
     */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(webSocketAuthChannelInterceptor);
    }
}
