package org.example.reservation.security;

import feign.RequestInterceptor;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;

@Configuration
public class TokenPropagationConfig {

    private static final String HEADER = "Authorization";

    private static String currentBearer() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken auth) {
            return "Bearer " + auth.getToken().getTokenValue();
        }
        return null;
    }

    /** Appels Feign vers les autres microservices. */
    @Bean
    RequestInterceptor feignTokenInterceptor() {
        return template -> {
            String bearer = currentBearer();
            if (bearer != null) template.header(HEADER, bearer);
        };
    }

    /** Méthodes @Async. */
    @Bean
    TaskDecorator securityTaskDecorator() {
        return DelegatingSecurityContextRunnable::new;
    }

    /** RabbitMQ : ajoute le jeton à l'envoi et le restaure à la réception. */
    @Bean
    static BeanPostProcessor rabbitTokenPropagation(ObjectProvider<JwtDecoder> decoder) {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String name) {
                if (bean instanceof RabbitTemplate template) {
                    template.addBeforePublishPostProcessors(message -> {
                        String bearer = currentBearer();
                        if (bearer != null) message.getMessageProperties().setHeader(HEADER, bearer);
                        return message;
                    });
                }
                if (bean instanceof SimpleRabbitListenerContainerFactory factory) {
                    factory.setAdviceChain((MethodInterceptor) invocation -> {
                        try {
                            Object[] args = invocation.getArguments();
                            if (args.length > 1 && args[1] instanceof Message message) {
                                authenticate(message, decoder.getObject());
                            }
                            return invocation.proceed();
                        } finally {
                            SecurityContextHolder.clearContext();
                        }
                    });
                }
                return bean;
            }
        };
    }

    private static void authenticate(Message message, JwtDecoder decoder) {
        Object header = message.getMessageProperties().getHeaders().get(HEADER);
        if (header == null || !header.toString().startsWith("Bearer ")) return;
        try {
            var jwt = decoder.decode(header.toString().substring(7));
            SecurityContextHolder.getContext()
                    .setAuthentication(SecurityConfig.jwtConverter().convert(jwt));
        } catch (JwtException e) {
            // jeton expiré ou invalide : le message est traité sans identité
        }
    }
}
