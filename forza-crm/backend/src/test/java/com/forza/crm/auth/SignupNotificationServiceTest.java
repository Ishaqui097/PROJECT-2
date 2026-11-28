package com.forza.crm.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import com.forza.crm.user.AppUser;
import com.forza.crm.user.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class SignupNotificationServiceTest {
    @SuppressWarnings("unchecked")
    private static ObjectProvider<JavaMailSender> providerOf(JavaMailSender sender) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        return provider;
    }

    @Test
    void sendsSignupEmailToConfiguredRecipientAndMarksUserNotified() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        AppUserRepository users = mock(AppUserRepository.class);
        SignupNotificationService service = new SignupNotificationService(
            providerOf(mailSender), users, true, "smtp.example.test", "syedkareem097@gmail.com", "no-reply@forza-crm.local"
        );
        AppUser user = new AppUser(UUID.randomUUID(), "sub-1", "newuser@acme.test", "Aarav", "Sharma", "hash");

        service.notifyNewSignup(user, "Acme Ops");

        verify(mailSender).send(any(SimpleMailMessage.class));
        verify(users).save(user);
        assertThat(user.getSignupNotifiedAt()).isNotNull();

        // Duplicate call must not send again.
        service.notifyNewSignup(user, "Acme Ops");
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void doesNotThrowWhenMailDeliveryFails() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));
        AppUserRepository users = mock(AppUserRepository.class);
        SignupNotificationService service = new SignupNotificationService(
            providerOf(mailSender), users, true, "smtp.example.test", "syedkareem097@gmail.com", "no-reply@forza-crm.local"
        );
        AppUser user = new AppUser(UUID.randomUUID(), "sub-2", "fail@acme.test", "Riya", "Kapoor", "hash");

        service.notifyNewSignup(user, null);

        verify(users, never()).save(any());
        assertThat(user.getSignupNotifiedAt()).isNull();
    }
}
